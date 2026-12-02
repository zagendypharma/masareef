package com.abdalrhman.masareef;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Dark glassmorphism look: gradient background, frosted cards, big touch targets. */
public final class Ui {
    private Ui() {}

    public static final int BG_TOP = 0xFF08161A;
    public static final int BG_MID = 0xFF0E2C2A;
    public static final int BG_BOTTOM = 0xFF0A2233;

    public static final int ACCENT = 0xFF6EE7B7;
    public static final int ACCENT_DARK = 0xFF052A20;
    public static final int TEXT = 0xFFF6FAFB;
    public static final int SUB = 0xFFA9BCC4;
    public static final int DANGER = 0xFFFCA5A5;
    public static final int MINT = 0xFF6EE7B7;
    /** Money out: warm rose. */
    public static final int EXPENSE = 0xFFFB7185;
    /** Getting close to a limit: amber. */
    public static final int WARN = 0xFFFBBF24;

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable background() {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{BG_TOP, BG_MID, BG_BOTTOM});
        return g;
    }

    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x33FFFFFF, 0x0FFFFFFF});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), 0x38FFFFFF);
        return g;
    }

    public static GradientDrawable solid(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable outline(Context c, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x1AFFFFFF);
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), stroke);
        return g;
    }

    /** The author's line, small and quiet, at the bottom of every screen. */
    public static final String SIGNATURE =
            "تم التصميم بواسطة دكتور عبد الرحمن نبيل الجندي، خالص شكري وتقديري، الرجاء الدعاء الخالص";

    public static TextView footer(Context c) {
        TextView t = new TextView(c);
        t.setText(SIGNATURE);
        t.setTextSize(9);
        t.setTextColor(0x80FFFFFF);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        t.setIncludeFontPadding(false);
        t.setPadding(dp(c, 16), dp(c, 6), dp(c, 16), dp(c, 8));
        return t;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        l.setBackground(glass(c, 22));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static View spacer(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, h)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x22FFFFFF);
        v.setLayoutParams(lp(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        return v;
    }

    /** Big pill button. Primary = mint fill, secondary = frosted glass. */
    public static TextView button(Context c, String label, boolean primary, View.OnClickListener l) {
        TextView t = text(c, label, 16, primary ? ACCENT_DARK : TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(primary ? solid(c, ACCENT, 18) : glass(c, 18));
        t.setPadding(dp(c, 18), dp(c, 15), dp(c, 18), dp(c, 15));
        t.setMinHeight(dp(c, 54));
        t.setOnClickListener(l);
        t.setClickable(true);
        return t;
    }

    public static TextView chip(Context c, String label, boolean on, View.OnClickListener l) {
        TextView t = text(c, label, 13, on ? ACCENT_DARK : TEXT, on);
        t.setGravity(Gravity.CENTER);
        t.setBackground(on ? solid(c, ACCENT, 20) : glass(c, 20));
        t.setPadding(dp(c, 14), dp(c, 9), dp(c, 14), dp(c, 9));
        if (l != null) t.setOnClickListener(l);
        t.setClickable(l != null);
        return t;
    }

    /** Horizontal row of chips with 8dp gaps; wraps by chunking. */
    public static LinearLayout chipRow(Context c, java.util.List<String> labels, int selected,
                                       final java.util.List<String> keys, final Pick pick) {
        LinearLayout wrap = column(c);
        LinearLayout row = row(c);
        wrap.addView(row);
        for (int i = 0; i < labels.size(); i++) {
            final String key = keys == null ? null : keys.get(i);
            final int idx = i;
            TextView chip = chip(c, labels.get(i), i == selected, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (pick != null) pick.onPick(key, idx);
                }
            });
            LinearLayout.LayoutParams p = lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, dp(c, 4), dp(c, 8), dp(c, 4));
            if (i % 3 == 0 && i > 0) {
                row = row(c);
                wrap.addView(row);
            }
            row.addView(chip, p);
        }
        return wrap;
    }

    public interface Pick {
        void onPick(String key, int index);
    }

    public static void setMargins(View v, int l, int t, int r, int b) {
        if (v.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            ((LinearLayout.LayoutParams) v.getLayoutParams()).setMargins(l, t, r, b);
        }
    }
}
