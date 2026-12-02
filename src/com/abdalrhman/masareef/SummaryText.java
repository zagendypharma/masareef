package com.abdalrhman.masareef;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the period summary: numbers first, then the Arabic text the user shares. */
public final class SummaryText {
    private SummaryText() {}

    public static final class Stats {
        public long spent;
        public long income;
        public long biggest;
        public long untaggedCash;
        public long cashSpent;
        public long cashOut;
        public int cashOutCount;
        public String biggestMerchant = "";
        public int count;
        public int expenseCount;
        public int incomeCount;
        public int days = 1;
        public LinkedHashMap<String, Long> byCat = new LinkedHashMap<>();
        public LinkedHashMap<String, Long> byMerchant = new LinkedHashMap<>();
    }

    public static Stats compute(List<Txn> list, int days) {
        Stats s = new Stats();
        s.days = Math.max(1, days);
        Map<String, Long> cats = new LinkedHashMap<>();
        Map<String, Long> mers = new LinkedHashMap<>();
        for (Txn t : list) {
            if (Cat.isSeparatedCash(t)) {
                s.cashOut += t.amount;
                s.cashOutCount++;
                if (t.cash && !t.cashTagged) s.untaggedCash += t.amount;
                continue;
            }
            s.count++;
            if (t.debit) {
                s.spent += t.amount;
                s.expenseCount++;
                String cat = t.category == null || t.category.isEmpty() ? Cat.UNCATEGORIZED : t.category;
                Long c = cats.get(cat);
                cats.put(cat, c == null ? t.amount : c + t.amount);
                if (t.cash && !t.cashTagged) s.untaggedCash += t.amount;
                if (t.cash) s.cashSpent += t.amount;
                if (!t.merchant.isEmpty()) {
                    Long m = mers.get(t.merchant);
                    mers.put(t.merchant, m == null ? t.amount : m + t.amount);
                }
                if (t.amount > s.biggest) {
                    s.biggest = t.amount;
                    s.biggestMerchant = t.merchant;
                }
            } else {
                s.income += t.amount;
                s.incomeCount++;
            }
        }
        s.byCat = sortDesc(cats);
        s.byMerchant = sortDesc(mers);
        return s;
    }

    private static LinkedHashMap<String, Long> sortDesc(Map<String, Long> in) {
        List<Map.Entry<String, Long>> es = new ArrayList<>(in.entrySet());
        es.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        LinkedHashMap<String, Long> out = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : es) out.put(e.getKey(), e.getValue());
        return out;
    }

    public static String build(String title, String range, Stats s, int topCats, int topMers) {
        StringBuilder b = new StringBuilder();
        b.append("📊 ملخص مصاريفي\n");
        b.append(title);
        if (range != null && !range.isEmpty()) b.append(" · ").append(range);
        b.append("\n\n");
        b.append("إجمالي المصروف: ").append(Money.fmtEg(s.spent)).append("\n");
        if (s.income > 0) {
            b.append("الدخل: ").append(Money.fmtEg(s.income)).append("\n");
            long net = s.income - s.spent;
            b.append(net >= 0 ? "الفاضل: " : "الزيادة في المصروف: ")
             .append(Money.fmtEg(Math.abs(net))).append("\n");
        }
        b.append("عدد الحركات: ").append(s.count).append("\n");
        if (s.days > 1 && s.expenseCount > 0) {
            b.append("متوسط اليوم: ").append(Money.fmtEg(s.spent / s.days)).append("\n");
        }
        if (s.biggest > 0) {
            b.append("أكبر مصروف: ").append(s.biggestMerchant).append(" ")
             .append(Money.fmtEg(s.biggest)).append("\n");
        }
        if (!s.byCat.isEmpty()) {
            b.append("\nالتفاصيل:\n");
            int i = 0;
            long rest = 0;
            int restCount = 0;
            for (Map.Entry<String, Long> e : s.byCat.entrySet()) {
                if (i < topCats) {
                    long pct = s.spent == 0 ? 0 : Math.round(e.getValue() * 100.0 / s.spent);
                    b.append(Cat.emoji(e.getKey())).append(" ").append(Cat.label(e.getKey()))
                     .append(" — ").append(Money.fmtEg(e.getValue()))
                     .append(" (").append(pct).append("%)\n");
                    i++;
                } else {
                    rest += e.getValue();
                    restCount++;
                }
            }
            if (restCount > 0) {
                b.append("📦 باقي التصنيفات — ").append(Money.fmtEg(rest)).append("\n");
            }
        }
        if (!s.byMerchant.isEmpty()) {
            b.append("\nأعلى التجار: ");
            int i = 0;
            for (Map.Entry<String, Long> e : s.byMerchant.entrySet()) {
                if (i >= topMers) break;
                if (i > 0) b.append("، ");
                b.append(e.getKey());
                i++;
            }
            b.append("\n");
        }
        if (s.cashOut > 0) {
            b.append("🏧 سحب كاش (مش محسوب في المصروف): ").append(Money.fmtEg(s.cashOut))
             .append(" — ").append(s.cashOutCount).append(" مرة\n");
        }
        if (s.untaggedCash > 0) {
            b.append("💵 كاش لسه مش مصنّف: ").append(Money.fmtEg(s.untaggedCash)).append("\n");
        }
        b.append("\n— من تطبيق مصاريفي");
        b.append("\nخالص شكري وتقديري الدكتور عبد الرحمن نبيل الجندي");
        return b.toString();
    }
}
