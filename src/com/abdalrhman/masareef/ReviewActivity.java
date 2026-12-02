package com.abdalrhman.masareef;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The review screen. Cash withdrawals are asked one by one ("صرفتها في إيه؟") and every
 * unknown merchant is shown once, grouped, so one answer clears all its movements.
 */
public class ReviewActivity extends Activity {
    Db db;
    LinearLayout box;

    interface Pick { void onPick(String key); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        getWindow().setStatusBarColor(Ui.BG_TOP);
        getWindow().setNavigationBarColor(Ui.BG_BOTTOM);
        setContentView(root());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private View root() {
        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 16));
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "مراجعة الحركات", 22, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(head);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        box = Ui.column(this);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(Ui.footer(this));
        return root;
    }

    private void refresh() {
        box.removeAllViews();
        final List<Txn> cash = db.pendingCash();
        List<Txn> queue = db.reviewQueue();

        // merchant groups: one answer clears every movement of that merchant
        final Map<String, long[]> groups = new LinkedHashMap<>();
        for (Txn t : queue) {
            long[] g = groups.get(t.merchant);
            if (g == null) groups.put(t.merchant, new long[]{1, t.amount});
            else { g[0]++; g[1] += t.amount; }
        }
        final List<String> names = new ArrayList<>(groups.keySet());
        names.sort(new java.util.Comparator<String>() {
            @Override public int compare(String a, String b) {
                return Long.compare(groups.get(b)[1], groups.get(a)[1]);
            }
        });

        if (cash.isEmpty() && names.isEmpty()) {
            LinearLayout done = Ui.card(this);
            done.addView(Ui.text(this, "خلصت المراجعة ✅", 18, Ui.TEXT, true));
            TextView n = Ui.text(this, "مفيش حركة محتاجة منك دلوقتي. هسألك لو ظهر مكان جديد "
                    + "أو سحبت كاش.", 12, Ui.SUB, false);
            n.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));
            done.addView(n);
            done.addView(Ui.button(this, "تمام", true, new View.OnClickListener() {
                @Override public void onClick(View v) { finish(); }
            }));
            box.addView(done);
            return;
        }

        LinearLayout sum = Ui.card(this);
        sum.addView(Ui.text(this, "محتاج منك " + (cash.size() + names.size()) + " إجابة",
                15, Ui.TEXT, true));
        TextView sub = Ui.text(this, cash.size() + " سحب كاش و " + names.size()
                + " مكان مش معروف (" + queue.size() + " حركة). كل إجابة بتتحفظ وتتعلم.",
                11, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(this, 5), 0, 0);
        sub.setLineSpacing(Ui.dp(this, 4), 1f);
        sum.addView(sub);
        box.addView(sum);
        box.addView(Ui.spacer(this, 12));

        if (!cash.isEmpty()) {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.text(this, "سحب الكاش", 15, Ui.TEXT, true));
            card.addView(Ui.text(this, "صرفت الكاش ده في إيه؟", 11, Ui.SUB, false));
            for (final Txn t : cash) {
                LinearLayout row = Ui.row(this);
                row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
                LinearLayout mid = Ui.column(this);
                mid.addView(Ui.text(this, ArDate.dayMonth(t.ts) + " · " + ArDate.time(t.ts),
                        12, Ui.TEXT, false));
                mid.addView(Ui.text(this, Accounts.label(t), 10, Ui.SUB, false));
                row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(Ui.text(this, Money.fmtEg(t.amount), 14, Ui.EXPENSE, true));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { askCash(t); }
                });
                card.addView(row);
                card.addView(Ui.divider(this));
            }
            box.addView(card);
            box.addView(Ui.spacer(this, 12));
        }

        if (!names.isEmpty()) {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.text(this, "أماكن مش معروفة", 15, Ui.TEXT, true));
            TextView hint = Ui.text(this, "اضغط على المكان تختار تصنيفه، وهيتطبق على كل حركاته.",
                    11, Ui.SUB, false);
            hint.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            card.addView(hint);
            int i = 0;
            for (final String name : names) {
                final long[] g = groups.get(name);
                LinearLayout row = Ui.row(this);
                row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
                LinearLayout mid = Ui.column(this);
                mid.addView(Ui.text(this, name, 13, Ui.TEXT, true));
                mid.addView(Ui.text(this, g[0] + " حركة · " + Money.fmtEg(g[1]), 10, Ui.SUB, false));
                row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(Ui.chip(this, "صنّف", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { pick(name, (int) g[0], (int) g[1]); }
                }));
                LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, Ui.dp(this, 2));
                row.setLayoutParams(lp);
                card.addView(row);
                if (i < names.size() - 1) card.addView(Ui.divider(this));
                i++;
            }
            box.addView(card);
            box.addView(Ui.spacer(this, 12));

            box.addView(Ui.button(this, "صنّف الباقي كأخرى (" + names.size() + ")",
                    false, new View.OnClickListener() {
                        @Override public void onClick(View v) { dismissAll(names); }
                    }));
        }
    }

    private LinearLayout chipsGrid(final Pick p) {
        LinearLayout wrap = Ui.column(this);
        LinearLayout row = Ui.row(this);
        wrap.addView(row);
        int i = 0;
        for (final String key : Cat.order()) {
            if (Cat.UNCATEGORIZED.equals(key)) continue;
            if (i > 0 && i % 3 == 0) {
                row = Ui.row(this);
                wrap.addView(row);
            }
            TextView chip = Ui.chip(this, Cat.emoji(key) + " " + Cat.label(key), false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { p.onPick(key); }
                    });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            row.addView(chip, lp);
            i++;
        }
        return wrap;
    }

    private void pick(final String merchant, int count, long total) {
        LinearLayout c = Ui.column(this);
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        c.addView(Ui.text(this, "الحركات دي تتحسب إيه؟", 17, Ui.TEXT, true));
        TextView meta = Ui.text(this, merchant + " · " + count + " حركة · " + Money.fmtEg(total),
                12, Ui.SUB, false);
        meta.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 8));
        c.addView(meta);
        final AlertDialog[] holder = new AlertDialog[1];
        c.addView(chipsGrid(new Pick() {
            @Override public void onPick(String key) {
                db.categorizeMerchant(merchant, key);
                if (holder[0] != null) holder[0].dismiss();
                toast("اتحفظ: " + Cat.label(key));
                refresh();
            }
        }));
        TextView addCat = Ui.chip(this, "＋ تصنيف جديد", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Dialogs.newCategory(ReviewActivity.this, db, new Dialogs.NewCat() {
                    @Override public void done(String id) {
                        db.categorizeMerchant(merchant, id);
                        if (holder[0] != null) holder[0].dismiss();
                        toast("اتحفظ: " + Cat.label(id));
                        refresh();
                    }
                });
            }
        });
        LinearLayout addRow = Ui.row(this);
        addRow.setPadding(0, Ui.dp(this, 8), 0, 0);
        addRow.addView(addCat);
        c.addView(addRow);
        c.addView(Ui.spacer(this, 10));
        TextView skip = Ui.text(this, "مش عايز تصنّفها؟ سيبها كأخرى", 11, Ui.SUB, false);
        skip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                db.dismissMerchant(merchant);
                if (holder[0] != null) holder[0].dismiss();
                refresh();
            }
        });
        c.addView(skip);
        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setView(sv);
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        holder[0] = d;
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.solid(this, 0xFF0F2521, 24));
        }
    }

    private void askCash(final Txn t) {
        LinearLayout c = Ui.column(this);
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        c.addView(Ui.text(this, "السحب ده صرفته في إيه؟", 18, Ui.TEXT, true));
        TextView amt = Ui.text(this, Money.fmtEg(t.amount), 28, Ui.MINT, true);
        amt.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(amt);
        c.addView(Ui.text(this, ArDate.dayMonth(t.ts) + " · " + ArDate.time(t.ts), 11, Ui.SUB, false));
        c.addView(Ui.spacer(this, 8));
        final AlertDialog[] holder = new AlertDialog[1];
        c.addView(chipsGrid(new Pick() {
            @Override public void onPick(String key) {
                db.tagCash(t.id, key, "");
                if (holder[0] != null) holder[0].dismiss();
                refresh();
            }
        }));
        c.addView(Ui.spacer(this, 8));
        TextView still = Ui.text(this, "لسه معايا كاش", 12, Ui.MINT, true);
        still.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                db.tagCash(t.id, Cat.CASH, "كاش معايا");
                if (holder[0] != null) holder[0].dismiss();
                refresh();
            }
        });
        c.addView(still);
        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setView(sv);
        b.setNegativeButton("بعدين", null);
        AlertDialog d = b.create();
        holder[0] = d;
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.solid(this, 0xFF0F2521, 24));
        }
    }

    private void dismissAll(List<String> names) {
        new AlertDialog.Builder(this)
            .setMessage("هيتحسبوا كلهم تحت \"أخرى\" ومش هسأل عنهم تاني.")
            .setPositiveButton("تمام", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    for (String name : names) db.dismissMerchant(name);
                    toast("اتصنّفوا كأخرى");
                    refresh();
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
