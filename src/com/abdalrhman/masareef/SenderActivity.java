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

import java.util.List;

/**
 * Every SMS the app counted from one sender, with the original text, so the user can see
 * that only real money movements were counted and throw out anything that is an ad.
 */
public class SenderActivity extends Activity {
    Db db;
    String sender = "";
    LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        String s = getIntent() == null ? null : getIntent().getStringExtra("sender");
        sender = s == null ? "" : s;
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
        head.addView(Ui.text(this, SenderFilter.display(sender), 21, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(head);

        TextView sub = Ui.text(this, "دي الرسائل اللي التطبيق حسبها من المرسل ده. "
                + "اضغط على أي رسالة تشوف نصها الأصلي وتستبعدها لو طلعت إعلان.",
                11, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));
        sub.setLineSpacing(Ui.dp(this, 4), 1f);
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

    private void refresh() {
        box.removeAllViews();
        final List<Txn> list = db.bySender(sender);
        long out = 0, in = 0;
        for (Txn t : list) {
            if (t.debit && !Cat.isSeparatedCash(t)) out += t.amount;
            else in += t.amount;
        }

        LinearLayout sum = Ui.card(this);
        sum.addView(Ui.text(this, list.size() + " حركة محسوبة", 15, Ui.TEXT, true));
        LinearLayout duo = Ui.row(this);
        duo.setPadding(0, Ui.dp(this, 10), 0, 0);
        LinearLayout c1 = Ui.column(this);
        c1.addView(Ui.text(this, "مصروف", 11, Ui.SUB, false));
        c1.addView(Ui.text(this, Money.fmtEg(out), 18, Ui.EXPENSE, true));
        duo.addView(c1, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout c2 = Ui.column(this);
        c2.addView(Ui.text(this, "دخل", 11, Ui.SUB, false));
        c2.addView(Ui.text(this, Money.fmtEg(in), 18, Ui.MINT, true));
        duo.addView(c2, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sum.addView(duo);
        sum.addView(Ui.spacer(this, 12));
        sum.addView(Ui.button(this, "استبعد المرسل ده خالص", false, new View.OnClickListener() {
            @Override public void onClick(View v) { confirmDropSender(); }
        }));
        box.addView(sum);
        box.addView(Ui.spacer(this, 12));

        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.addView(Ui.text(this, "مفيش حركات محسوبة من المرسل ده", 14, Ui.SUB, false));
            box.addView(empty);
            return;
        }
        for (Txn t : list) box.addView(row(t));
    }

    private View row(final Txn t) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.glass(this, 16));
        int p = Ui.dp(this, 14);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 8));
        card.setLayoutParams(lp);

        LinearLayout top = Ui.row(this);
        top.addView(Ui.text(this, t.merchant.isEmpty() ? "حركة" : t.merchant, 14, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Ui.text(this, (t.debit ? "-" : "+") + Money.fmtEg(t.amount), 14,
                t.debit ? Ui.EXPENSE : Ui.MINT, true));
        card.addView(top);

        card.addView(Ui.text(this, Cat.emoji(t.category) + " " + Cat.label(t.category) + " · "
                + ArDate.dayMonthYear(t.ts) + " · " + ArDate.time(t.ts), 11, Ui.SUB, false));

        TextView raw = Ui.text(this, t.raw, 11, Ui.SUB, false);
        raw.setMaxLines(3);
        raw.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(raw);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { details(t); }
        });
        return card;
    }

    private void details(final Txn t) {
        LinearLayout c = Ui.column(this);
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        c.addView(Ui.text(this, t.merchant, 17, Ui.TEXT, true));
        TextView amt = Ui.text(this, (t.debit ? "- " : "+ ") + Money.fmtEg(t.amount), 24,
                t.debit ? Ui.EXPENSE : Ui.MINT, true);
        amt.setPadding(0, Ui.dp(this, 6), 0, 0);
        c.addView(amt);
        c.addView(Ui.text(this, ArDate.dayMonthYear(t.ts) + " · " + ArDate.time(t.ts),
                11, Ui.SUB, false));
        c.addView(Ui.spacer(this, 8));
        TextView raw = Ui.text(this, t.raw, 12, Ui.TEXT, false);
        raw.setLineSpacing(Ui.dp(this, 4), 1f);
        raw.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(raw);
        c.addView(Ui.spacer(this, 10));
        c.addView(Ui.text(this, "لو دي رسالة إعلانية مش مصروف حقيقي، استبعدها وهتتشال "
                + "من الحسابات ومش هترجع تاني.", 11, Ui.SUB, false));

        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setView(sv);
        b.setPositiveButton("استبعد الرسالة", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { drop(t); }
        });
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.solid(this, 0xFF0F2521, 24));
        }
    }

    private void drop(Txn t) {
        db.deleteByHash(t.hash);
        db.exclude(t.hash, t.ts, t.sender, t.raw);
        toast("الرسالة اتشالت من الحسابات");
        refresh();
    }

    private void confirmDropSender() {
        new AlertDialog.Builder(this)
            .setMessage("هيتوقف المرسل ده وكل حركاته تتحذف من الحسابات. تقدر ترجعه من الإعدادات.")
            .setPositiveButton("استبعد", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    db.deleteBySender(sender);
                    db.setSenderEnabled(sender, false);
                    toast("المرسل اتوقف");
                    finish();
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
