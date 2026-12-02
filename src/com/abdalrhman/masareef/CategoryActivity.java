package com.abdalrhman.masareef;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The movements behind one category row on the home screen: same period, same money,
 * and every movement opens for a change of category, amount, note or an exclude.
 */
public class CategoryActivity extends Activity {
    Db db;
    String cat = Cat.OTHER;
    int period = 2;
    int monthOffset = 0;
    LinearLayout box;
    TextView head;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        Intent i = getIntent();
        if (i != null) {
            cat = i.getStringExtra("cat") == null ? Cat.OTHER : i.getStringExtra("cat");
            period = i.getIntExtra("period", 2);
            monthOffset = i.getIntExtra("offset", 0);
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

    private long[] range() {
        long now = System.currentTimeMillis();
        if (period == 0) return new long[]{ArDate.startOfDay(now), ArDate.endOfDay(now)};
        if (period == 1) return new long[]{ArDate.startOfWeek(now), ArDate.endOfDay(now)};
        if (period == 2) {
            long m = ArDate.addMonths(now, monthOffset);
            return new long[]{ArDate.startOfMonth(m), ArDate.endOfMonth(m)};
        }
        java.util.Calendar c = ArDate.cal(now);
        c.set(java.util.Calendar.MONTH, 0);
        c.set(java.util.Calendar.DAY_OF_MONTH, 1);
        long from = ArDate.startOfDay(c.getTimeInMillis());
        return new long[]{from, ArDate.endOfDay(now)};
    }

    private String periodName() {
        if (period == 0) return "النهاردة";
        if (period == 1) return "الأسبوع ده";
        if (period == 3) return "السنة دي";
        long m = ArDate.addMonths(System.currentTimeMillis(), monthOffset);
        return ArDate.MONTHS[ArDate.cal(m).get(java.util.Calendar.MONTH)] + " "
                + ArDate.cal(m).get(java.util.Calendar.YEAR);
    }

    private View root() {
        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 16));

        LinearLayout bar = Ui.row(this);
        bar.addView(Ui.text(this, Cat.emoji(cat) + " " + Cat.label(cat), 19, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(bar);

        head = Ui.text(this, "", 12, Ui.SUB, false);
        head.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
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
        if (box == null) return;
        box.removeAllViews();
        long[] r = range();
        List<Txn> all = db.list(r[0], r[1]);
        List<Txn> mine = new ArrayList<>();
        long total = 0;
        for (Txn t : all) {
            if (!cat.equals(t.category)) continue;
            mine.add(t);
            if (t.debit) total += t.amount;
        }
        if (head != null) {
            head.setText(periodName() + " · " + mine.size() + " حركة · " + Money.fmtEg(total));
        }

        LinearLayout list = Ui.card(this);
        list.addView(Ui.text(this, "اضغط على أي حركة تعدّلها أو تستبعدها.", 11, Ui.SUB, false));
        if (mine.isEmpty()) {
            list.addView(Ui.spacer(this, 8));
            list.addView(Ui.text(this, "مفيش حركات في التصنيف ده في الفترة دي.", 12, Ui.SUB, false));
        }
        for (final Txn t : mine) {
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            LinearLayout mid = Ui.column(this);
            mid.addView(Ui.text(this, t.merchant.isEmpty() ? "حركة" : t.merchant, 13,
                    Ui.TEXT, false));
            mid.addView(Ui.text(this, ArDate.dayMonth(t.ts) + " · " + ArDate.time(t.ts)
                    + (t.note == null || t.note.isEmpty() ? "" : " · " + t.note), 10, Ui.SUB, false));
            row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.text(this, (t.debit ? "-" : "+") + Money.fmt(t.amount), 13,
                    t.debit ? Ui.EXPENSE : Ui.MINT, true));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Dialogs.txn(CategoryActivity.this, db, t, new Runnable() {
                        @Override public void run() { refresh(); }
                    });
                }
            });
            list.addView(row);
            list.addView(Ui.divider(this));
        }
        box.addView(list);
    }
}
