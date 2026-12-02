package com.abdalrhman.masareef;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Finds payments that repeat every month (rent, instalments) or every week. */
public final class Recurring {
    private Recurring() {}

    public static final class Item {
        public String key = "";
        public String merchant = "";
        public String label = "";
        public String category = Cat.UNCATEGORIZED;
        public long amount;
        public int periodDays = 30;
        public int day = 1;
        public long lastTs;
        public boolean confirmed;
        public boolean remind = true;
    }

    public static final class Saved {
        public String label = "";
        public String category = Cat.UNCATEGORIZED;
        public long amount;
        public int periodDays = 30;
        public int day = 1;
        public boolean remind = true;
    }

    public static List<Item> detect(List<Txn> txns, Map<String, Saved> saved) {
        Map<String, List<Txn>> groups = new LinkedHashMap<>();
        for (Txn t : txns) {
            if (!t.debit || Cat.isSeparatedCash(t)) continue;
            String k = Categorizer.normalize(t.merchant);
            if (k.isEmpty()) continue;
            List<Txn> l = groups.get(k);
            if (l == null) {
                l = new ArrayList<>();
                groups.put(k, l);
            }
            l.add(t);
        }
        List<Item> out = new ArrayList<>();
        for (Map.Entry<String, List<Txn>> e : groups.entrySet()) {
            List<Txn> l = e.getValue();
            if (l.size() < 2) continue;
            l.sort((x, y) -> Long.compare(x.ts, y.ts));
            int n = l.size();
            long min = Long.MAX_VALUE, max = 0;
            for (Txn t : l) {
                min = Math.min(min, t.amount);
                max = Math.max(max, t.amount);
            }
            if (min <= 0) continue;
            double spread = max / (double) min;
            // حدود الاكتشاف: نفس المبلغ (فرق حتى 2%) مرتين كفاية،
            // ومبلغ متقارب (فرق حتى 25%) لازم 3 مرات على الأقل.
            // the same amount twice is enough; a loose amount needs three times
            boolean tight = spread <= 1.02;
            if (!(tight ? n >= 2 : (spread <= 1.25 && n >= 3))) continue;
            boolean monthly = true, weekly = true;
            for (int i = 1; i < n; i++) {
                long days = Math.round((l.get(i).ts - l.get(i - 1).ts) / 86400000.0);
                // شهري: الفاصل بين 25 و35 يوم، أسبوعي: بين 6 و8 أيام
                if (days < 25 || days > 35) monthly = false;
                if (days < 6 || days > 8) weekly = false;
            }
            if (!monthly && !weekly) continue;
            Txn last = l.get(n - 1);
            Item it = new Item();
            it.key = e.getKey();
            it.merchant = last.merchant;
            it.amount = last.amount;
            it.periodDays = monthly ? 30 : 7;
            Calendar c = ArDate.cal(last.ts);
            it.day = monthly ? c.get(Calendar.DAY_OF_MONTH) : c.get(Calendar.DAY_OF_WEEK);
            it.lastTs = last.ts;
            it.category = last.category;
            it.label = autoLabel(last);
            Saved s = saved == null ? null : saved.get(it.key);
            if (s != null && !s.remind && s.label.isEmpty()) continue;   // he said it is not recurring
            if (s != null) {
                it.confirmed = true;
                it.label = s.label;
                it.category = s.category;
                it.amount = s.amount > 0 ? s.amount : it.amount;
                it.periodDays = s.periodDays;
                it.day = s.day;
                it.remind = s.remind;
            }
            out.add(it);
        }
        out.sort((x, y) -> Long.compare(y.amount, x.amount));
        return out;
    }

    /** What this repeated payment most likely is, without asking the user. */
    static String autoLabel(Txn t) {
        String m = Categorizer.normalize(t.merchant);
        String raw = Categorizer.normalize(t.raw == null ? "" : t.raw);
        if (Cat.RENT.equals(t.category) || raw.contains("ايجار") || m.contains("ايجار")) {
            return "إيجار";
        }
        String[] inst = {"قسط", "اقساط", "تقسيط", "INSTALLMENT", "INSTALMENT", "تمويل"};
        for (String k : inst) {
            if (m.contains(k) || raw.contains(k)) return "قسط";
        }
        String[] finance = {"VALU", "VALUE", "CONTACT", "AMAN", "SYMPL", "SOUHOOLA", "سهوله"};
        for (String k : finance) {
            if (m.contains(k)) return "قسط";
        }
        if (Cat.SUBSCRIPTIONS.equals(t.category)) return t.merchant;
        if (m.isEmpty()) return "دفعة متكررة";
        return t.merchant;
    }

    /** True when the item is due today or tomorrow (monthly: day of month). */
    public static int dueInDays(Item it, long now) {
        if (it.periodDays < 25) {
            Calendar c = ArDate.cal(now);
            int today = c.get(Calendar.DAY_OF_WEEK);
            int diff = it.day - today;
            if (diff < 0) diff += 7;
            return diff;
        }
        Calendar c = ArDate.cal(now);
        int today = c.get(Calendar.DAY_OF_MONTH);
        int len = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        int target = Math.min(it.day, len);
        int diff = target - today;
        if (diff < 0) diff += len;
        return diff;
    }

    public static String periodLabel(int days) {
        return days < 25 ? "كل أسبوع" : "كل شهر";
    }
}
