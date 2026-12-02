package com.abdalrhman.masareef;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** The questions the app asks: what was this spend, what is this recurring payment, budgets. */
public final class Dialogs {
    private Dialogs() {}

    static TextView field(android.app.Activity a, String hint, String value, boolean number) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.SUB);
        e.setTextSize(15);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setBackground(Ui.outline(a, 0x55FFFFFF, 14));
        int p = Ui.dp(a, 14);
        e.setPadding(p, p, p, p);
        return e;
    }

    static void style(AlertDialog d) {
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.solid(d.getContext(), 0xFF0F2521, 24));
        }
    }

    static ScrollView scrollWrap(android.app.Activity a, View content) {
        ScrollView sv = new ScrollView(a);
        sv.addView(content);
        return sv;
    }

    static void categories(final MainActivity a, final LinearLayout box, final String[] selected,
                           final Runnable onChange) {
        categories((android.app.Activity) a, a.db, box, selected, onChange);
    }

    static void categories(final android.app.Activity a, final Db db, final LinearLayout box,
                           final String[] selected, final Runnable onChange) {
        box.removeAllViews();
        LinearLayout row = Ui.row(a);
        box.addView(row);
        int i = 0;
        for (final String key : Cat.order()) {
            if (i > 0 && i % 3 == 0) {
                row = Ui.row(a);
                box.addView(row);
            }
            TextView chip = Ui.chip(a, Cat.emoji(key) + " " + Cat.label(key),
                    key.equals(selected[0]), new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            selected[0] = key;
                            categories(a, db, box, selected, onChange);
                            if (onChange != null) onChange.run();
                        }
                    });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
            row.addView(chip, lp);
            i++;
        }
        if (i % 3 == 0) {
            row = Ui.row(a);
            box.addView(row);
        }
        TextView add = Ui.chip(a, "＋ تصنيف جديد", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                newCategory(a, db, new NewCat() {
                    @Override public void done(String id) {
                        selected[0] = id;
                        categories(a, db, box, selected, onChange);
                        if (onChange != null) onChange.run();
                    }
                });
            }
        });
        LinearLayout.LayoutParams alp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
        row.addView(add, alp);
    }

    // ------------------------------------------------------- new category

    public interface NewCat {
        void done(String id);
    }

    /** Creates a category: a name and one icon from the app's icon set. */
    static void newCategory(final android.app.Activity a, final Db db, final NewCat cb) {
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, "تصنيف جديد", 17, Ui.TEXT, true));
        TextView hint = Ui.text(a, "اكتب اسم التصنيف واختار أيقونته.", 11, Ui.SUB, false);
        hint.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 10));
        box.addView(hint);

        final EditText name = new EditText(a);
        name.setHint("اسم التصنيف (مثال: مصاريف العربية)");
        name.setHintTextColor(Ui.SUB);
        name.setTextColor(Ui.TEXT);
        name.setTextSize(15);
        name.setBackground(Ui.outline(a, 0x55FFFFFF, 14));
        int p = Ui.dp(a, 14);
        name.setPadding(p, p, p, p);
        box.addView(name);

        final String[] icon = {Cat.GROCERIES};
        box.addView(Ui.spacer(a, 12));
        box.addView(Ui.text(a, "الأيقونة", 12, Ui.SUB, true));
        LinearLayout grid = Ui.column(a);
        box.addView(grid);
        final String[] icons = {Cat.GROCERIES, Cat.PHARMACY, Cat.RESTAURANTS, Cat.CAFES,
            Cat.FUEL, Cat.TRANSPORT, Cat.TELECOM, Cat.UTILITIES, Cat.RENT, Cat.HEALTH,
            Cat.EDUCATION, Cat.CLOTHING, Cat.ENTERTAINMENT, Cat.HOME, Cat.SUBSCRIPTIONS,
            Cat.CASH, Cat.TRANSFERS, Cat.CHARITY, Cat.OTHER,
            "car", "gift", "pet", "baby", "travel", "fitness", "tools"};
        final java.util.List<ImageView> views = new java.util.ArrayList<>();
        LinearLayout row = Ui.row(a);
        grid.addView(row);
        for (int i = 0; i < icons.length; i++) {
            if (i > 0 && i % 5 == 0) {
                row = Ui.row(a);
                grid.addView(row);
            }
            final String key = icons[i];
            final ImageView iv = new ImageView(a);
            iv.setImageResource(Icons.res(key));
            iv.setColorFilter(key.equals(icon[0]) ? Ui.ACCENT : Cat.color(key));
            iv.setBackground(key.equals(icon[0]) ? Ui.solid(a, 0x33FFFFFF, 14)
                    : Ui.outline(a, 0x33FFFFFF, 14));
            int pad = Ui.dp(a, 8);
            iv.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(a, 44), Ui.dp(a, 44));
            lp.setMargins(0, Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    icon[0] = key;
                    for (int k = 0; k < views.size(); k++) {
                        ImageView view = views.get(k);
                        String ik = icons[k];
                        view.setColorFilter(ik.equals(key) ? Ui.ACCENT : Cat.color(ik));
                        view.setBackground(ik.equals(key) ? Ui.solid(a, 0x33FFFFFF, 14)
                                : Ui.outline(a, 0x33FFFFFF, 14));
                    }
                }
            });
            views.add(iv);
            row.addView(iv, lp);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        b.setView(sv);
        b.setPositiveButton("أضف", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String label = name.getText().toString().trim();
                if (label.isEmpty()) {
                    Toast.makeText(a, "اكتب اسم التصنيف", Toast.LENGTH_SHORT).show();
                    return;
                }
                String id = "c" + System.currentTimeMillis();
                int color = Cat.PALETTE[Cat.customs().size() % Cat.PALETTE.length];
                db.addCategory(id, label, icon[0], color);
                if (cb != null) cb.done(id);
            }
        });
        b.setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    // ------------------------------------------------------------------ review

    static void review(MainActivity a) {
        List<Txn> queue = new ArrayList<>();
        queue.addAll(a.db.pendingCash());
        for (Txn t : a.db.all()) {
            if (t.needsReview && t.debit && !t.cash) queue.add(t);
        }
        if (queue.isEmpty()) {
            a.toast("مفيش حركات محتاجة مراجعة");
            return;
        }
        askQueue(a, queue, 0);
    }

    static void askQueue(final MainActivity a, final List<Txn> q, final int i) {
        if (i >= q.size()) {
            a.toast("خلصنا المراجعة");
            a.showTab(a.tab);
            return;
        }
        ask(a, q.get(i), new Runnable() {
            @Override public void run() { askQueue(a, q, i + 1); }
        });
    }

    static void ask(final MainActivity a, final Txn t, final Runnable next) {
        final String[] cat = {t.cash ? Cat.CASH : t.category};
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, t.cash ? "السحب ده صرفته في إيه؟" : "الحركة دي تتحسب إيه؟",
                18, Ui.TEXT, true));
        TextView amt = Ui.text(a, Money.fmtEg(t.amount), 30, Ui.MINT, true);
        amt.setPadding(0, Ui.dp(a, 8), 0, 0);
        box.addView(amt);
        box.addView(Ui.text(a, t.merchant + " · " + ArDate.dayMonth(t.ts) + " " + ArDate.time(t.ts),
                12, Ui.SUB, false));
        box.addView(Ui.spacer(a, 10));
        final LinearLayout grid = Ui.column(a);
        box.addView(grid);
        final TextView[] note = new TextView[1];
        categories((android.app.Activity) a, a.db, grid, cat, null);
        if (t.cash) {
            box.addView(Ui.spacer(a, 10));
            note[0] = field(a, "صرفتها في إيه؟ (اختياري)", "", false);
            box.addView(note[0]);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(scrollWrap(a, box));
        b.setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String n = note[0] == null ? t.note : ((EditText) note[0]).getText().toString().trim();
                if (t.cash) {
                    a.db.tagCash(t.id, cat[0], n);
                } else {
                    a.db.setCategory(t.id, cat[0]);
                    if (!n.isEmpty()) a.db.setNote(t.id, n);
                    if (!t.merchant.isEmpty()) a.db.setRule(t.merchant, cat[0]);
                }
                if (next != null) next.run();
            }
        });
        if (t.cash) {
            b.setNeutralButton("لسه معايا كاش", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    a.db.tagCash(t.id, Cat.CASH, "كاش معايا");
                    if (next != null) next.run();
                }
            });
        }
        b.setNegativeButton("تخطي", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (next != null) next.run();
            }
        });
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    // --------------------------------------------------------------- one txn

    static void txn(final MainActivity a, final Txn t) {
        txn(a, a.db, t, new Runnable() {
            @Override public void run() { a.showTab(a.tab); }
        });
    }

    /** One movement: its category, its note, its amount, and the way out of it. */
    static void txn(final android.app.Activity a, final Db db, final Txn t, final Runnable after) {
        final String[] cat = {t.category};
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, t.merchant, 18, Ui.TEXT, true));
        TextView amt = Ui.text(a, (t.debit ? "- " : "+ ") + Money.fmtEg(t.amount), 28,
                t.debit ? Ui.TEXT : Ui.MINT, true);
        amt.setPadding(0, Ui.dp(a, 6), 0, 0);
        box.addView(amt);
        box.addView(Ui.text(a, Accounts.label(t) + " · " + ArDate.dayName(t.ts) + " "
                + ArDate.dayMonth(t.ts) + " " + ArDate.time(t.ts), 12, Ui.SUB, false));
        if (t.smsTs > 0 && Math.abs(t.smsTs - t.ts) > 60000L) {
            box.addView(Ui.text(a, "الرسالة وصلت: " + ArDate.dayMonthYear(t.smsTs) + " · "
                    + ArDate.time(t.smsTs), 11, Ui.SUB, false));
        }
        if (t.balance > 0) {
            box.addView(Ui.text(a, "الرصيد بعدها: " + Money.fmtEg(t.balance), 12, Ui.SUB, false));
        }
        box.addView(Ui.spacer(a, 10));
        final LinearLayout grid = Ui.column(a);
        box.addView(grid);
        categories(a, db, grid, cat, null);
        box.addView(Ui.spacer(a, 10));
        final TextView amount = field(a, "المبلغ", Money.fmt(t.amount), true);
        box.addView(amount);
        box.addView(Ui.spacer(a, 8));
        final TextView note = field(a, "ملاحظة", t.note, false);
        box.addView(note);
        if (!t.raw.isEmpty()) {
            TextView raw = Ui.text(a, t.raw, 10, Ui.SUB, false);
            raw.setPadding(0, Ui.dp(a, 10), 0, 0);
            box.addView(raw);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(scrollWrap(a, box));
        b.setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                db.setCategory(t.id, cat[0]);
                db.setNote(t.id, ((EditText) note).getText().toString().trim());
                long v = Money.parse(((EditText) amount).getText().toString());
                if (v > 0 && v != t.amount) db.setAmount(t.id, v);
                if (!t.merchant.isEmpty()) db.setRule(t.merchant, cat[0]);
                if (after != null) after.run();
            }
        });
        b.setNeutralButton("استبعاد الحركة", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                db.delete(t.id);
                if (after != null) after.run();
            }
        });
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    /**
     * Full edit of one movement from any drill-down: category, merchant name, amount, date,
     * note, or an exclude that also keeps it out of future imports.
     */
    static void editTxn(final android.app.Activity a, final Db db, final Txn t,
                        final Runnable after) {
        final String[] cat = {t.category};
        final long[] ts = {t.ts};
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, "تعديل الحركة", 18, Ui.TEXT, true));
        box.addView(Ui.text(a, Accounts.label(t), 12, Ui.SUB, false));

        box.addView(Ui.spacer(a, 10));
        final TextView merchant = field(a, "اسم المحل أو البنك", t.merchant, false);
        box.addView(merchant);
        box.addView(Ui.spacer(a, 8));
        final TextView amount = field(a, "المبلغ", Money.fmt(t.amount), true);
        box.addView(amount);
        box.addView(Ui.spacer(a, 8));

        final TextView dateBtn = Ui.chip(a, "📅 " + ArDate.dayMonthYear(t.ts) + " · "
                + ArDate.time(t.ts), false, null);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                java.util.Calendar c = ArDate.cal(ts[0]);
                new android.app.DatePickerDialog(a, new android.app.DatePickerDialog.OnDateSetListener() {
                    @Override public void onDateSet(android.widget.DatePicker picker, int y, int m, int d) {
                        java.util.Calendar c2 = ArDate.cal(ts[0]);
                        c2.set(java.util.Calendar.YEAR, y);
                        c2.set(java.util.Calendar.MONTH, m);
                        c2.set(java.util.Calendar.DAY_OF_MONTH, d);
                        ts[0] = c2.getTimeInMillis();
                        dateBtn.setText("📅 " + ArDate.dayMonthYear(ts[0]) + " · " + ArDate.time(ts[0]));
                    }
                }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH),
                        c.get(java.util.Calendar.DAY_OF_MONTH)).show();
            }
        });
        box.addView(dateBtn);
        box.addView(Ui.spacer(a, 10));

        box.addView(Ui.text(a, "التصنيف", 13, Ui.SUB, true));
        final LinearLayout grid = Ui.column(a);
        box.addView(grid);
        categories(a, db, grid, cat, null);

        box.addView(Ui.spacer(a, 10));
        final TextView note = field(a, "ملاحظة", t.note, false);
        box.addView(note);
        if (!t.raw.isEmpty()) {
            TextView raw = Ui.text(a, t.raw, 10, Ui.SUB, false);
            raw.setPadding(0, Ui.dp(a, 10), 0, 0);
            box.addView(raw);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(scrollWrap(a, box));
        b.setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String m = ((EditText) merchant).getText().toString().trim();
                if (!m.isEmpty() && !m.equals(t.merchant)) {
                    db.setMerchant(t.id, m);
                    db.setRule(m, cat[0]);
                }
                long v = Money.parse(((EditText) amount).getText().toString());
                if (v > 0 && v != t.amount) db.setAmount(t.id, v);
                if (ts[0] != t.ts) db.setTs(t.id, ts[0]);
                db.setCategory(t.id, cat[0]);
                db.setNote(t.id, ((EditText) note).getText().toString().trim());
                if (!t.merchant.isEmpty()) db.setRule(t.merchant, cat[0]);
                if (after != null) after.run();
            }
        });
        b.setNeutralButton("استبعاد الحركة", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (!t.hash.isEmpty()) db.exclude(t.hash, t.ts, t.sender, t.raw);
                db.delete(t.id);
                if (after != null) after.run();
            }
        });
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    // ------------------------------------------------------------- add manual

    static void addTxn(final MainActivity a) {
        a.startActivity(new android.content.Intent(a, ManualActivity.class));
    }

    // ----------------------------------------------------------------- budget

    static void budget(final MainActivity a, final String key, long current) {
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, "ميزانية " + Cat.label(key), 17, Ui.TEXT, true));
        box.addView(Ui.spacer(a, 10));
        final TextView amount = field(a, "المبلغ الشهري (0 يلغيها)",
                current > 0 ? Money.fmt(current) : "", true);
        box.addView(amount);
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(box);
        b.setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                long v = Money.parse(((EditText) amount).getText().toString());
                a.db.setBudget(key, v < 0 ? 0 : v);
                a.showTab(3);
            }
        });
        b.setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    // ----------------------------------------------------------- add sender

    static void addSender(final MainActivity a) {
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, "أضف مرسل", 17, Ui.TEXT, true));
        TextView hint = Ui.text(a, "اكتب اسم أو رقم المرسل زي ما هو في الرسائل "
                + "(مثال: CIB أو 123456). من دلوقتي رسايله هتتحسب.", 11, Ui.SUB, false);
        hint.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        box.addView(hint);
        final TextView name = field(a, "اسم أو رقم المرسل", "", false);
        box.addView(name);
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(box);
        b.setPositiveButton("أضف", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String s = ((EditText) name).getText().toString().trim();
                if (s.isEmpty()) return;
                a.db.addSender(s);
                a.toast("اتضاف — اضغط اقرأ آخر 12 شهر");
                a.showTab(3);
            }
        });
        b.setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }

    // -------------------------------------------------------------- recurring

    static void recurring(final MainActivity a, final Recurring.Item it) {
        final String[] cat = {it.category};
        final boolean[] remind = {it.remind};
        LinearLayout box = Ui.column(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 8));
        box.addView(Ui.text(a, "الدفعة المتكررة دي إيه؟", 18, Ui.TEXT, true));
        TextView amt = Ui.text(a, Money.fmtEg(it.amount) + " · " + Recurring.periodLabel(it.periodDays),
                22, Ui.MINT, true);
        amt.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 4));
        box.addView(amt);
        box.addView(Ui.text(a, "آخر مرة: " + ArDate.dayMonth(it.lastTs), 12, Ui.SUB, false));
        box.addView(Ui.spacer(a, 10));
        final TextView label = field(a, "اسمها إيه؟ (إيجار، قسط، اشتراك)", it.label, false);
        box.addView(label);
        box.addView(Ui.spacer(a, 10));
        final LinearLayout grid = Ui.column(a);
        box.addView(grid);
        categories((android.app.Activity) a, a.db, grid, cat, null);
        box.addView(Ui.spacer(a, 10));
        final TextView remindChip = Ui.chip(a, "🔔 فكّرني قبل ميعادها", remind[0],
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        remind[0] = !remind[0];
                        TextView tv = (TextView) v;
                        tv.setText(remind[0] ? "🔔 فكّرني قبل ميعادها" : "🔕 من غير تذكير");
                        tv.setBackground(remind[0] ? Ui.solid(a, Ui.ACCENT, 20) : Ui.glass(a, 20));
                        tv.setTextColor(remind[0] ? Ui.ACCENT_DARK : Ui.TEXT);
                    }
                });
        box.addView(remindChip);
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setView(scrollWrap(a, box));
        b.setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String name = ((EditText) label).getText().toString().trim();
                if (name.isEmpty()) name = it.label;
                a.db.saveRecurring(it.key, name, cat[0], it.amount, it.periodDays, it.day,
                        remind[0]);
                a.showTab(a.tab);
            }
        });
        b.setNeutralButton("مش متكررة", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                a.db.muteRecurring(it.key, it.periodDays, it.day);
                a.showTab(a.tab);
            }
        });
        b.setNegativeButton("إغلاق", null);
        AlertDialog d = b.create();
        d.show();
        style(d);
    }
}
