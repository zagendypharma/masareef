package com.abdalrhman.masareef;

import java.util.ArrayList;
import java.util.List;

/** Tiny calculator for the manual entry screen: + - × ÷ with precedence. */
public final class Calc {
    private Calc() {}

    public static double eval(String expr) {
        if (expr == null) return 0;
        String s = expr.replace("×", "*").replace("÷", "/").replace("−", "-")
                .replace(",", ".").trim();
        if (s.isEmpty()) return 0;
        List<Double> nums = new ArrayList<>();
        List<Character> ops = new ArrayList<>();
        int i = 0;
        boolean expectNum = true;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == ' ') {
                i++;
                continue;
            }
            if (c == '+' || c == '-' || c == '*' || c == '/') {
                if (expectNum && c == '-') {
                    int j = i + 1;
                    StringBuilder num = new StringBuilder("-");
                    while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) {
                        num.append(s.charAt(j));
                        j++;
                    }
                    if (num.length() == 1) return 0;
                    nums.add(Double.parseDouble(num.toString()));
                    expectNum = false;
                    i = j;
                    continue;
                }
                if (expectNum) { i++; continue; }
                ops.add(c);
                expectNum = true;
                i++;
                continue;
            }
            if (Character.isDigit(c) || c == '.') {
                int j = i;
                StringBuilder num = new StringBuilder();
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) {
                    num.append(s.charAt(j));
                    j++;
                }
                try {
                    nums.add(Double.parseDouble(num.toString()));
                } catch (NumberFormatException e) {
                    return 0;
                }
                expectNum = false;
                i = j;
                continue;
            }
            i++;
        }
        if (nums.isEmpty()) return 0;
        List<Double> n2 = new ArrayList<>();
        List<Character> o2 = new ArrayList<>();
        n2.add(nums.get(0));
        for (int k = 0; k < ops.size(); k++) {
            char op = ops.get(k);
            double v = k + 1 < nums.size() ? nums.get(k + 1) : 0;
            if (op == '*') {
                n2.set(n2.size() - 1, n2.get(n2.size() - 1) * v);
            } else if (op == '/') {
                n2.set(n2.size() - 1, v == 0 ? 0 : n2.get(n2.size() - 1) / v);
            } else {
                o2.add(op);
                n2.add(v);
            }
        }
        double acc = n2.get(0);
        for (int k = 0; k < o2.size(); k++) {
            double v = k + 1 < n2.size() ? n2.get(k + 1) : 0;
            acc = o2.get(k) == '+' ? acc + v : acc - v;
        }
        return acc;
    }

    /** Result in piasters, or -1 when the expression is empty or not positive. */
    public static long piasters(String expr) {
        double v = eval(expr);
        if (v <= 0) return -1;
        return Math.round(v * 100);
    }

    public static String pretty(String expr) {
        double v = eval(expr);
        if (Math.abs(v - Math.round(v)) < 0.005) return "" + Math.round(v);
        return Money.fmt(Math.round(v * 100));
    }
}
