package com.abdalrhman.masareef;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    static final int REQ_SMS = 10;
    static final int REQ_CSV = 11;

    Db db;
    FrameLayout frame;
    LinearLayout navBar;
    TextView[] navItems = new TextView[4];
    int tab = 0;
    int dashPeriod = 2;        // 0 day, 1 week, 2 month, 3 last 12 months
    int dashMonthOffset = 0;   // 0 = this month, -1 = last month, ... -11
    int homeMode = 0;          // 0 both, 1 income only, 2 expenses only (swapped in place)
    int sumPeriod = 1;    // 0 day, 1 week, 2 month, 3 last month
    int txnFilter = 0;    // 0 all, 1 out, 2 in, 3 cash
    String lastSummary = "";

    static final String[] PERIODS = {"اليوم", "الأسبوع", "الشهر", "12 شهر"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        Cat.separateCash = !"0".equals(db.kv("cash_separate", "1"));
        homeMode = db.kvInt("home_mode", 0);
        if (db.kvInt("country_set", 0) == 0) {
            db.applyCountry(db.kv("country", "eg"));
            db.setKv("country_set", "1");
        }
        getWindow().setStatusBarColor(Ui.BG_TOP);
        getWindow().setNavigationBarColor(Ui.BG_BOTTOM);
        setContentView(rootView());
        WebLookup.fillUnknown(this, 20);
        requestPerms();
        showTab(0);
        ReminderReceiver.schedule(this, db.kvInt("reminder", 1) == 1);
        cleanUpOnce();
        if (db.count() == 0 && hasSmsPermission()) runImport();
    }

    @Override
    protected void onResume() {
        super.onResume();
        showTab(tab);
    }

    private View rootView() {
        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        frame = new FrameLayout(this);
        root.addView(frame, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        navBar = buildNav();
        LinearLayout.LayoutParams np = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        np.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 12));
        root.addView(navBar, np);
        root.addView(Ui.footer(this));
        return root;
    }

    private LinearLayout buildNav() {
        LinearLayout bar = Ui.row(this);
        bar.setBackground(Ui.glass(this, 24));
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        String[] labels = {"الرئيسية", "الحركات", "الملخص", "الإعدادات"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, labels[i], 13, Ui.SUB, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(idx); }
            });
            navItems[i] = t;
            bar.addView(t, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return bar;
    }

    void showTab(int i) {
        tab = i;
        for (int k = 0; k < navItems.length; k++) {
            boolean on = k == i;
            navItems[k].setTextColor(on ? Ui.ACCENT_DARK : Ui.SUB);
            navItems[k].setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            navItems[k].setBackground(on ? Ui.solid(this, Ui.ACCENT, 18) : null);
        }
        frame.removeAllViews();
        View v;
        if (i == 0) v = dashboard();
        else if (i == 1) v = Screens.txns(this);
        else if (i == 2) v = Screens.summary(this);
        else v = Screens.settings(this);
        frame.addView(v);
    }

    LinearLayout column() {
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 16);
        col.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 20));
        return col;
    }

    ScrollView wrap(LinearLayout col) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(col, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    long[] monthRange(int offset) {
        long m = ArDate.addMonths(System.currentTimeMillis(), offset);
        return new long[]{ArDate.startOfMonth(m), ArDate.endOfMonth(m)};
    }

    long[] range(int p) {
        long now = System.currentTimeMillis();
        if (p == 0) return new long[]{ArDate.startOfDay(now), ArDate.endOfDay(now)};
        if (p == 1) return new long[]{ArDate.startOfWeek(now), ArDate.endOfDay(now)};
        if (p == 2) return monthRange(dashMonthOffset);
        return new long[]{startOfYear(now), ArDate.endOfDay(now)};
    }

    /** The same length of time, one step earlier, for the up / down comparison. */
    long[] prevRange(int p) {
        long now = System.currentTimeMillis();
        if (p == 0) {
            long y = ArDate.addDays(now, -1);
            return new long[]{ArDate.startOfDay(y), ArDate.endOfDay(y)};
        }
        if (p == 1) {
            long s = ArDate.addDays(ArDate.startOfWeek(now), -7);
            return new long[]{s, s + 7 * 86400000L - 1};
        }
        if (p == 2) return monthRange(dashMonthOffset - 1);
        long lastYear = startOfYear(now);
        java.util.Calendar c = ArDate.cal(lastYear);
        c.add(java.util.Calendar.YEAR, -1);
        long from = c.getTimeInMillis();
        return new long[]{from, lastYear - 1};
    }

    int periodDays(int p) {
        if (p == 0) return 1;
        if (p == 1) return 7;
        if (p == 3) {
            long start = startOfYear(System.currentTimeMillis());
            return (int) Math.max(1, (System.currentTimeMillis() - start) / 86400000L + 1);
        }
        long[] r = range(2);
        return ArDate.cal(r[0]).getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
    }

    String prevName() {
        return dashPeriod == 0 ? "امبارح"
                : dashPeriod == 1 ? "الأسبوع اللي فات"
                : dashPeriod == 2 ? "الشهر اللي فات" : "السنة اللي فاتت";
    }

    String monthName(int offset) {
        long m = ArDate.addMonths(System.currentTimeMillis(), offset);
        return ArDate.MONTHS[ArDate.cal(m).get(java.util.Calendar.MONTH)] + " "
                + ArDate.cal(m).get(java.util.Calendar.YEAR);
    }

    String rangeLabel(int p) {
        long now = System.currentTimeMillis();
        if (p == 0) return ArDate.dayName(now) + " · " + ArDate.dayMonth(now);
        if (p == 1) return "من " + ArDate.dayMonth(ArDate.startOfWeek(now)) + " إلى "
                + ArDate.dayMonth(now);
        if (p == 2) return monthName(dashMonthOffset);
        return "سنة " + ArDate.cal(now).get(java.util.Calendar.YEAR);
    }

    String chipLabel(int p) {
        long now = System.currentTimeMillis();
        if (p == 0) return "اليوم · " + ArDate.dayMonth(now);
        if (p == 1) return "الأسبوع · " + ArDate.dayMonth(ArDate.startOfWeek(now)) + " - "
                + ArDate.dayMonth(now);
        if (p == 2) return ArDate.MONTHS[ArDate.cal(ArDate.addMonths(now, dashMonthOffset))
                .get(java.util.Calendar.MONTH)];
        return "سنة " + ArDate.cal(now).get(java.util.Calendar.YEAR);
    }

    long startOfYear(long ts) {
        java.util.Calendar c = ArDate.cal(ts);
        c.set(java.util.Calendar.DAY_OF_YEAR, 1);
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    // ---------------------------------------------------------------- dashboard

    private View dashboard() {
        LinearLayout col = column();
        col.addView(Ui.text(this, "مصاريفي", 26, Ui.TEXT, true));
        TextView sub = Ui.text(this, "مصاريفك من رسائل البنك والمحافظ — كل حاجة على تلفونك",
                12, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 14));
        col.addView(sub);

        LinearLayout chips = Ui.row(this);
        for (int i = 0; i < PERIODS.length; i++) {
            final int idx = i;
            TextView chip = Ui.chip(this, chipLabel(i), dashPeriod == i,
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx == 2 && dashPeriod != 2) dashMonthOffset = 0;
                    dashPeriod = idx;
                    showTab(0);
                }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            chips.addView(chip, lp);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        col.addView(hs);
        if (dashPeriod == 2) col.addView(monthNav());
        col.addView(Ui.spacer(this, 12));

        long[] r = range(dashPeriod);
        long[] pr = prevRange(dashPeriod);
        List<Txn> list = db.list(r[0], r[1]);
        List<Txn> prevList = db.list(pr[0], pr[1]);
        SummaryText.Stats st = SummaryText.compute(list, periodDays(dashPeriod));
        SummaryText.Stats pst = SummaryText.compute(prevList, periodDays(dashPeriod));

        col.addView(heroCard(st, pst));
        col.addView(Ui.spacer(this, 12));
        if (dashPeriod == 2) {
            col.addView(Ui.button(this, "كل حركات الشهر والتصنيفات", false,
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    android.content.Intent i = new android.content.Intent(MainActivity.this,
                            MonthActivity.class);
                    i.putExtra("offset", dashMonthOffset);
                    startActivity(i);
                }
            }));
            col.addView(Ui.spacer(this, 12));
        }

        int pendingCash = db.pendingCash().size();
        int pendingMerchants = countReview();
        if (pendingCash + pendingMerchants > 0) {
            LinearLayout rev = Ui.card(this);
            rev.setBackground(Ui.outline(this, 0x99FCD34D, 22));
            rev.addView(Ui.text(this, "فيه " + (pendingCash + pendingMerchants)
                    + " حاجة محتاجة منك", 15, Ui.TEXT, true));
            TextView note = Ui.text(this, pendingCash > 0
                    ? pendingCash + " سحب كاش و " + pendingMerchants + " مكان مش معروف — "
                            + "كل إجابة بتتحفظ مرة واحدة"
                    : pendingMerchants + " مكان مش معروف — اختر تصنيفه مرة واحدة وخلاص",
                    12, Ui.SUB, false);
            note.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
            rev.addView(note);
            rev.addView(Ui.button(this, "افتح المراجعة", true, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new android.content.Intent(MainActivity.this, ReviewActivity.class));
                }
            }));
            col.addView(rev);
            col.addView(Ui.spacer(this, 12));
        }

        homeButtons(col);
        col.addView(Ui.spacer(this, 14));

        if (homeMode == 1) {
            incomeSection(col, list, st);
        }
        if (homeMode != 1) {
        if (st.spent > 0) {
            LinearLayout cat = Ui.card(this);
            LinearLayout ch = Ui.row(this);
            ch.addView(Ui.text(this, "المصروف على إيه؟", 15, Ui.TEXT, true),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            ch.addView(Ui.text(this, Money.fmtEg(st.spent), 13, Ui.EXPENSE, true));
            cat.addView(ch);

            Charts.Donut donut = new Charts.Donut(this);
            List<Long> vals = new ArrayList<>();
            List<Integer> cols = new ArrayList<>();
            int shown = 0;
            long rest = 0;
            for (Map.Entry<String, Long> e : st.byCat.entrySet()) {
                if (shown < 5) {
                    vals.add(e.getValue());
                    cols.add(Cat.color(e.getKey()));
                    shown++;
                } else {
                    rest += e.getValue();
                }
            }
            if (rest > 0) {
                vals.add(rest);
                cols.add(0xFF8892A0);
            }
            donut.setData(vals, cols, Money.fmt(st.spent));
            LinearLayout.LayoutParams dp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 180));
            dp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
            cat.addView(donut, dp);
            int i = 0;
            for (Map.Entry<String, Long> e : st.byCat.entrySet()) {
                if (i >= 6) break;
                final String catKey = e.getKey();
                View catRowView = shareRow(Cat.emoji(catKey) + " " + Cat.label(catKey),
                        e.getValue(), st.spent, Cat.color(catKey));
                catRowView.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        android.content.Intent ci = new android.content.Intent(MainActivity.this,
                                CategoryActivity.class);
                        ci.putExtra("cat", catKey);
                        ci.putExtra("period", dashPeriod);
                        ci.putExtra("offset", dashMonthOffset);
                        startActivity(ci);
                    }
                });
                cat.addView(catRowView);
                i++;
            }
            col.addView(cat);
            col.addView(Ui.spacer(this, 12));
        }

        if (dashPeriod == 3) {
            col.addView(yearCard());
            col.addView(Ui.spacer(this, 12));
        }

        LinearLayout trend = Ui.card(this);
        LinearLayout th = Ui.row(this);
        th.addView(Ui.text(this, "آخر 7 أيام", 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        long week = 0;
        long[] days = new long[7];
        String[] labels = new String[7];
        for (int i = 0; i < 7; i++) {
            long day = ArDate.addDays(ArDate.startOfDay(System.currentTimeMillis()), -(6 - i));
            List<Txn> dl = db.list(ArDate.startOfDay(day), ArDate.endOfDay(day));
            SummaryText.Stats ds = SummaryText.compute(dl, 1);
            days[i] = ds.spent;
            week += ds.spent;
            labels[i] = ArDate.dayName(day).replace("ال", "");
        }
        th.addView(Ui.text(this, Money.fmtEg(week), 13, Ui.SUB, true));
        trend.addView(th);
        Charts.Bars bars = new Charts.Bars(this);
        bars.setData(days, labels, 6);
        LinearLayout.LayoutParams bp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 130));
        bp.setMargins(0, Ui.dp(this, 12), 0, 0);
        trend.addView(bars, bp);
        TextView avg = Ui.text(this, "متوسط اليوم " + Money.fmtEg(week / 7), 11, Ui.SUB, false);
        avg.setPadding(0, Ui.dp(this, 8), 0, 0);
        trend.addView(avg);
        col.addView(trend);
        col.addView(Ui.spacer(this, 12));

        Map<String, Long> acc = new LinkedHashMap<>();
        for (Txn t : list) {
            if (!t.debit || Cat.isSeparatedCash(t)) continue;
            String k = Accounts.label(t);
            Long v = acc.get(k);
            acc.put(k, v == null ? t.amount : v + t.amount);
        }
        if (!acc.isEmpty()) {
            LinearLayout ac = Ui.card(this);
            ac.addView(Ui.text(this, "المحافظ والحسابات", 15, Ui.TEXT, true));
            for (Map.Entry<String, Long> e : acc.entrySet()) {
                ac.addView(shareRow(e.getKey(), e.getValue(), st.spent, Ui.ACCENT));
            }
            col.addView(ac);
            col.addView(Ui.spacer(this, 12));
        }

        Map<String, Long> budgets = db.budgets();
        if (!budgets.isEmpty()) {
            LinearLayout bc = Ui.card(this);
            bc.addView(Ui.text(this, "الميزانية الشهرية", 15, Ui.TEXT, true));
            long[] mr = range(2);
            List<Txn> ml = db.list(mr[0], mr[1]);
            SummaryText.Stats ms = SummaryText.compute(ml, 1);
            for (Map.Entry<String, Long> e : budgets.entrySet()) {
                if ("TOTAL".equals(e.getKey())) continue;
                long spent = ms.byCat.containsKey(e.getKey()) ? ms.byCat.get(e.getKey()) : 0;
                bc.addView(budgetRow(e.getKey(), spent, e.getValue()));
            }
            col.addView(bc);
            col.addView(Ui.spacer(this, 12));
        }

        if (!st.byMerchant.isEmpty()) {
            LinearLayout top = Ui.card(this);
            top.addView(Ui.text(this, "أكتر أماكن بتصرف فيها", 15, Ui.TEXT, true));
            int i = 0;
            for (Map.Entry<String, Long> e : st.byMerchant.entrySet()) {
                if (i >= 5) break;
                top.addView(shareRow(e.getKey(), e.getValue(), st.spent, 0xFF8892A0));
                i++;
            }
            col.addView(top);
        }
        }
        return wrap(col);
    }

    /** The pair that swaps the home cards in place, and the button to the full dashboard. */
    private void homeButtons(LinearLayout col) {
        LinearLayout quick = Ui.row(this);
        quick.addView(Ui.button(this, "＋ سجّل مصروف", true, new View.OnClickListener() {
            @Override public void onClick(View v) { Dialogs.addTxn(MainActivity.this); }
        }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View gap = new View(this);
        quick.addView(gap, Ui.lp(Ui.dp(this, 10), 1));
        quick.addView(Ui.button(this, "الملخص", false, new View.OnClickListener() {
            @Override public void onClick(View v) { showTab(2); }
        }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(quick);
        col.addView(Ui.spacer(this, 10));

        // الدخل and المصروفات sit together and only change what the home shows
        LinearLayout pair = Ui.row(this);
        String[] pl = {"الدخل", "المصروفات"};
        for (int k = 0; k < pl.length; k++) {
            final int mode = k + 1;
            LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(0, 0, Ui.dp(this, k == 0 ? 6 : 0), 0);
            pair.addView(Ui.button(this, pl[k], homeMode == mode, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    homeMode = homeMode == mode ? 0 : mode;
                    db.setKv("home_mode", "" + homeMode);
                    showTab(0);
                }
            }), lp);
        }
        col.addView(pair);
        if (homeMode != 0) {
            TextView all = Ui.chip(this, "رجّع الاتنين مع بعض", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    homeMode = 0;
                    db.setKv("home_mode", "0");
                    showTab(0);
                }
            });
            all.setPadding(0, Ui.dp(this, 8), 0, 0);
            col.addView(all);
        }
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.button(this, "📊 الداشبورد الكامل", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                android.content.Intent di = new android.content.Intent(MainActivity.this,
                        DashActivity.class);
                di.putExtra("mode", 0);
                startActivity(di);
            }
        }));
        col.addView(Ui.spacer(this, 14));
    }

    /** Where the money came from, on the home screen itself. */
    private void incomeSection(LinearLayout col, List<Txn> list, SummaryText.Stats st) {
        long[] r = range(dashPeriod);
        Map<String, Long> by = new LinkedHashMap<>();
        List<Txn> ins = new ArrayList<>();
        for (Txn t : list) {
            if (t.debit) continue;
            ins.add(t);
            String k = t.merchant.isEmpty() ? "دخل" : t.merchant;
            Long v = by.get(k);
            by.put(k, v == null ? t.amount : v + t.amount);
        }
        LinearLayout card = Ui.card(this);
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "الدخل جاي من إيه؟", 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.text(this, Money.fmtEg(st.income), 13, Ui.MINT, true));
        card.addView(head);
        if (by.isEmpty()) {
            card.addView(Ui.text(this, "مفيش دخل مسجّل في الفترة دي", 12, Ui.SUB, false));
        }
        for (final Map.Entry<String, Long> e : by.entrySet()) {
            card.addView(incomeRow(e.getKey(), e.getValue(), st.income,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            openDrill(e.getKey(), "merchant", e.getKey(), 2);
                        }
                    }));
        }
        card.addView(Ui.spacer(this, 6));
        card.addView(Ui.button(this, "كل الدخل في الفترة", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openDrill("الدخل", "income", "", 2); }
        }));
        col.addView(card);
        col.addView(Ui.spacer(this, 12));

        LinearLayout months = Ui.card(this);
        months.addView(Ui.text(this, "الدخل شهر بشهر", 15, Ui.TEXT, true));
        long now = System.currentTimeMillis();
        long max = 1;
        long[] vals = new long[6];
        final long[] frm = new long[6];
        final long[] tto = new long[6];
        for (int k = 0; k < 6; k++) {
            long m = ArDate.addMonths(now, -(5 - k));
            frm[k] = ArDate.startOfMonth(m);
            tto[k] = ArDate.endOfMonth(m);
            long sum = 0;
            for (Txn t : db.list(frm[k], tto[k])) if (!t.debit) sum += t.amount;
            vals[k] = sum;
            if (sum > max) max = sum;
        }
        for (int k = 0; k < 6; k++) {
            final int idx = k;
            String name = ArDate.MONTHS[ArDate.cal(frm[k]).get(java.util.Calendar.MONTH)];
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            row.addView(Ui.text(this, name, 13, Ui.TEXT, false),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.text(this, Money.fmtEg(vals[k]), 12, Ui.MINT, true));
            row.addView(Ui.text(this, " ›", 13, Ui.SUB, false));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openDrillRange("الدخل", "income", "", 2, frm[idx], tto[idx]);
                }
            });
            months.addView(row);
        }
        col.addView(months);
        col.addView(Ui.spacer(this, 12));

        if (!ins.isEmpty()) {
            LinearLayout last = Ui.card(this);
            last.addView(Ui.text(this, "آخر الدخل", 15, Ui.TEXT, true));
            int i = 0;
            for (final Txn t : ins) {
                if (i++ >= 8) break;
                LinearLayout row = Ui.row(this);
                row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
                LinearLayout mid = Ui.column(this);
                mid.addView(Ui.text(this, t.merchant.isEmpty() ? "دخل" : t.merchant, 14, Ui.TEXT, false));
                mid.addView(Ui.text(this, ArDate.dayName(t.ts) + " " + ArDate.dayMonth(t.ts)
                        + " · " + Accounts.label(t), 10, Ui.SUB, false));
                row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(Ui.text(this, "+" + Money.fmt(t.amount), 14, Ui.MINT, true));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Dialogs.editTxn(MainActivity.this, db, t, new Runnable() {
                            @Override public void run() { showTab(0); }
                        });
                    }
                });
                last.addView(row);
            }
            col.addView(last);
        }
        col.addView(Ui.spacer(this, 12));
    }

    private View incomeRow(String label, long amount, long total, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        LinearLayout mid = Ui.column(this);
        mid.addView(Ui.text(this, label, 13, Ui.TEXT, false));
        int pct = total <= 0 ? 0 : (int) Math.round(amount * 100.0 / total);
        mid.addView(Ui.text(this, pct + "% من الدخل", 10, Ui.SUB, false));
        row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(this, Money.fmtEg(amount), 13, Ui.MINT, true));
        row.addView(Ui.text(this, " ›", 13, Ui.SUB, false));
        row.setOnClickListener(click);
        return row;
    }

    void openDrill(String title, String kind, String value, int dir) {
        long[] r = range(dashPeriod);
        openDrillRange(title, kind, value, dir, r[0], r[1]);
    }

    void openDrillRange(String title, String kind, String value, int dir, long from, long to) {
        android.content.Intent i = new android.content.Intent(this, DrillActivity.class);
        i.putExtra("title", title);
        i.putExtra("kind", kind);
        i.putExtra("value", value);
        i.putExtra("dir", dir);
        i.putExtra("from", from);
        i.putExtra("to", to);
        startActivity(i);
    }

    /** "السابق / التالي" between the last twelve months. */
    private View monthNav() {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 10), 0, 0);
        TextView older = Ui.chip(this, "‹ السابق", dashMonthOffset > -11,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (dashMonthOffset > -11) { dashMonthOffset--; showTab(0); }
                    }
                });
        TextView newer = Ui.chip(this, "التالي ›", dashMonthOffset < 0,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (dashMonthOffset < 0) { dashMonthOffset++; showTab(0); }
                    }
                });
        TextView label = Ui.text(this, monthName(dashMonthOffset), 12, Ui.TEXT, true);
        label.setGravity(Gravity.CENTER);
        row.addView(older);
        row.addView(label, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(newer);
        return row;
    }

    /** Every month of the current year, December back to January, each one tappable. */
    private View yearCard() {
        LinearLayout card = Ui.card(this);
        long now = System.currentTimeMillis();
        int year = ArDate.cal(now).get(java.util.Calendar.YEAR);
        int thisMonth = ArDate.cal(now).get(java.util.Calendar.MONTH);
        int count = thisMonth + 1;
        long[] spent = new long[count];
        long[] income = new long[count];
        String[] names = new String[count];
        String[] labels = new String[count];
        String[] topCat = new String[count];
        long total = 0;
        long best = 0;
        int bestIdx = 0;
        for (int m = 0; m < count; m++) {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.clear();
            c.set(year, m, 1, 0, 0, 0);
            long from = c.getTimeInMillis();
            SummaryText.Stats st = SummaryText.compute(db.list(from, ArDate.endOfMonth(from)), 1);
            spent[m] = st.spent;
            income[m] = st.income;
            names[m] = ArDate.MONTHS[m];
            labels[m] = names[m].length() > 4 ? names[m].substring(0, 4) : names[m];
            topCat[m] = st.byCat.isEmpty() ? null : st.byCat.keySet().iterator().next();
            total += st.spent;
            if (st.spent > best) { best = st.spent; bestIdx = m; }
        }
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "شهور " + year, 15, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.text(this, "إجمالي " + Money.fmtEg(total), 11, Ui.SUB, true));
        card.addView(head);

        Charts.Bars bars = new Charts.Bars(this);
        bars.setData(spent, labels, 6);
        LinearLayout.LayoutParams bp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 120));
        bp.setMargins(0, Ui.dp(this, 12), 0, Ui.dp(this, 6));
        card.addView(bars, bp);
        if (best > 0) {
            card.addView(Ui.text(this, "أعلى شهر: " + names[bestIdx] + " · " + Money.fmtEg(best),
                    11, Ui.SUB, false));
        }
        for (int m = count - 1; m >= 0; m--) {
            final int back = thisMonth - m;
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            LinearLayout mid = Ui.column(this);
            mid.addView(Ui.text(this, names[m], 13, Ui.TEXT, false));
            String sub = topCat[m] == null ? "مفيش مصروف"
                    : "أعلى تصنيف: " + Cat.label(topCat[m]);
            mid.addView(Ui.text(this, sub, 10, Ui.SUB, false));
            row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout right = Ui.column(this);
            TextView amt = Ui.text(this, Money.fmtEg(spent[m]), 12, Ui.EXPENSE, true);
            amt.setGravity(Gravity.END);
            right.addView(amt);
            if (income[m] > 0) {
                TextView in = Ui.text(this, "+" + Money.fmtEg(income[m]), 10, Ui.MINT, false);
                in.setGravity(Gravity.END);
                right.addView(in);
            }
            row.addView(right);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    android.content.Intent i = new android.content.Intent(MainActivity.this,
                            MonthActivity.class);
                    i.putExtra("offset", -back);
                    startActivity(i);
                }
            });
            card.addView(row);
            if (m > 0) card.addView(Ui.divider(this));
        }
        return card;
    }

    /** Income and spending side by side, the net, a progress bar and the trend. */
    private View heroCard(SummaryText.Stats st, SummaryText.Stats pst) {
        LinearLayout card = Ui.card(this);
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, rangeLabel(dashPeriod), 12, Ui.SUB, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(trendChip(st.spent, pst.spent));
        card.addView(head);

        LinearLayout duo = Ui.row(this);
        LinearLayout.LayoutParams half = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (homeMode != 1) {
            duo.addView(moneyBlock("المصروف", st.spent, Ui.EXPENSE, st.expenseCount + " حركة"), half);
        }
        View line = new View(this);
        line.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams llp = Ui.lp(Ui.dp(this, 1), Ui.dp(this, 62));
        llp.setMargins(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), 0);
        duo.addView(line, llp);
        if (homeMode != 2) {
            duo.addView(moneyBlock("الدخل", st.income, Ui.MINT, st.incomeCount + " حركة"),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(duo);

        long net = st.income - st.spent;
        LinearLayout netRow = Ui.row(this);
        netRow.setPadding(0, Ui.dp(this, 12), 0, 0);
        netRow.addView(Ui.text(this, "الفاضل في الفترة", 12, Ui.SUB, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        netRow.addView(Ui.text(this, (net >= 0 ? "+ " : "− ") + Money.fmtEg(Math.abs(net)),
                15, net >= 0 ? Ui.MINT : Ui.EXPENSE, true));
        card.addView(netRow);
        if (st.cashOut > 0) {
            LinearLayout cashRow = Ui.row(this);
            cashRow.setPadding(0, Ui.dp(this, 8), 0, 0);
            cashRow.addView(Ui.text(this, "🏧 سحب كاش (منفصل)", 12, Ui.SUB, false),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            cashRow.addView(Ui.text(this, Money.fmtEg(st.cashOut), 13, Ui.TEXT, true));
            card.addView(cashRow);
        }

        long totalBudget = db.budgets().containsKey("TOTAL") ? db.budgets().get("TOTAL") : 0;
        if (st.income > 0) {
            int pct = (int) Math.min(100, Math.round(st.spent * 100.0 / st.income));
            card.addView(barCaption("صرفت " + pct + "% من الدخل",
                    pct >= 90 ? Ui.EXPENSE : pct >= 70 ? Ui.WARN : Ui.MINT));
            card.addView(bar(pct, pct >= 90 ? Ui.EXPENSE : pct >= 70 ? Ui.WARN : Ui.MINT));
        } else if (totalBudget > 0) {
            long monthSpent = st.spent;
            int pct = (int) Math.min(100, Math.round(monthSpent * 100.0 / totalBudget));
            card.addView(barCaption("من ميزانية الشهر " + pct + "%",
                    pct >= 90 ? Ui.EXPENSE : pct >= 70 ? Ui.WARN : Ui.MINT));
            card.addView(bar(pct, pct >= 90 ? Ui.EXPENSE : pct >= 70 ? Ui.WARN : Ui.MINT));
        }
        return card;
    }

    private View moneyBlock(String label, long value, int color, String foot) {
        LinearLayout b = Ui.column(this);
        b.setPadding(Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2), 0);
        b.addView(Ui.text(this, label, 12, Ui.SUB, false));
        TextView v = Ui.text(this, Money.fmtEg(value), 21, color, true);
        v.setPadding(0, Ui.dp(this, 4), 0, 0);
        v.setMaxLines(1);
        if (Build.VERSION.SDK_INT >= 26) {
            v.setAutoSizeTextTypeUniformWithConfiguration(11, 21, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        b.addView(v);
        b.addView(Ui.text(this, foot, 10, Ui.SUB, false));
        return b;
    }

    private View trendChip(long now, long prev) {
        TextView t;
        if (prev <= 0) {
            t = Ui.text(this, now > 0 ? "أول فترة" : "مفيش حركات", 11, Ui.SUB, true);
        } else {
            double pct = (now - prev) * 100.0 / prev;
            if (pct >= 1) {
                t = Ui.text(this, "▲ " + Math.round(pct) + "% عن " + prevName(), 11, Ui.EXPENSE, true);
            } else if (pct <= -1) {
                t = Ui.text(this, "▼ " + Math.round(-pct) + "% عن " + prevName(), 11, Ui.MINT, true);
            } else {
                t = Ui.text(this, "≈ زي " + prevName(), 11, Ui.SUB, true);
            }
        }
        t.setBackground(Ui.solid(this, 0x1AFFFFFF, 14));
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        return t;
    }

    private View barCaption(String text, int color) {
        TextView t = Ui.text(this, text, 11, color, true);
        t.setPadding(0, Ui.dp(this, 10), 0, 0);
        return t;
    }

    /** A thin progress bar; pct is 0..100. */
    View bar(int pct, int color) {
        int p = Math.max(0, Math.min(100, pct));
        LinearLayout holder = Ui.row(this);
        holder.setBackground(Ui.solid(this, 0x22FFFFFF, 6));
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 10));
        lp.setMargins(0, Ui.dp(this, 7), 0, 0);
        holder.setLayoutParams(lp);
        if (p > 0) {
            View fill = new View(this);
            fill.setBackground(Ui.solid(this, color, 6));
            holder.addView(fill, Ui.lp(0, Ui.dp(this, 10), p));
        }
        if (p < 100) {
            View rest = new View(this);
            holder.addView(rest, Ui.lp(0, Ui.dp(this, 10), 100 - p));
        }
        return holder;
    }

    /** Name + amount + percentage, with a progress bar under it. */
    View shareRow(String name, long amount, long total, int color) {
        LinearLayout box = Ui.column(this);
        box.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 5));
        LinearLayout row = Ui.row(this);
        row.addView(Ui.text(this, name, 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        long pct = total <= 0 ? 0 : Math.round(amount * 100.0 / total);
        row.addView(Ui.text(this, Money.fmtEg(amount) + " · " + pct + "%", 11, Ui.SUB, true));
        box.addView(row);
        box.addView(bar((int) Math.min(100, pct), color));
        return box;
    }

    int countReview() {
        return db.reviewCount();
    }

    View budgetRow(String key, long spent, long budget) {
        LinearLayout col = Ui.column(this);
        col.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, Cat.emoji(key) + " " + Cat.label(key), 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int pct = budget <= 0 ? 0 : (int) Math.round(spent * 100.0 / budget);
        int color = pct >= 100 ? Ui.EXPENSE : pct >= 70 ? Ui.WARN : Ui.MINT;
        head.addView(Ui.text(this, Money.fmt(spent) + " / " + Money.fmt(budget) + " · " + pct + "%",
                11, color, true));
        col.addView(head);
        col.addView(bar(Math.min(100, pct), color));
        return col;
    }

    // ------------------------------------------------------------------ actions

    /**
     * Imports the last 12 months. The scan runs on a worker thread, so every UI update is
     * posted back to the main thread; touching a dialog from the worker thread is what
     * used to kill the app.
     */
    void runImport() {
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setMessage("بقرأ رسائل البنك...");
        pd.setCancelable(false);
        try {
            pd.show();
        } catch (Exception e) {
            // window not ready: carry on without the dialog
        }
        SmsImporter.importInbox(getApplicationContext(), db, new SmsImporter.Cb() {
            @Override public void done(final int added, final int scanned) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            dismissQuietly(pd);
                            toast(added > 0 ? "سجّلت " + added + " حركة من آخر سنة"
                                    : "مفيش حركات جديدة في آخر سنة");
                            showTab(tab);
                            WebLookup.fillUnknown(MainActivity.this, 20);
                        } catch (Exception e) {
                            // never let a UI refresh take the app down
                        }
                    }
                });
            }

            @Override public void fail(final String reason) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            dismissQuietly(pd);
                            toast(reason);
                            showTab(tab);
                        } catch (Exception e) {
                            // ignore
                        }
                    }
                });
            }
        });
    }

    /**
     * One-time pass over the messages already stored: ads are removed, and movements that
     * were waiting for a review but have no real merchant name are filed and left alone.
     * That is what turns a queue of a thousand into a short, honest list.
     */
    void cleanUpOnce() {
        cleanSourcesOnce();
        cleanAdsOnce();
        recategorizeOnce();
        reparseOnce();
    }

    /** Old movements get their shop name read again by the newer reader (the "@" format
     *  and the brand dictionary), so a row that said "مصروف" gets its real name. */
    void reparseOnce() {
        if (db.kvInt("clean_v8", 0) == 1) return;
        int named = 0;
        int cats = 0;
        try {
            java.util.Map<String, String> rules = db.rules();
            for (Txn t : db.all()) {
                if (t.source != 0 || t.raw == null || t.raw.isEmpty()) continue;
                SmsParser.Parsed p = SmsParser.parse(t.sender, t.raw,
                        t.smsTs > 0 ? t.smsTs : t.ts, true);
                if (!p.isTxn) continue;
                if (SmsParser.isGenericMerchant(t.merchant)
                        && !SmsParser.isGenericMerchant(p.merchant)) {
                    db.setMerchant(t.id, p.merchant);
                    t.merchant = p.merchant;
                    named++;
                }
                if (!t.debit) continue;
                if (!(Cat.OTHER.equals(t.category) || Cat.UNCATEGORIZED.equals(t.category))) continue;
                String n = Categorizer.normalize(t.merchant);
                if (!n.isEmpty() && rules.containsKey(n)) continue;
                String c = Categorizer.categorize(t.merchant, rules);
                if (Cat.OTHER.equals(c) || Cat.UNCATEGORIZED.equals(c)) {
                    c = Categorizer.categorize(t.raw, rules);
                }
                if (!Cat.OTHER.equals(c) && !Cat.UNCATEGORIZED.equals(c)) {
                    db.setCategory(t.id, c);
                    cats++;
                }
            }
        } catch (Exception e) {
            // whatever was fixed stays fixed
        }
        db.setKv("clean_v8", "1");
        if (named > 0 || cats > 0) {
            toast("اتقرأ " + named + " اسم محل واتصنّف " + cats + " حركة");
        }
    }

    /** Movements that were filed under "أخرى" because the shop name was never read get
     *  another chance: the dictionary now reads the whole message, not just the name. */
    void recategorizeOnce() {
        if (db.kvInt("clean_v7", 0) == 1) return;
        int fixed = 0;
        try {
            java.util.Map<String, String> rules = db.rules();
            for (Txn t : db.all()) {
                if (t.source != 0 || !t.debit) continue;
                if (!(Cat.OTHER.equals(t.category) || Cat.UNCATEGORIZED.equals(t.category))) continue;
                if (t.raw == null || t.raw.isEmpty()) continue;
                String n = Categorizer.normalize(t.merchant);
                if (!n.isEmpty() && rules.containsKey(n)) continue;   // his own choice stands
                String c = Categorizer.categorize(t.merchant, rules);
                if (Cat.UNCATEGORIZED.equals(c) || Cat.OTHER.equals(c)) {
                    c = Categorizer.categorize(t.raw, rules);
                }
                if (!Cat.UNCATEGORIZED.equals(c) && !Cat.OTHER.equals(c)) {
                    db.setCategory(t.id, c);
                    fixed++;
                }
            }
        } catch (Exception e) {
            // keep going with whatever was fixed
        }
        db.setKv("clean_v7", "1");
        if (fixed > 0) toast("اتصنّف " + fixed + " حركة تلقائي");
    }

    /** Removes the messages that were read as spending but are really promotions, and
     *  takes the ATM label off anything that is not a real withdrawal. */
    void cleanAdsOnce() {
        if (db.kvInt("clean_v6", 0) == 1) return;
        int promos = 0;
        int fixed = 0;
        try {
            for (Txn t : db.all()) {
                if (t.source != 0) continue;
                if (t.raw == null || t.raw.isEmpty()) continue;
                SmsParser.Parsed p = SmsParser.parse(t.sender, t.raw,
                        t.smsTs > 0 ? t.smsTs : t.ts, true);
                if (!p.isTxn) {
                    db.delete(t.id);
                    promos++;
                    continue;
                }
                if (p.cash != t.cash) {
                    db.setCash(t.id, p.cash);
                    if (!p.cash && "سحب ATM".equals(t.merchant)) db.setMerchant(t.id, "مصروف");
                    fixed++;
                }
            }
        } catch (Exception e) {
            // never block the app on a cleanup
        }
        db.setKv("clean_v6", "1");
        if (promos > 0 || fixed > 0) {
            toast("اتشال " + promos + " إعلان واتصلّح " + fixed + " حركة");
        }
    }

    void cleanSourcesOnce() {
        if (db.kvInt("clean_v5", 0) == 1) return;
        int ads = 0;
        int cleared = 0;
        int offSource = 0;
        try {
            java.util.Map<String, Integer> states = db.senderStates();
            java.util.Map<String, Boolean> srcOn = new java.util.HashMap<>();
            for (Sources.Item it : Sources.ALL) srcOn.put(it.id, db.sourceEnabled(it.id));
            for (Txn t : db.all()) {
                if (t.source != 0) continue;
                // a movement from an institution the user does not use
                Sources.Item src = Sources.find(t.sender);
                boolean drop;
                if (src != null) {
                    Boolean on = srcOn.get(src.id);
                    drop = on == null || !on;
                } else {
                    Integer st = states.get(t.sender);
                    drop = st == null || st != 1;
                }
                if (drop) {
                    db.delete(t.id);
                    if (src != null) db.setSenderEnabled(t.sender, false);
                    offSource++;
                    continue;
                }
                if (t.raw == null || t.raw.isEmpty()) continue;
                String text = SmsParser.normalize(t.raw);
                String low = text.toLowerCase(java.util.Locale.US);
                if (SmsParser.isPromo(low, text)) {
                    db.delete(t.id);
                    ads++;
                    continue;
                }
                if (!t.needsReview) continue;
                if (SmsParser.isGenericMerchant(t.merchant)) {
                    db.setCategory(t.id, SmsImporter.looksLikeTransfer(t.raw)
                            ? Cat.TRANSFERS : Cat.OTHER);
                    cleared++;
                }
            }
            db.setKv("clean_v5", "1");
            if (ads > 0 || cleared > 0 || offSource > 0) {
                toast("نضّفت " + (ads + cleared + offSource) + " حركة");
            }
        } catch (Exception e) {
            db.setKv("clean_v5", "1");
        }
    }

    /** Rebuilds the current tab after a dialog closes, never from inside a row click. */
    void refreshTab() {
        if (frame == null) return;
        frame.post(new Runnable() {
            @Override public void run() {
                try {
                    showTab(tab);
                } catch (Exception e) {
                    // keep the screen as it is rather than take the app down
                }
            }
        });
    }

    void dismissQuietly(android.app.Dialog d) {
        try {
            if (d != null && d.isShowing() && !isFinishing() && !isDestroyed()) d.dismiss();
        } catch (Exception e) {
            // already gone
        }
    }

    boolean hasSmsPermission() {
        try {
            return checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) {
            return false;
        }
    }

    void requestPerms() {
        try {
            List<String> need = new ArrayList<>();
            if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.READ_SMS);
            }
            if (checkSelfPermission(Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.RECEIVE_SMS);
            }
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != PackageManager.PERMISSION_GRANTED) {
                need.add("android.permission.POST_NOTIFICATIONS");
            }
            if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), REQ_SMS);
        } catch (Exception e) {
            toast("افتح إعدادات التطبيق واسمح له يقرأ الرسائل");
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == REQ_SMS) {
            if (hasSmsPermission() && db.count() == 0) {
                runImport();
            } else {
                showTab(tab);
            }
        }
    }

    void shareSummary(String text) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        Intent wa = new Intent(send);
        wa.setPackage("com.whatsapp");
        try {
            startActivity(wa);
        } catch (Exception e) {
            startActivity(Intent.createChooser(send, "مشاركة الملخص"));
        }
    }

    void copy(String text) {
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(android.content.ClipData.newPlainText("ملخص", text));
        toast("اتنسخ");
    }

    void exportCsv() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_TITLE, "masareef-" + System.currentTimeMillis() / 1000 + ".csv");
        startActivityForResult(i, REQ_CSV);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_CSV && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            StringBuilder b = new StringBuilder();
            b.append("date,time,amount,type,merchant,category,account,card,note\n");
            for (Txn t : db.all()) {
                b.append(ArDate.dayMonthYear(t.ts)).append(',')
                 .append(ArDate.time(t.ts)).append(',')
                 .append(Money.fmt(t.amount)).append(',')
                 .append(t.debit ? "مصروف" : "دخل").append(',')
                 .append(csv(t.merchant)).append(',')
                 .append(csv(Cat.label(t.category))).append(',')
                 .append(csv(Accounts.label(t))).append(',')
                 .append(t.card).append(',')
                 .append(csv(t.note)).append('\n');
            }
            try {
                java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                os.write(b.toString().getBytes("UTF-8"));
                os.close();
                toast("اتحفظ ملف الحركات");
            } catch (Exception e) {
                toast("مقدرتش أحفظ الملف");
            }
        }
    }

    String csv(String s) {
        if (s == null) return "";
        String t = s.replace("\"", "\"\"");
        return "\"" + t + "\"";
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
