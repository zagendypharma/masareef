package com.abdalrhman.masareef;

import java.util.Calendar;

/** Arabic date and period helpers (Cairo weeks start on Saturday). */
public final class ArDate {
    private ArDate() {}

    public static final String[] MONTHS = {
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };
    public static final String[] DAYS = {
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };

    public static Calendar cal(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c;
    }

    public static String dayMonth(long ts) {
        Calendar c = cal(ts);
        return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)];
    }

    public static String dayMonthYear(long ts) {
        Calendar c = cal(ts);
        return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)] + " "
                + c.get(Calendar.YEAR);
    }

    public static String dayName(long ts) {
        return DAYS[cal(ts).get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String time(long ts) {
        Calendar c = cal(ts);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        return two(h) + ":" + two(m);
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : "" + v;
    }

    public static long startOfDay(long ts) {
        Calendar c = cal(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfDay(long ts) {
        return startOfDay(ts) + 86400000L - 1;
    }

    public static long startOfWeek(long ts) {
        Calendar c = cal(startOfDay(ts));
        while (c.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY) {
            c.add(Calendar.DAY_OF_MONTH, -1);
        }
        return c.getTimeInMillis();
    }

    public static long startOfMonth(long ts) {
        Calendar c = cal(ts);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return startOfDay(c.getTimeInMillis());
    }

    public static long endOfMonth(long ts) {
        Calendar c = cal(startOfMonth(ts));
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis() - 1;
    }

    public static long addMonths(long ts, int n) {
        Calendar c = cal(ts);
        c.add(Calendar.MONTH, n);
        return c.getTimeInMillis();
    }

    public static long addDays(long ts, int n) {
        return ts + n * 86400000L;
    }

    public static String range(long from, long to) {
        Calendar a = cal(from);
        Calendar b = cal(to);
        if (a.get(Calendar.MONTH) == b.get(Calendar.MONTH)) {
            return a.get(Calendar.DAY_OF_MONTH) + " - " + b.get(Calendar.DAY_OF_MONTH) + " "
                    + MONTHS[b.get(Calendar.MONTH)];
        }
        return dayMonth(from) + " - " + dayMonth(to);
    }
}
