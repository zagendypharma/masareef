package com.abdalrhman.masareef;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Manual entry: category chips with icons on top, calculator below. */
public class ManualActivity extends Activity {
    Db db;
    String cat = Cat.GROCERIES;
    StringBuilder expr = new StringBuilder();
    TextView exprView, resultView;
    LinearLayout chipRow;
    EditText merchant;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        db.loadCategories();
        Money.setCountry(db.kv("country", "eg"));
        getWindow().setStatusBarColor(Ui.BG_TOP);
        getWindow().setNavigationBarColor(Ui.BG_BOTTOM);
        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 12));

        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "سجّل مصروف", 22, Ui.TEXT, true),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.chip(this, "إغلاق", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        }));
        root.addView(head);
        root.addView(Ui.spacer(this, 10));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chipRow = Ui.row(this);
        hs.addView(chipRow);
        root.addView(hs);
        buildChips();
        root.addView(Ui.spacer(this, 10));

        merchant = new EditText(this);
        merchant.setHint("صرفتها فين؟ (اختياري)");
        merchant.setHintTextColor(Ui.SUB);
        merchant.setTextColor(Ui.TEXT);
        merchant.setTextSize(15);
        merchant.setSingleLine(true);
        merchant.setBackground(Ui.outline(this, 0x55FFFFFF, 16));
        merchant.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        root.addView(merchant);
        root.addView(Ui.spacer(this, 10));

        LinearLayout disp = Ui.card(this);
        exprView = Ui.text(this, " ", 15, Ui.SUB, false);
        exprView.setGravity(Gravity.END);
        resultView = Ui.text(this, "0", 38, Ui.TEXT, true);
        resultView.setGravity(Gravity.END);
        disp.addView(exprView);
        disp.addView(resultView);
        root.addView(disp);
        root.addView(Ui.spacer(this, 10));

        String[][] keys = {
            {"7", "8", "9", "÷"},
            {"4", "5", "6", "×"},
            {"1", "2", "3", "−"},
            {".", "0", "⌫", "+"}};
        for (String[] r : keys) {
            LinearLayout row = Ui.row(this);
            for (final String k : r) {
                boolean op = k.equals("÷") || k.equals("×") || k.equals("−") || k.equals("+");
                TextView t = Ui.text(this, k, 24, op ? Ui.ACCENT : Ui.TEXT, true);
                t.setGravity(Gravity.CENTER);
                t.setBackground(Ui.glass(this, 18));
                t.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { press(k); }
                });
                LinearLayout.LayoutParams lp = Ui.lp(0, Ui.dp(this, 58), 1f);
                lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                row.addView(t, lp);
            }
            root.addView(row);
        }
        LinearLayout last = Ui.row(this);
        TextView clear = Ui.button(this, "مسح", false, new View.OnClickListener() {
            @Override public void onClick(View v) { expr.setLength(0); refresh(); }
        });
        TextView save = Ui.button(this, "احفظ المصروف", true, new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        LinearLayout.LayoutParams l1 = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), 0);
        LinearLayout.LayoutParams l2 = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f);
        l2.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), 0);
        last.addView(clear, l1);
        last.addView(save, l2);
        root.addView(last);
        root.addView(Ui.footer(this));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }

    void buildChips() {
        chipRow.removeAllViews();
        for (final String key : Cat.order()) {
            if (key.equals(Cat.UNCATEGORIZED)) continue;
            boolean on = key.equals(cat);
            LinearLayout c = Ui.row(this);
            c.setBackground(on ? Ui.solid(this, Ui.ACCENT, 22) : Ui.glass(this, 22));
            c.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setImageResource(Icons.res(key));
            iv.setColorFilter(on ? Ui.ACCENT_DARK : Cat.color(key));
            c.addView(iv, Ui.lp(Ui.dp(this, 22), Ui.dp(this, 22)));
            TextView t = Ui.text(this, Cat.label(key), 13, on ? Ui.ACCENT_DARK : Ui.TEXT, on);
            t.setPadding(Ui.dp(this, 8), 0, 0, 0);
            c.addView(t);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { cat = key; buildChips(); }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            chipRow.addView(c, lp);
        }
        LinearLayout add = Ui.row(this);
        add.setBackground(Ui.outline(this, 0x66FFFFFF, 22));
        add.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        add.addView(Ui.text(this, "＋ تصنيف جديد", 13, Ui.TEXT, true));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Dialogs.newCategory(ManualActivity.this, db, new Dialogs.NewCat() {
                    @Override public void done(String id) {
                        cat = id;
                        buildChips();
                    }
                });
            }
        });
        LinearLayout.LayoutParams alp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, 0, Ui.dp(this, 8), 0);
        chipRow.addView(add, alp);
    }

    void press(String k) {
        if (k.equals("⌫")) {
            if (expr.length() > 0) expr.setLength(expr.length() - 1);
        } else {
            boolean op = k.equals("÷") || k.equals("×") || k.equals("−") || k.equals("+");
            if (op) {
                if (expr.length() == 0) return;
                char l = expr.charAt(expr.length() - 1);
                if ("÷×−+".indexOf(l) >= 0) expr.setLength(expr.length() - 1);
            }
            expr.append(k);
        }
        refresh();
    }

    void refresh() {
        exprView.setText(expr.length() == 0 ? " " : expr.toString());
        resultView.setText(expr.length() == 0 ? "0" : Calc.pretty(expr.toString()) + " ج.م");
    }

    void save() {
        long v = Calc.piasters(expr.toString());
        if (v <= 0) {
            Toast.makeText(this, "اكتب المبلغ الأول", Toast.LENGTH_SHORT).show();
            return;
        }
        if (v > SmsParser.MAX_AMOUNT) {
            Toast.makeText(this, "المبلغ كبير أوي — راجع الرقم", Toast.LENGTH_SHORT).show();
            return;
        }
        Txn t = new Txn();
        t.ts = System.currentTimeMillis();
        t.amount = v;
        t.debit = true;
        t.merchant = merchant.getText().toString().trim();
        if (t.merchant.isEmpty()) t.merchant = Cat.label(cat);
        t.category = cat;
        t.source = 1;
        t.cashTagged = true;
        t.hash = "m" + System.currentTimeMillis();
        db.insert(t);
        Toast.makeText(this, "اتسجل " + Money.fmtEg(v), Toast.LENGTH_SHORT).show();
        finish();
    }
}
