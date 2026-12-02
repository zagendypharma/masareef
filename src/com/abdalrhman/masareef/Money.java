package com.abdalrhman.masareef;

/** Money helpers. All amounts are stored as long piasters (1 EGP = 100). */
public final class Money {
    private Money() {}

    public static String fmt(long piasters) {
        boolean neg = piasters < 0;
        long p = Math.abs(piasters);
        long whole = p / 100;
        long cents = p % 100;
        StringBuilder b = new StringBuilder(group(whole));
        if (cents != 0) {
            b.append('.');
            if (cents < 10) b.append('0');
            b.append(cents);
        }
        return neg ? "-" + b.toString() : b.toString();
    }

    /** The symbol shown after every amount: Egypt by default, Saudi Arabia when chosen. */
    private static String symbol = "ج.م";

    public static void setCountry(String code) {
        symbol = "sa".equals(code) ? "ر.س" : "ج.م";
    }

    public static String symbol() {
        return symbol;
    }

    public static String fmtEg(long piasters) {
        return fmt(piasters) + " " + symbol;
    }

    public static String group(long v) {
        String s = Long.toString(Math.abs(v));
        StringBuilder b = new StringBuilder();
        int n = s.length();
        for (int i = 0; i < n; i++) {
            b.append(s.charAt(i));
            int left = n - i - 1;
            if (left > 0 && left % 3 == 0) b.append(',');
        }
        return (v < 0 ? "-" : "") + b.toString();
    }

    /** Parses "1,234.56" / "1234" / "12.5" into piasters. Returns -1 when it cannot. */
    public static long parse(String s) {
        if (s == null) return -1;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') b.append(c);
            else if (c == '.' || c == ',') b.append(c);
        }
        String t = b.toString();
        if (t.isEmpty()) return -1;
        int dot = t.lastIndexOf('.');
        String whole, frac = "";
        if (dot >= 0) {
            whole = t.substring(0, dot).replace(",", "");
            frac = t.substring(dot + 1);
            if (frac.length() > 2) frac = frac.substring(0, 2);
        } else {
            whole = t.replace(",", "");
        }
        if (whole.isEmpty()) whole = "0";
        try {
            long w = Long.parseLong(whole);
            long f = 0;
            if (!frac.isEmpty()) f = Long.parseLong(frac);
            if (frac.length() == 1) f *= 10;
            return w * 100 + f;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
