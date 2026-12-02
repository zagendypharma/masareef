package com.abdalrhman.masareef;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

/**
 * One month on its own: what came in, what went out, the spending split by category, and
 * every movement of that month with the date it was sent and the original message text.
 */
public class MonthActivity extends Activity {
    Db db;
    int offset = 0;      // months back from now
    LinearLayout box;
    TextView title;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        offset = getIntent() == null ? 0 : getIntent().getIntExtra("offset", 0);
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
        long m = ArDate.addMonths(System.currentTimeMillis(), offset);
        return new long[]{ArDate.startOfMonth(m), ArDate.endOfMonth(m)};
    }

    private String monthName() {
        long m = ArDate.addMonths(System.currentTimeMillis(), offset);
        return ArDate.MONTHS[ArDate.cal(m).get(java.util.Calendar.MONTH)] + " "
                + ArDate.cal(m).get(java.util.Calendar.YEAR);
    }

    private View root() {
        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 16));

        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "الشهر", 20, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(head);

        LinearLayout nav = Ui.row(this);
        nav.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        nav.addView(Ui.chip(this, "‹ السابق", offset > -11, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (offset > -11) { offset--; refresh(); }
            }
        }));
        title = Ui.text(this, monthName(), 15, Ui.TEXT, true);
        title.setGravity(Gravity.CENTER);
        nav.addView(title, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(Ui.chip(this, "التالي ›", offset < 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (offset < 0) { offset++; refresh(); }
            }
        }));
        root.addView(nav);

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
        if (title != null) title.setText(monthName());
        box.removeAllViews();
        long[] r = range();
        List<Txn> list = db.list(r[0], r[1]);
        int days = ArDate.cal(r[0]).getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        SummaryText.Stats st = SummaryText.compute(list, days);

        LinearLayout sum = Ui.card(this);
        LinearLayout duo = Ui.row(this);
        LinearLayout c1 = Ui.column(this);
        c1.addView(Ui.text(this, "المصروف", 11, Ui.SUB, false));
        c1.addView(Ui.text(this, Money.fmtEg(st.spent), 19, Ui.EXPENSE, true));
        c1.addView(Ui.text(this, st.expenseCount + " حركة", 10, Ui.SUB, false));
        duo.addView(c1, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout c2 = Ui.column(this);
        c2.addView(Ui.text(this, "الدخل", 11, Ui.SUB, false));
        c2.addView(Ui.text(this, Money.fmtEg(st.income), 19, Ui.MINT, true));
        c2.addView(Ui.text(this, st.incomeCount + " حركة", 10, Ui.SUB, false));
        duo.addView(c2, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sum.addView(duo);
        long net = st.income - st.spent;
        LinearLayout netRow = Ui.row(this);
        netRow.setPadding(0, Ui.dp(this, 12), 0, 0);
        netRow.addView(Ui.text(this, "الفاضل", 12, Ui.SUB, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        netRow.addView(Ui.text(this, (net >= 0 ? "+ " : "− ") + Money.fmtEg(Math.abs(net)), 14,
                net >= 0 ? Ui.MINT : Ui.EXPENSE, true));
        sum.addView(netRow);
        if (st.cashOut > 0) {
            LinearLayout cashRow = Ui.row(this);
            cashRow.setPadding(0, Ui.dp(this, 8), 0, 0);
            cashRow.addView(Ui.text(this, "🏧 سحب كاش (منفصل)", 12, Ui.SUB, false),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            cashRow.addView(Ui.text(this, Money.fmtEg(st.cashOut), 13, Ui.TEXT, true));
            sum.addView(cashRow);
        }
        box.addView(sum);
        box.addView(Ui.spacer(this, 12));

        LinearLayout cat = Ui.card(this);
        cat.addView(Ui.text(this, "المصروف على إيه؟", 15, Ui.TEXT, true));
        if (st.byCat.isEmpty()) {
            cat.addView(Ui.text(this, "مفيش مصروف الشهر ده", 12, Ui.SUB, false));
        } else {
            for (Map.Entry<String, Long> e : st.byCat.entrySet()) {
                cat.addView(catRow(e.getKey(), e.getValue(), st.spent));
            }
        }
        box.addView(cat);
        box.addView(Ui.spacer(this, 12));

        LinearLayout mv = Ui.card(this);
        LinearLayout mh = Ui.row(this);
        mh.addView(Ui.text(this, "حركات الشهر", 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mh.addView(Ui.text(this, list.size() + "", 12, Ui.SUB, true));
        mv.addView(mh);
        TextView hint = Ui.text(this, "اضغط على أي حركة تشوف تاريخها ونص الرسالة الأصلية.",
                11, Ui.SUB, false);
        hint.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        mv.addView(hint);
        if (list.isEmpty()) {
            mv.addView(Ui.text(this, "مفيش حركات الشهر ده", 12, Ui.SUB, false));
        }
        int shown = 0;
        for (final Txn t : list) {
            if (shown >= 400) break;
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            LinearLayout mid = Ui.column(this);
            mid.addView(Ui.text(this, t.merchant.isEmpty() ? "حركة" : t.merchant, 13,
                    Ui.TEXT, false));
            mid.addView(Ui.text(this, ArDate.dayMonth(t.ts) + " · " + ArDate.time(t.ts)
                    + " · " + Cat.label(t.category), 10, Ui.SUB, false));
            row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.text(this, (t.debit ? "-" : "+") + Money.fmt(t.amount), 13,
                    t.debit ? Ui.EXPENSE : Ui.MINT, true));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { details(t); }
            });
            mv.addView(row);
            mv.addView(Ui.divider(this));
            shown++;
        }
        box.addView(mv);
    }

    private View catRow(String key, long amount, long total) {
        LinearLayout col = Ui.column(this);
        col.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 5));
        LinearLayout row = Ui.row(this);
        row.addView(Ui.text(this, Cat.emoji(key) + " " + Cat.label(key), 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        long pct = total <= 0 ? 0 : Math.round(amount * 100.0 / total);
        row.addView(Ui.text(this, Money.fmtEg(amount) + " · " + pct + "%", 11, Ui.SUB, true));
        col.addView(row);
        LinearLayout bar = Ui.row(this);
        bar.setBackground(Ui.solid(this, 0x22FFFFFF, 6));
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 9));
        lp.setMargins(0, Ui.dp(this, 6), 0, 0);
        bar.setLayoutParams(lp);
        int p = (int) Math.max(0, Math.min(100, pct));
        if (p > 0) {
            View fill = new View(this);
            fill.setBackground(Ui.solid(this, Cat.color(key), 6));
            bar.addView(fill, Ui.lp(0, Ui.dp(this, 9), p));
        }
        if (p < 100) bar.addView(new View(this), Ui.lp(0, Ui.dp(this, 9), 100 - p));
        col.addView(bar);
        return col;
    }

    private void details(final Txn t) {
        LinearLayout c = Ui.column(this);
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        c.addView(Ui.text(this, t.merchant.isEmpty() ? "حركة" : t.merchant, 17, Ui.TEXT, true));
        TextView amt = Ui.text(this, (t.debit ? "- " : "+ ") + Money.fmtEg(t.amount), 24,
                t.debit ? Ui.EXPENSE : Ui.MINT, true);
        amt.setPadding(0, Ui.dp(this, 6), 0, 0);
        c.addView(amt);
        c.addView(Ui.text(this, Cat.emoji(t.category) + " " + Cat.label(t.category) + " · "
                + Accounts.label(t), 11, Ui.SUB, false));
        c.addView(Ui.spacer(this, 6));
        c.addView(Ui.text(this, "تاريخ الحركة: " + ArDate.dayMonthYear(t.ts) + " · "
                + ArDate.time(t.ts), 11, Ui.SUB, false));
        if (t.smsTs > 0) {
            c.addView(Ui.text(this, "الرسالة وصلت: " + ArDate.dayMonthYear(t.smsTs) + " · "
                    + ArDate.time(t.smsTs), 11, Ui.SUB, false));
        }
        c.addView(Ui.spacer(this, 8));
        c.addView(Ui.text(this, "نص الرسالة الأصلية", 12, Ui.TEXT, true));
        TextView raw = Ui.text(this, t.raw == null || t.raw.isEmpty() ? "—" : t.raw, 12,
                Ui.SUB, false);
        raw.setLineSpacing(Ui.dp(this, 4), 1f);
        raw.setPadding(0, Ui.dp(this, 6), 0, 0);
        c.addView(raw);

        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setView(sv);
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.solid(this, 0xFF0F2521, 24));
        }
    }
}
