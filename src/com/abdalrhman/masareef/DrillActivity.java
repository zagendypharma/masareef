package com.abdalrhman.masareef;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The movements behind one number on the full dashboard: same period, same filter, and
 * every movement opens for a change of category, merchant, amount, date or an exclude.
 */
public class DrillActivity extends Activity {
    Db db;
    String kind = "all";
    String value = "";
    String title = "الحركات";
    long from, to;
    int dir = 0;             // 0 all, 1 money out, 2 money in
    LinearLayout box;
    TextView head, sub;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        Cat.separateCash = !"0".equals(db.kv("cash_separate", "1"));
        Intent i = getIntent();
        if (i != null) {
            kind = i.getStringExtra("kind") == null ? "all" : i.getStringExtra("kind");
            value = i.getStringExtra("value") == null ? "" : i.getStringExtra("value");
            title = i.getStringExtra("title") == null ? "الحركات" : i.getStringExtra("title");
            dir = i.getIntExtra("dir", 0);
            from = i.getLongExtra("from", ArDate.startOfMonth(System.currentTimeMillis()));
            to = i.getLongExtra("to", System.currentTimeMillis());
        }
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
        root.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 12));

        LinearLayout bar = Ui.row(this);
        bar.addView(Ui.text(this, title, 19, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(bar);

        sub = Ui.text(this, "", 12, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        root.addView(sub);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        box = Ui.column(this);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(Ui.footer(this));
        return root;
    }

    private List<Txn> pick() {
        List<Txn> out = new ArrayList<>();
        for (Txn t : db.list(from, to)) {
            if (!matches(t)) continue;
            if (dir == 1 && !t.debit) continue;
            if (dir == 2 && t.debit) continue;
            out.add(t);
        }
        return out;
    }

    private boolean matches(Txn t) {
        if ("expense".equals(kind)) return t.debit;
        if ("income".equals(kind)) return !t.debit;
        if ("cash".equals(kind)) return t.debit && (t.cash || Cat.CASH.equals(t.category));
        if ("untagged".equals(kind)) return t.debit && t.cash && !t.cashTagged;
        if ("review".equals(kind)) return t.debit && !t.cash
                && (t.needsReview || Cat.UNCATEGORIZED.equals(t.category)
                    || Cat.OTHER.equals(t.category));
        if ("cat".equals(kind)) return value.equals(t.category);
        if ("merchant".equals(kind)) return value.equals(t.merchant);
        if ("sender".equals(kind)) return value.equals(t.sender);
        if ("account".equals(kind)) return value.equals(Accounts.label(t));
        if ("recurring".equals(kind)) return value.equals(Categorizer.normalize(t.merchant));
        return true;
    }

    private void refresh() {
        box.removeAllViews();
        List<Txn> list = pick();
        long out = 0, in = 0, cash = 0;
        for (Txn t : list) {
            if (t.debit) {
                out += t.amount;
                if (Cat.isSeparatedCash(t)) cash += t.amount;
            } else {
                in += t.amount;
            }
        }
        head = null;
        if (sub != null) {
            sub.setText(list.size() + " حركة · " + ArDate.range(from, to));
        }

        LinearLayout total = Ui.card(this);
        LinearLayout r1 = Ui.row(this);
        r1.addView(block("المصروف", out - cash, Ui.EXPENSE), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r1.addView(block("الدخل", in, Ui.MINT), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        total.addView(r1);
        if (cash > 0) {
            LinearLayout r2 = Ui.row(this);
            r2.setPadding(0, Ui.dp(this, 10), 0, 0);
            r2.addView(Ui.text(this, "منها سحب كاش (منفصل)", 12, Ui.SUB, false),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r2.addView(Ui.text(this, Money.fmtEg(cash), 13, Ui.TEXT, true));
            total.addView(r2);
        }
        box.addView(total);
        box.addView(Ui.spacer(this, 12));

        LinearLayout chips = Ui.row(this);
        String[] labels = {"الكل", "مصروف", "دخل"};
        for (int k = 0; k < 3; k++) {
            final int idx = k;
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            chips.addView(Ui.chip(this, labels[k], dir == k, new View.OnClickListener() {
                @Override public void onClick(View v) { dir = idx; refresh(); }
            }), lp);
        }
        box.addView(chips);
        box.addView(Ui.spacer(this, 10));

        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.addView(Ui.text(this, "مفيش حركات هنا في الفترة دي", 14, Ui.SUB, false));
            box.addView(empty);
            return;
        }

        // grouped by day so the list reads like a bank statement
        Map<String, List<Txn>> days = new LinkedHashMap<>();
        for (Txn t : list) {
            String k = ArDate.dayName(t.ts) + " " + ArDate.dayMonth(t.ts);
            List<Txn> l = days.get(k);
            if (l == null) { l = new ArrayList<>(); days.put(k, l); }
            l.add(t);
        }
        for (Map.Entry<String, List<Txn>> e : days.entrySet()) {
            long daySum = 0;
            for (Txn t : e.getValue()) if (t.debit) daySum += t.amount;
            LinearLayout card = Ui.card(this);
            LinearLayout h = Ui.row(this);
            h.addView(Ui.text(this, e.getKey(), 13, Ui.TEXT, true),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            h.addView(Ui.text(this, Money.fmtEg(daySum), 12, Ui.SUB, true));
            card.addView(h);
            for (final Txn t : e.getValue()) {
                View row = rowView(t);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Dialogs.editTxn(DrillActivity.this, db, t, new Runnable() {
                            @Override public void run() { refresh(); }
                        });
                    }
                });
                card.addView(row);
            }
            box.addView(card);
            box.addView(Ui.spacer(this, 10));
        }
        box.addView(Ui.text(this, "اضغط على أي حركة تعدّل تصنيفها أو اسمها أو مبلغها أو تاريخها، "
                + "أو تستبعدها.", 11, Ui.SUB, false));
    }

    private View block(String label, long amount, int color) {
        LinearLayout c = Ui.column(this);
        c.addView(Ui.text(this, label, 11, Ui.SUB, false));
        c.addView(Ui.text(this, Money.fmtEg(amount), 18, color, true));
        return c;
    }

    private View rowView(final Txn t) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        LinearLayout mid = Ui.column(this);
        mid.addView(Ui.text(this, (t.merchant.isEmpty() ? "حركة" : t.merchant), 14, Ui.TEXT, false));
        mid.addView(Ui.text(this, Cat.emoji(t.category) + " " + Cat.label(t.category)
                + " · " + ArDate.time(t.ts), 10, Ui.SUB, false));
        row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(this, (t.debit ? "-" : "+") + Money.fmt(t.amount), 14,
                t.debit ? Ui.EXPENSE : Ui.MINT, true));
        return row;
    }
}
