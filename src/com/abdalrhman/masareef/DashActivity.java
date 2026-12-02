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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The full dashboard: every number of the period on one screen, and every card, row and
 * chip opens the movements behind it in {@link DrillActivity}, where each one can be edited.
 */
public class DashActivity extends Activity {
    Db db;
    LinearLayout box;
    TextView rangeText;
    int period = 2;        // 0 day, 1 week, 2 month, 3 last month, 4 three months, 5 year
    int mode = 0;          // 0 everything, 1 income only, 2 expenses only

    static final String[] PERIODS = {"اليوم", "الأسبوع", "الشهر", "الشهر اللي فات",
            "3 شهور", "السنة"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        Cat.separateCash = !"0".equals(db.kv("cash_separate", "1"));
        if (getIntent() != null) mode = getIntent().getIntExtra("mode", 0);
        period = db.kvInt("dash_period", 2);
        if (period < 0 || period > 5) period = 2;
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
        bar.addView(Ui.text(this, title(), 21, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(Ui.chip(this, "رجوع", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(bar);

        LinearLayout modes = Ui.row(this);
        String[] ml = {"الكل", "الدخل", "المصروفات"};
        for (int k = 0; k < 3; k++) {
            final int idx = k;
            LinearLayout.LayoutParams mlp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMargins(0, Ui.dp(this, 8), Ui.dp(this, 6), 0);
            modes.addView(Ui.button(this, ml[k], mode == k, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    mode = idx;
                    refresh();
                }
            }), mlp);
        }
        root.addView(modes);

        rangeText = Ui.text(this, "", 12, Ui.SUB, false);
        rangeText.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        root.addView(rangeText);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        box = Ui.column(this);
        sv.addView(box, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(Ui.footer(this));
        return root;
    }

    private String title() {
        if (mode == 1) return "داشبورد الدخل";
        if (mode == 2) return "داشبورد المصروفات";
        return "الداشبورد";
    }

    private long[] range() {
        long now = System.currentTimeMillis();
        switch (period) {
            case 0: return new long[]{ArDate.startOfDay(now), ArDate.endOfDay(now)};
            case 1: return new long[]{ArDate.startOfWeek(now), ArDate.endOfDay(now)};
            case 3: {
                long m = ArDate.addMonths(now, -1);
                return new long[]{ArDate.startOfMonth(m), ArDate.endOfMonth(m)};
            }
            case 4: {
                long m = ArDate.addMonths(now, -2);
                return new long[]{ArDate.startOfMonth(m), ArDate.endOfDay(now)};
            }
            case 5: {
                java.util.Calendar c = ArDate.cal(now);
                c.set(java.util.Calendar.MONTH, 0);
                c.set(java.util.Calendar.DAY_OF_MONTH, 1);
                return new long[]{ArDate.startOfDay(c.getTimeInMillis()), ArDate.endOfDay(now)};
            }
            default:
                return new long[]{ArDate.startOfMonth(now), ArDate.endOfDay(now)};
        }
    }

    private String rangeLabel() {
        long[] r = range();
        return PERIODS[period] + " · " + ArDate.range(r[0], r[1]);
    }

    private void open(String title, String kind, String value, int dir) {
        long[] r = range();
        openRange(title, kind, value, dir, r[0], r[1]);
    }

    private void openRange(String title, String kind, String value, int dir,
                           long from, long to) {
        Intent i = new Intent(this, DrillActivity.class);
        i.putExtra("title", title);
        i.putExtra("kind", kind);
        i.putExtra("value", value);
        i.putExtra("dir", dir);
        i.putExtra("from", from);
        i.putExtra("to", to);
        startActivity(i);
    }

    private void refresh() {
        box.removeAllViews();
        if (rangeText != null) rangeText.setText(rangeLabel());
        long[] r = range();
        List<Txn> list = db.list(r[0], r[1]);
        int days = Math.max(1, (int) ((ArDate.startOfDay(r[1]) - ArDate.startOfDay(r[0]))
                / 86400000L) + 1);
        SummaryText.Stats st = SummaryText.compute(list, days);

        // period chips
        LinearLayout chips = Ui.row(this);
        for (int k = 0; k < PERIODS.length; k++) {
            final int idx = k;
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            chips.addView(Ui.chip(this, PERIODS[k], period == k, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    period = idx;
                    db.setKv("dash_period", "" + idx);
                    refresh();
                }
            }), lp);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        box.addView(hs);
        box.addView(Ui.spacer(this, 12));

        // money: spent, income, left, cash
        LinearLayout money = Ui.card(this);
        money.addView(Ui.text(this, "الفترة من " + ArDate.range(r[0], r[1]), 12, Ui.SUB, false));
        LinearLayout duo = Ui.row(this);
        if (mode != 1) {
            duo.addView(block("المصروف", st.spent, Ui.EXPENSE, st.expenseCount + " حركة",
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { open("المصروف", "expense", "", 1); }
                    }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        if (mode != 2) {
            duo.addView(block("الدخل", st.income, Ui.MINT, st.incomeCount + " حركة",
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { open("الدخل", "income", "", 2); }
                    }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        money.addView(duo);

        long net = st.income - st.spent;
        if (mode == 0) {
            money.addView(line("الفاضل في الفترة", (net >= 0 ? "+ " : "− ")
                            + Money.fmtEg(Math.abs(net)), net >= 0 ? Ui.MINT : Ui.EXPENSE,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { open("الفاضل", "all", "", 0); }
                    }));
        }
        money.addView(line("عدد الحركات", "" + st.count, Ui.TEXT,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { open("كل الحركات", "all", "", 0); }
                }));
        if (days > 1) {
            money.addView(line("متوسط اليوم", Money.fmtEg(st.spent / days), Ui.TEXT,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { open("المصروف", "expense", "", 1); }
                    }));
        }
        if (st.biggest > 0) {
            money.addView(line("أكبر حركة", st.biggestMerchant + " · " + Money.fmtEg(st.biggest),
                    Ui.TEXT, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            open("أكبر حركة", "merchant", st.biggestMerchant, 1);
                        }
                    }));
        }
        box.addView(money);
        box.addView(Ui.spacer(this, 12));

        if (mode != 1) {
        // cash withdrawals
        LinearLayout cash = Ui.card(this);
        cash.addView(Ui.text(this, "سحب الكاش (ATM)", 15, Ui.TEXT, true));
        cash.addView(Ui.text(this, Cat.separateCash
                ? "السحب بيتعرض لوحده ومش محسوب في إجمالي المصروف."
                : "السحب محسوب مصروف عادي حسب الإعدادات.", 11, Ui.SUB, false));
        cash.addView(line("إجمالي السحب", Money.fmtEg(st.cashOut) + " · "
                        + st.cashOutCount + " مرة", Ui.TEXT,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { open("سحب كاش", "cash", "", 1); }
                }));
        long untagged = 0;
        for (Txn t : list) if (t.debit && t.cash && !t.cashTagged) untagged += t.amount;
        cash.addView(line("لسه مصنّفناش صرفه في إيه", Money.fmtEg(untagged), Ui.SUB,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { open("سحب لسه", "untagged", "", 1); }
                }));
        box.addView(cash);
        box.addView(Ui.spacer(this, 12));

        }
        if (mode != 1) {
        // spending by category
        LinearLayout cats = Ui.card(this);
        LinearLayout ch = Ui.row(this);
        ch.addView(Ui.text(this, "المصروف على إيه", 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ch.addView(Ui.chip(this, "الكل ›", false, new View.OnClickListener() {
            @Override public void onClick(View v) { open("المصروف", "expense", "", 1); }
        }));
        cats.addView(ch);
        if (st.byCat.isEmpty()) {
            cats.addView(Ui.text(this, "مفيش مصروف في الفترة دي", 12, Ui.SUB, false));
        } else {
            for (final Map.Entry<String, Long> e : st.byCat.entrySet()) {
                int n = 0;
                for (Txn t : list) if (t.debit && e.getKey().equals(t.category)) n++;
                cats.addView(bar(Cat.emoji(e.getKey()) + " " + Cat.label(e.getKey()),
                        e.getValue(), st.spent, Cat.color(e.getKey()), n + " حركة",
                        new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(Cat.label(e.getKey()), "cat", e.getKey(), 0);
                            }
                        }));
            }
        }
        box.addView(cats);
        box.addView(Ui.spacer(this, 12));

        }
        if (mode != 2) {
        // income by source
        Map<String, Long> incomeBy = new LinkedHashMap<>();
        for (Txn t : list) {
            if (t.debit) continue;
            String k = t.merchant.isEmpty() ? "دخل" : t.merchant;
            Long v = incomeBy.get(k);
            incomeBy.put(k, v == null ? t.amount : v + t.amount);
        }
        if (!incomeBy.isEmpty()) {
            LinearLayout inc = Ui.card(this);
            inc.addView(Ui.text(this, "الدخل جاي من إيه", 15, Ui.TEXT, true));
            for (final Map.Entry<String, Long> e : incomeBy.entrySet()) {
                inc.addView(bar(e.getKey(), e.getValue(), st.income, Ui.MINT, "",
                        new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(e.getKey(), "merchant", e.getKey(), 2);
                            }
                        }));
            }
            box.addView(inc);
            box.addView(Ui.spacer(this, 12));
        }

        }
        if (mode != 1) {
        // banks and wallets
        Map<String, long[]> acc = new LinkedHashMap<>();
        for (Txn t : list) {
            if (!t.debit || Cat.isSeparatedCash(t)) continue;
            String k = Accounts.label(t);
            long[] v = acc.get(k);
            if (v == null) { v = new long[]{0, 0}; acc.put(k, v); }
            v[0] += t.amount;
            v[1]++;
        }
        if (!acc.isEmpty()) {
            LinearLayout banks = Ui.card(this);
            banks.addView(Ui.text(this, "البنوك والمحافظ", 15, Ui.TEXT, true));
            for (final Map.Entry<String, long[]> e : acc.entrySet()) {
                banks.addView(bar(e.getKey(), e.getValue()[0], st.spent, Ui.ACCENT,
                        e.getValue()[1] + " حركة", new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(e.getKey(), "account", e.getKey(), 1);
                            }
                        }));
            }
            box.addView(banks);
            box.addView(Ui.spacer(this, 12));
        }

        }
        if (mode != 1) {
        // top merchants
        if (!st.byMerchant.isEmpty()) {
            LinearLayout mer = Ui.card(this);
            mer.addView(Ui.text(this, "أعلى التجار", 15, Ui.TEXT, true));
            int i = 0;
            for (final Map.Entry<String, Long> e : st.byMerchant.entrySet()) {
                if (i++ >= 8) break;
                mer.addView(bar(e.getKey(), e.getValue(), st.spent, 0xFF8892A0, "",
                        new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(e.getKey(), "merchant", e.getKey(), 1);
                            }
                        }));
            }
            box.addView(mer);
            box.addView(Ui.spacer(this, 12));
        }

        }
        if (mode != 1) {
        // recurring payments (from all history, not just this period)
        List<Recurring.Item> rec = Recurring.detect(db.all(), db.recurring());
        if (!rec.isEmpty()) {
            LinearLayout rc = Ui.card(this);
            rc.addView(Ui.text(this, "المصاريف المتكررة", 15, Ui.TEXT, true));
            for (final Recurring.Item it : rec) {
                String label = it.label.isEmpty() ? it.merchant : it.label;
                rc.addView(line(label + " · " + Recurring.periodLabel(it.periodDays),
                        Money.fmtEg(it.amount), Ui.TEXT, new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(it.label.isEmpty() ? it.merchant : it.label,
                                        "recurring", it.key, 1);
                            }
                        }));
            }
            box.addView(rc);
            box.addView(Ui.spacer(this, 12));
        }

        }
        if (mode != 1) {
        // budgets
        Map<String, Long> budgets = db.budgets();
        if (!budgets.isEmpty()) {
            long mFrom = ArDate.startOfMonth(System.currentTimeMillis());
            long mTo = ArDate.endOfMonth(System.currentTimeMillis());
            SummaryText.Stats ms = SummaryText.compute(db.list(mFrom, mTo), 1);
            LinearLayout bc = Ui.card(this);
            bc.addView(Ui.text(this, "ميزانية الشهر", 15, Ui.TEXT, true));
            for (final Map.Entry<String, Long> e : budgets.entrySet()) {
                if ("TOTAL".equals(e.getKey())) continue;
                long spent = ms.byCat.containsKey(e.getKey()) ? ms.byCat.get(e.getKey()) : 0;
                long cap = e.getValue();
                String tail = Money.fmtEg(spent) + " من " + Money.fmtEg(cap);
                bc.addView(bar(Cat.emoji(e.getKey()) + " " + Cat.label(e.getKey()), spent,
                        Math.max(cap, 1), spent > cap ? Ui.EXPENSE : Cat.color(e.getKey()),
                        tail, new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                open(Cat.label(e.getKey()), "cat", e.getKey(), 1);
                            }
                        }));
            }
            box.addView(bc);
            box.addView(Ui.spacer(this, 12));
        }

        }
        if (mode != 1) {
        // review queue
        List<Txn> queue = new ArrayList<>();
        for (Txn t : list) {
            if (t.debit && !t.cash && (t.needsReview || Cat.UNCATEGORIZED.equals(t.category)
                    || Cat.OTHER.equals(t.category))) queue.add(t);
        }
        LinearLayout rev = Ui.card(this);
        rev.addView(Ui.text(this, "محتاجة مراجعة", 15, Ui.TEXT, true));
        rev.addView(Ui.text(this, queue.isEmpty() ? "كل حاجة متصنّفة، مفيش حاجة مستنية."
                : queue.size() + " حركة لسه محتاجة تصنيف", 12, Ui.SUB, false));
        rev.addView(line("افتح القائمة", queue.size() + " حركة", Ui.ACCENT,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { open("محتاجة مراجعة", "review", "", 1); }
                }));
        box.addView(rev);
        box.addView(Ui.spacer(this, 12));

        }
        // month by month, each bar opens that month
        LinearLayout months = Ui.card(this);
        months.addView(Ui.text(this, mode == 1 ? "الدخل شهر بشهر" : "المصروف شهر بشهر",
                15, Ui.TEXT, true));
        long now = System.currentTimeMillis();
        long max = 1;
        long[] vals = new long[6];
        long[] frm = new long[6];
        long[] tto = new long[6];
        for (int k = 0; k < 6; k++) {
            long m = ArDate.addMonths(now, -(5 - k));
            frm[k] = ArDate.startOfMonth(m);
            tto[k] = ArDate.endOfMonth(m);
            long sum = 0;
            for (Txn t : db.list(frm[k], tto[k])) {
                if (mode == 1) {
                    if (!t.debit) sum += t.amount;
                } else {
                    if (t.debit && !Cat.isSeparatedCash(t)) sum += t.amount;
                }
            }
            vals[k] = sum;
            if (sum > max) max = sum;
        }
        for (int k = 0; k < 6; k++) {
            final int idx = k;
            String name = ArDate.MONTHS[ArDate.cal(frm[k]).get(java.util.Calendar.MONTH)];
            months.addView(bar(name, vals[k], max,
                    mode == 1 ? Ui.MINT : Ui.ACCENT, "", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            openRange(mode == 1 ? "الدخل" : "المصروف",
                                    mode == 1 ? "income" : "expense", "", mode == 1 ? 2 : 1,
                                    frm[idx], tto[idx]);
                        }
                    }));
        }
        box.addView(months);
        box.addView(Ui.spacer(this, 12));

        // last movements of the period
        LinearLayout last = Ui.card(this);
        LinearLayout lh = Ui.row(this);
        lh.addView(Ui.text(this, "آخر الحركات", 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lh.addView(Ui.chip(this, "الكل ›", false, new View.OnClickListener() {
            @Override public void onClick(View v) { open("كل الحركات", "all", "", 0); }
        }));
        last.addView(lh);
        int shown = 0;
        for (final Txn t : list) {
            if (mode == 1 && t.debit) continue;
            if (mode == 2 && !t.debit) continue;
            if (shown++ >= 8) break;
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            LinearLayout mid = Ui.column(this);
            mid.addView(Ui.text(this, t.merchant.isEmpty() ? "حركة" : t.merchant, 14, Ui.TEXT, false));
            mid.addView(Ui.text(this, Cat.emoji(t.category) + " " + Cat.label(t.category)
                    + " · " + ArDate.dayMonth(t.ts), 10, Ui.SUB, false));
            row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.text(this, (t.debit ? "-" : "+") + Money.fmt(t.amount), 14,
                    t.debit ? Ui.EXPENSE : Ui.MINT, true));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Dialogs.editTxn(DashActivity.this, db, t, new Runnable() {
                        @Override public void run() { refresh(); }
                    });
                }
            });
            last.addView(row);
        }
        if (shown == 0) last.addView(Ui.text(this, "مفيش حركات في الفترة دي", 12, Ui.SUB, false));
        box.addView(last);
        box.addView(Ui.spacer(this, 12));
        box.addView(Ui.text(this, "كل رقم هنا بيفتح الحركات اللي وراه، وكل حركة تتعدّل أو تتستبعد.",
                11, Ui.SUB, false));
    }

    private View block(String label, long value, int color, String foot,
                       View.OnClickListener click) {
        LinearLayout b = Ui.column(this);
        b.setPadding(Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2), 0);
        b.addView(Ui.text(this, label, 12, Ui.SUB, false));
        TextView v = Ui.text(this, Money.fmtEg(value), 20, color, true);
        v.setPadding(0, Ui.dp(this, 4), 0, 0);
        v.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            v.setAutoSizeTextTypeUniformWithConfiguration(11, 20, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        b.addView(v);
        b.addView(Ui.text(this, foot, 10, Ui.SUB, false));
        b.setOnClickListener(click);
        return b;
    }

    private View line(String label, String value, int color, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 11));
        row.addView(Ui.text(this, label, 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(this, value, 13, color, true));
        row.addView(Ui.text(this, " ›", 14, Ui.SUB, false));
        row.setOnClickListener(click);
        return row;
    }

    /** A label, a bar, the money, and a tap that opens the movements behind it. */
    private View bar(String label, long value, long total, int color, String foot,
                     View.OnClickListener click) {
        LinearLayout col = Ui.column(this);
        col.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout top = Ui.row(this);
        top.addView(Ui.text(this, label, 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Ui.text(this, Money.fmtEg(value), 13, Ui.TEXT, true));
        top.addView(Ui.text(this, " ›", 13, Ui.SUB, false));
        col.addView(top);
        LinearLayout track = Ui.row(this);
        track.setBackground(Ui.solid(this, 0x18FFFFFF, 6));
        View fill = new View(this);
        int pct = total <= 0 ? 0 : (int) Math.min(100, Math.round(value * 100.0 / total));
        fill.setBackground(Ui.solid(this, color, 6));
        LinearLayout.LayoutParams fp = Ui.lp(0, Ui.dp(this, 6), Math.max(0.02f, pct / 100f));
        LinearLayout.LayoutParams rest = Ui.lp(0, Ui.dp(this, 6), Math.max(0.0001f, 1f - pct / 100f));
        track.addView(fill, fp);
        View empty = new View(this);
        track.addView(empty, rest);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        tp.setMargins(0, Ui.dp(this, 6), 0, 0);
        col.addView(track, tp);
        if (foot != null && !foot.isEmpty()) {
            col.addView(Ui.text(this, foot + " · " + pct + "%", 10, Ui.SUB, false));
        }
        col.setOnClickListener(click);
        return col;
    }
}
