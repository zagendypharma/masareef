package com.abdalrhman.masareef;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Small hand-drawn charts, no chart library. */
public final class Charts {
    private Charts() {}

    public static final class Donut extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<Long> values = new ArrayList<>();
        private final List<Integer> colors = new ArrayList<>();
        private long total;
        private String center = "";

        public Donut(Context c) {
            super(c);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setColor(0xFFF6FAFB);
            textPaint.setTextSize(Ui.dp(c, 15));
        }

        public void setData(List<Long> vals, List<Integer> cols, String centerText) {
            values.clear();
            colors.clear();
            total = 0;
            for (Long v : vals) {
                values.add(v);
                total += v;
            }
            colors.addAll(cols);
            center = centerText;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            int size = Math.min(w, h);
            float stroke = Ui.dp(getContext(), 20);
            float pad = stroke / 2f + Ui.dp(getContext(), 4);
            RectF box = new RectF(pad, pad, size - pad, size - pad);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setColor(0x22FFFFFF);
            canvas.drawArc(box, 0, 360, false, paint);
            if (total > 0) {
                float start = -90;
                for (int i = 0; i < values.size(); i++) {
                    float sweep = values.get(i) * 360f / total;
                    paint.setColor(colors.size() > i ? colors.get(i) : 0xFF8892A0);
                    canvas.drawArc(box, start + 1f, Math.max(0.5f, sweep - 2f), false, paint);
                    start += sweep;
                }
            }
            if (!center.isEmpty()) {
                float cy = size / 2f + textPaint.getTextSize() / 3f;
                canvas.drawText(center, size / 2f, cy, textPaint);
            }
        }
    }

    public static final class Bars extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long[] vals = new long[0];
        private String[] labels = new String[0];
        private int highlight = -1;

        public Bars(Context c) {
            super(c);
            labelPaint.setColor(0xFFA9BCC4);
            labelPaint.setTextSize(Ui.dp(c, 10));
            labelPaint.setTextAlign(Paint.Align.CENTER);
            valuePaint.setColor(0xFFF6FAFB);
            valuePaint.setTextSize(Ui.dp(c, 9));
            valuePaint.setTextAlign(Paint.Align.CENTER);
        }

        public void setData(long[] v, String[] l, int hi) {
            vals = v;
            labels = l;
            highlight = hi;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (vals.length == 0) return;
            int w = getWidth();
            int h = getHeight();
            long max = 1;
            for (long v : vals) max = Math.max(max, v);
            float gap = Ui.dp(getContext(), 6);
            float bw = (w - gap * (vals.length - 1)) / vals.length;
            float top = Ui.dp(getContext(), 12);
            float bottom = h - Ui.dp(getContext(), 18);
            for (int i = 0; i < vals.length; i++) {
                float x = i * (bw + gap);
                float bh = (bottom - top) * (vals[i] / (float) max);
                if (vals[i] > 0) bh = Math.max(bh, Ui.dp(getContext(), 3));
                RectF r = new RectF(x, bottom - bh, x + bw, bottom);
                paint.setColor(i == highlight ? Ui.ACCENT : 0x55FFFFFF);
                canvas.drawRoundRect(r, Ui.dp(getContext(), 6), Ui.dp(getContext(), 6), paint);
                if (i < labels.length) {
                    canvas.drawText(labels[i], x + bw / 2f, h - Ui.dp(getContext(), 4), labelPaint);
                }
            }
        }
    }
}
