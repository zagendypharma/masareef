package com.abdalrhman.masareef;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The three remaining tabs. */
public final class Screens {
    private Screens() {}

    static final String[] SUM_PERIODS = {"اليوم", "الأسبوع", "الشهر", "الشهر اللي فات"};

    // ------------------------------------------------------------------ txns

    static View txns(final MainActivity a) {
        LinearLayout col = a.column();
        col.addView(Ui.text(a, "الحركات", 24, Ui.TEXT, true));
        TextView sub = Ui.text(a, "كل حركة اتسجلت من رسائل البنك والمحافظ", 12, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 12));
        col.addView(sub);

        String[] labels = {"الكل", "مصروف", "دخل", "كاش لسه", "محتاجة مراجعة"};
        LinearLayout chips = Ui.row(a);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(a, 8), 0);
            chips.addView(Ui.chip(a, labels[i], a.txnFilter == i, new View.OnClickListener() {
                @Override public void onClick(View v) { a.txnFilter = idx; a.showTab(1); }
            }), lp);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        col.addView(hs);
        col.addView(Ui.spacer(a, 10));

        List<Txn> all = a.db.all();
        List<Txn> list = new ArrayList<>();
        for (Txn t : all) {
            if (a.txnFilter == 1 && !t.debit) continue;
            if (a.txnFilter == 2 && t.debit) continue;
            if (a.txnFilter == 3 && !(t.cash && !t.cashTagged)) continue;
            if (a.txnFilter == 4 && !t.needsReview) continue;
            list.add(t);
        }
        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(a);
            empty.addView(Ui.text(a, "مفيش حركات هنا لسه", 14, Ui.SUB, false));
            empty.addView(Ui.text(a, "لما تيجي رسالة من البنك هتتسجل لوحدها", 12, Ui.SUB, false));
            col.addView(empty);
            return a.wrap(col);
        }
        String day = "";
        long dayTotal = 0;
        LinearLayout dayBox = null;
        int shown = 0;
        long recNow = System.currentTimeMillis();
        java.util.Set<String> recurring = new java.util.HashSet<>();
        for (Recurring.Item ri : Recurring.detect(a.db.list(ArDate.addDays(recNow, -400), recNow),
                a.db.recurring())) {
            recurring.add(ri.key);
        }
        for (Txn t : list) {
            String d = ArDate.dayMonthYear(t.ts);
            if (!d.equals(day)) {
                if (dayBox != null) col.addView(dayBox);
                day = d;
                dayBox = Ui.column(a);
                LinearLayout head = Ui.row(a);
                TextView dh = Ui.text(a, ArDate.dayName(t.ts) + " · " + d, 12, Ui.SUB, true);
                head.addView(dh, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                head.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 4));
                dayBox.addView(head);
            }
            dayBox.addView(txnRow(a, t, recurring));
            shown++;
            if (shown >= 400) break;
        }
        if (dayBox != null) col.addView(dayBox);
        if (list.size() > 400) {
            TextView more = Ui.text(a, "فيه " + (list.size() - 400) + " حركة أقدم — استخدم التصدير لو محتاجها",
                    11, Ui.SUB, false);
            more.setPadding(0, Ui.dp(a, 12), 0, 0);
            col.addView(more);
        }
        return a.wrap(col);
    }

    static View txnRow(final MainActivity a, final Txn t) {
        return txnRow(a, t, null);
    }

    static View txnRow(final MainActivity a, final Txn t, final java.util.Set<String> recurring) {
        LinearLayout card = Ui.row(a);
        card.setBackground(Ui.glass(a, 16));
        int p = Ui.dp(a, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 3), 0, Ui.dp(a, 3));
        card.setLayoutParams(lp);

        TextView icon = Ui.text(a, Cat.emoji(t.category), 18, Ui.TEXT, false);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Ui.solid(a, 0x33FFFFFF, 14));
        card.addView(icon, Ui.lp(Ui.dp(a, 42), Ui.dp(a, 42)));

        LinearLayout mid = Ui.column(a);
        mid.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 6), 0);
        String title = t.merchant;
        if (SmsParser.isGenericMerchant(title)) title = Cat.label(t.category);
        TextView name = Ui.text(a, title, 14, Ui.TEXT, true);
        name.setMaxLines(1);
        mid.addView(name);
        String meta = Cat.label(t.category) + " · " + Accounts.label(t) + " · " + ArDate.time(t.ts);
        if (recurring != null && recurring.contains(Categorizer.normalize(t.merchant))) {
            meta = "متكرر · " + meta;
        }
        if (t.cash && !t.cashTagged) meta = "محتاجة تصنيف · " + meta;
        TextView m = Ui.text(a, meta, 11, Ui.SUB, false);
        m.setMaxLines(1);
        mid.addView(m);
        card.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView amount = Ui.text(a, (t.debit ? "-" : "+") + Money.fmt(t.amount), 14,
                t.debit ? Ui.TEXT : Ui.MINT, true);
        card.addView(amount);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Dialogs.txn(a, t); }
        });
        return card;
    }

    // --------------------------------------------------------------- summary

    static View summary(final MainActivity a) {
        LinearLayout col = a.column();
        col.addView(Ui.text(a, "الملخص", 24, Ui.TEXT, true));
        TextView sub = Ui.text(a, "ملخص جاهز تبعته على واتساب للأسرة", 12, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 12));
        col.addView(sub);

        LinearLayout chips = Ui.row(a);
        for (int i = 0; i < SUM_PERIODS.length; i++) {
            final int idx = i;
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(a, 8), 0);
            chips.addView(Ui.chip(a, SUM_PERIODS[i], a.sumPeriod == i, new View.OnClickListener() {
                @Override public void onClick(View v) { a.sumPeriod = idx; a.showTab(2); }
            }), lp);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        col.addView(hs);
        col.addView(Ui.spacer(a, 12));

        long now = System.currentTimeMillis();
        long from, to;
        String title = SUM_PERIODS[a.sumPeriod];
        if (a.sumPeriod == 0) {
            from = ArDate.startOfDay(now);
            to = ArDate.endOfDay(now);
        } else if (a.sumPeriod == 1) {
            from = ArDate.startOfWeek(now);
            to = ArDate.endOfDay(now);
        } else if (a.sumPeriod == 2) {
            from = ArDate.startOfMonth(now);
            to = ArDate.endOfDay(now);
        } else {
            long last = ArDate.addMonths(now, -1);
            from = ArDate.startOfMonth(last);
            to = ArDate.endOfMonth(last);
            title = ArDate.MONTHS[ArDate.cal(last).get(java.util.Calendar.MONTH)];
        }
        List<Txn> list = a.db.list(from, to);
        int days = a.sumPeriod == 0 ? 1 : a.sumPeriod == 1 ? 7
                : ArDate.cal(to).get(java.util.Calendar.DAY_OF_MONTH);
        SummaryText.Stats st = SummaryText.compute(list, days);
        String text = SummaryText.build(title, ArDate.range(from, to), st, 6, 3);
        a.lastSummary = text;

        LinearLayout card = Ui.card(a);
        TextView body = Ui.text(a, text, 13, Ui.TEXT, false);
        body.setLineSpacing(Ui.dp(a, 5), 1f);
        card.addView(body);
        col.addView(card);
        col.addView(Ui.spacer(a, 12));

        LinearLayout actions = Ui.row(a);
        actions.addView(Ui.button(a, "مشاركة على واتساب", true, new View.OnClickListener() {
            @Override public void onClick(View v) { a.shareSummary(a.lastSummary); }
        }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(new View(a), Ui.lp(Ui.dp(a, 10), 1));
        actions.addView(Ui.button(a, "نسخ", false, new View.OnClickListener() {
            @Override public void onClick(View v) { a.copy(a.lastSummary); }
        }), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(actions);
        col.addView(Ui.spacer(a, 14));

        col.addView(recurringCard(a));
        return a.wrap(col);
    }

    static View recurringCard(final MainActivity a) {
        LinearLayout card = Ui.card(a);
        card.addView(Ui.text(a, "الدفعات المتكررة", 15, Ui.TEXT, true));
        TextView sub = Ui.text(a, "بيتعرّف عليها لوحده: نفس المبلغ بيتكرر كل شهر أو كل أسبوع "
                + "لنفس المكان أو الشخص — إيجار أو قسط أو اشتراك. بفكّرك قبل ميعادها.",
                11, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
        card.addView(sub);

        long now = System.currentTimeMillis();
        List<Txn> all = a.db.list(ArDate.addDays(now, -400), now);
        List<Recurring.Item> items = Recurring.detect(all, a.db.recurring());
        if (items.isEmpty()) {
            card.addView(Ui.text(a, "لسه مفيش دفعات متكررة واضحة. لما تتكرر دفعة شهرين هتظهر هنا.",
                    12, Ui.SUB, false));
            return card;
        }
        for (final Recurring.Item it : items) {
            LinearLayout row = Ui.row(a);
            row.setPadding(0, Ui.dp(a, 9), 0, Ui.dp(a, 9));
            LinearLayout mid = Ui.column(a);
            mid.addView(Ui.text(a, it.label, 14, Ui.TEXT, true));
            int due = Recurring.dueInDays(it, now);
            String meta = Recurring.periodLabel(it.periodDays) + " · يوم " + it.day
                    + (it.periodDays >= 25 ? " من الشهر" : "")
                    + (due == 0 ? " · النهاردة" : due == 1 ? " · بكرة" : " · بعد " + due + " يوم")
                    + " · " + Cat.label(it.category);
            mid.addView(Ui.text(a, meta, 11, Ui.SUB, false));
            row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.text(a, Money.fmtEg(it.amount), 13, Ui.TEXT, true));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Dialogs.recurring(a, it); }
            });
            card.addView(row);
            card.addView(Ui.divider(a));
        }
        return card;
    }

    // -------------------------------------------------------------- settings

    static View settings(final MainActivity a) {
        LinearLayout col = a.column();
        col.addView(Ui.text(a, "الإعدادات", 24, Ui.TEXT, true));
        col.addView(Ui.spacer(a, 12));

        // country: decides the banks, the shop dictionary and the currency
        LinearLayout country = Ui.card(a);
        country.addView(Ui.text(a, "البلد", 15, Ui.TEXT, true));
        country.addView(Ui.text(a, "بيغيّر قائمة البنوك والمحافظ وقاموس المحلات والعملة (جنيه / ريال).",
                11, Ui.SUB, false));
        final String cur = a.db.kv("country", "eg");
        LinearLayout cRow = Ui.row(a);
        cRow.setPadding(0, Ui.dp(a, 10), 0, 0);
        String[] codes = {"eg", "sa"};
        String[] names = {"مصر", "السعودية"};
        for (int k = 0; k < codes.length; k++) {
            final String code = codes[k];
            boolean on = code.equals(cur);
            TextView chip = Ui.chip(a, names[k], on, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    a.db.setKv("country", code);
                    Money.setCountry(code);
                    a.db.applyCountry(code);
                    a.showTab(3);
                }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(a, 8), 0);
            cRow.addView(chip, lp);
        }
        country.addView(cRow);
        country.addView(Ui.text(a, "العملة الحالية: " + Money.symbol(), 11, Ui.SUB, false));
        col.addView(country);
        col.addView(Ui.spacer(a, 12));

        // cash withdrawals: counted as spending, or kept apart
        LinearLayout cashCard = Ui.card(a);
        cashCard.addView(Ui.text(a, "سحب الكاش (ATM)", 15, Ui.TEXT, true));
        TextView cashHint = Ui.text(a, "أي سحب من ماكينة صراف بيتصنّف \"سحب كاش\". "
                + "مفعّل: السحب بيتعرض لوحده ومش بيتحسب في إجمالي المصروف (عشان ميتحسبش مرتين "
                + "لما تصرف الكاش). موقوف: السحب بيتحسب مصروف عادي.", 11, Ui.SUB, false);
        cashHint.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        cashHint.setLineSpacing(Ui.dp(a, 4), 1f);
        cashCard.addView(cashHint);
        LinearLayout cashRow = Ui.row(a);
        String[] cl = {"افصل السحب (مفعّل)", "احسبه مصروف"};
        for (int k = 0; k < 2; k++) {
            final boolean sep = k == 0;
            TextView chip = Ui.chip(a, cl[k], Cat.separateCash == sep, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Cat.separateCash = sep;
                    a.db.setKv("cash_separate", sep ? "1" : "0");
                    a.showTab(3);
                }
            });
            LinearLayout.LayoutParams clp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, Ui.dp(a, 8), 0);
            cashRow.addView(chip, clp);
        }
        cashCard.addView(cashRow);
        col.addView(cashCard);
        col.addView(Ui.spacer(a, 12));

        // SMS source
        LinearLayout sms = Ui.card(a);
        sms.addView(Ui.text(a, "قراءة رسائل البنك", 15, Ui.TEXT, true));
        int total = a.db.count();
        TextView cnt = Ui.text(a, "متسجل عندك " + total + " حركة من آخر 12 شهر.", 11, Ui.SUB, false);
        cnt.setPadding(0, Ui.dp(a, 4), 0, 0);
        sms.addView(cnt);
        TextView which = Ui.text(a, "بقرأ الرسائل من المصادر اللي مفعّلة تحت بس "
                + "(تحت: المصادر اللي بقرأ منها). أي رسالة من أي مصدر تاني بتتجاهل خالص.",
                11, Ui.SUB, false);
        which.setPadding(0, Ui.dp(a, 6), 0, 0);
        which.setLineSpacing(Ui.dp(a, 4), 1f);
        sms.addView(which);
        long lastImport = 0;
        try { lastImport = Long.parseLong(a.db.kv("last_import", "0")); } catch (Exception ignored) {}
        if (lastImport > 0) {
            TextView li = Ui.text(a, "آخر قراءة: " + ArDate.dayMonth(lastImport) + " "
                    + ArDate.time(lastImport), 10, Ui.SUB, false);
            li.setPadding(0, Ui.dp(a, 4), 0, 0);
            sms.addView(li);
        }
        sms.addView(Ui.spacer(a, 10));
        sms.addView(Ui.button(a, "اقرأ آخر 12 شهر", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!a.hasSmsPermission()) {
                    a.requestPerms();
                } else {
                    a.runImport();
                }
            }
        }));
        sms.addView(Ui.spacer(a, 8));
        sms.addView(Ui.button(a, "أضف مرسل مش متعرّف عليه", false, new View.OnClickListener() {
            @Override public void onClick(View v) { Dialogs.addSender(a); }
        }));
        Map<String, int[]> senders = a.db.senders();
        if (!senders.isEmpty()) {
            sms.addView(Ui.spacer(a, 10));
            sms.addView(Ui.text(a, "مين بيبعت الحركات", 12, Ui.SUB, true));
            TextView hint2 = Ui.text(a, "اضغط على أي مرسل تشوف الرسائل اللي اتاخدت منه، "
                    + "وتستبعد أي رسالة طلعت إعلان.", 10, Ui.SUB, false);
            hint2.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 4));
            sms.addView(hint2);
            for (final Map.Entry<String, int[]> e : senders.entrySet()) {
                LinearLayout row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 7), 0, Ui.dp(a, 7));
                LinearLayout mid = Ui.column(a);
                String label = Sources.labelOf(e.getKey());
                if (label == null) label = SenderFilter.display(e.getKey());
                mid.addView(Ui.text(a, label, 13, Ui.TEXT, false));
                final boolean[] state = {e.getValue()[1] == 1};
                mid.addView(Ui.text(a, e.getValue()[0] + " رسالة · "
                        + (state[0] ? "بيتحسب" : "متجاهل"), 10, Ui.SUB, false));
                row.addView(mid, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                final TextView chip = Ui.chip(a, state[0] ? "مفعّل" : "موقوف", state[0], null);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (state[0]) {
                            confirmOffSender(a, e.getKey(), chip, state);
                        } else {
                            try {
                                a.db.setSenderEnabled(e.getKey(), true);
                                state[0] = true;
                                setChip(chip, true);
                                a.toast("اتفعّل — اضغط اقرأ آخر 12 شهر");
                            } catch (Exception ex) {
                                a.toast("مقدرتش أحفظ");
                            }
                        }
                    }
                });
                row.addView(chip);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        android.content.Intent i = new android.content.Intent(a, SenderActivity.class);
                        i.putExtra("sender", e.getKey());
                        a.startActivity(i);
                    }
                });
                sms.addView(row);
            }
        }
        col.addView(sms);
        col.addView(Ui.spacer(a, 12));

        // sources: which institutions may create a movement at all
        LinearLayout src = Ui.card(a);
        src.addView(Ui.text(a, "المصادر اللي بقرأ منها", 15, Ui.TEXT, true));
        TextView srcSub = Ui.text(a, "بس المصادر اللي مفعّلة هنا بتتحسب. أي رسالة من أي "
                + "مصدر تاني بتتجاهل خالص ومش بتوصل للمراجعة.", 11, Ui.SUB, false);
        srcSub.setPadding(0, Ui.dp(a, 5), 0, 0);
        srcSub.setLineSpacing(Ui.dp(a, 4), 1f);
        src.addView(srcSub);
        for (int kind = 0; kind <= 2; kind++) {
            src.addView(Ui.spacer(a, 10));
            src.addView(Ui.text(a, Sources.kindLabel(kind), 12, Ui.SUB, true));
            for (final Sources.Item item : Sources.ALL) {
                if (item.kind != kind) continue;
                LinearLayout row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
                row.addView(Ui.text(a, item.label, 13, Ui.TEXT, false),
                        Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                final boolean[] state = {a.db.sourceEnabled(item.id)};
                final TextView chip = Ui.chip(a, state[0] ? "مفعّل" : "موقوف", state[0], null);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (state[0]) {
                            confirmOffSource(a, item, chip, state);
                        } else {
                            try {
                                a.db.setSourceEnabled(item.id, true);
                                state[0] = true;
                                setChip(chip, true);
                                a.toast("اتفعّل — اضغط اقرأ آخر 12 شهر");
                            } catch (Exception e) {
                                a.toast("مقدرتش أحفظ");
                            }
                        }
                    }
                });
                row.addView(chip);
                src.addView(row);
            }
        }
        col.addView(src);
        col.addView(Ui.spacer(a, 12));


        // budgets
        LinearLayout bud = Ui.card(a);
        bud.addView(Ui.text(a, "الميزانية الشهرية", 15, Ui.TEXT, true));
        bud.addView(Ui.text(a, "اضغط على أي تصنيف تحدد له مبلغ شهري", 11, Ui.SUB, false));
        Map<String, Long> budgets = a.db.budgets();
        LinearLayout totalRow = Ui.row(a);
        totalRow.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
        totalRow.addView(Ui.text(a, "🎯 إجمالي الشهر", 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        long tot = budgets.containsKey("TOTAL") ? budgets.get("TOTAL") : 0;
        totalRow.addView(Ui.text(a, tot > 0 ? Money.fmtEg(tot) : "حدد", 12,
                tot > 0 ? Ui.MINT : Ui.SUB, true));
        totalRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                long cur = a.db.budgets().containsKey("TOTAL") ? a.db.budgets().get("TOTAL") : 0;
                Dialogs.budget(a, "TOTAL", cur);
            }
        });
        bud.addView(totalRow);
        bud.addView(Ui.divider(a));
        for (final String key : Cat.order()) {
            LinearLayout row = Ui.row(a);
            row.setPadding(0, Ui.dp(a, 9), 0, Ui.dp(a, 9));
            row.addView(Ui.text(a, Cat.emoji(key) + " " + Cat.label(key), 13, Ui.TEXT, false),
                    Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            long v = budgets.containsKey(key) ? budgets.get(key) : 0;
            row.addView(Ui.text(a, v > 0 ? Money.fmtEg(v) : "حدد", 12, v > 0 ? Ui.MINT : Ui.SUB, true));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Map<String, Long> b = a.db.budgets();
                    Dialogs.budget(a, key, b.containsKey(key) ? b.get(key) : 0);
                }
            });
            bud.addView(row);
        }
        col.addView(bud);
        col.addView(Ui.spacer(a, 12));

        // reminders
        LinearLayout rem = Ui.card(a);
        rem.addView(Ui.text(a, "التذكيرات", 15, Ui.TEXT, true));
        rem.addView(Ui.spacer(a, 8));
        final boolean cashOn = a.db.kvInt("reminder", 1) == 1;
        LinearLayout r1 = Ui.row(a);
        r1.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        r1.addView(Ui.text(a, "🔔 تذكير مساءً لو فيه كاش محتاج تصنيف", 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r1.addView(Ui.chip(a, cashOn ? "شغّال" : "مقفول", cashOn, new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean now = !cashOn;
                a.db.setKv("reminder", now ? "1" : "0");
                ReminderReceiver.schedule(a, now);
                a.showTab(3);
            }
        }));
        rem.addView(r1);
        final boolean recOn = a.db.kvInt("rec_reminder", 1) == 1;
        LinearLayout r2 = Ui.row(a);
        r2.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        r2.addView(Ui.text(a, "🔁 تذكير الدفعات المتكررة في ميعادها", 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r2.addView(Ui.chip(a, recOn ? "شغّال" : "مقفول", recOn, new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.db.setKv("rec_reminder", recOn ? "0" : "1");
                a.showTab(3);
            }
        }));
        rem.addView(r2);
        final boolean webOn = a.db.kvInt("web_lookup", 1) == 1;
        LinearLayout r3 = Ui.row(a);
        r3.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        r3.addView(Ui.text(a, "🔎 بحث أونلاين عن اسم المحل لو مش معروف", 13, Ui.TEXT, false),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r3.addView(Ui.chip(a, webOn ? "شغّال" : "مقفول", webOn, new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean now = !webOn;
                a.db.setKv("web_lookup", now ? "1" : "0");
                a.showTab(3);
                if (now) WebLookup.fillUnknown(a, 25);
            }
        }));
        rem.addView(r3);
        TextView webNote = Ui.text(a,
                "بيبعت اسم المحل بس — مفيش مبالغ ولا أرقام كروت ولا نص رسايل. النتيجة بتتخزن على تلفونك "
                + "فمش بيتكرر البحث. لو قفلته، التصنيف بيرجع للقاموس اللي جوه التطبيق.",
                11, Ui.SUB, false);
        webNote.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 4));
        rem.addView(webNote);
        col.addView(rem);
        col.addView(Ui.spacer(a, 12));

        // data
        LinearLayout data = Ui.card(a);
        data.addView(Ui.text(a, "بياناتك", 15, Ui.TEXT, true));
        data.addView(Ui.text(a, "كل حاجة محفوظة على تلفونك. مفيش سيرفر ومفيش حساب. "
                + "الإنترنت بيتستخدم بس لو مفتاح بحث أسماء المحلات شغّال، وباسم المحل لوحده.",
                11, Ui.SUB, false));
        data.addView(Ui.spacer(a, 10));
        data.addView(Ui.button(a, "صدّر الحركات CSV", false, new View.OnClickListener() {
            @Override public void onClick(View v) { a.exportCsv(); }
        }));
        data.addView(Ui.spacer(a, 8));
        data.addView(Ui.button(a, "امسح كل البيانات", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a)
                    .setMessage("هتمسح كل الحركات والإعدادات؟")
                    .setPositiveButton("امسح", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            a.db.deleteAll();
                            a.toast("اتمسحت");
                            a.showTab(0);
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
            }
        }));
        col.addView(data);
        col.addView(Ui.spacer(a, 12));

        LinearLayout about = Ui.card(a);
        about.addView(Ui.text(a, "عن التطبيق", 15, Ui.TEXT, true));
        TextView t = Ui.text(a, "مصاريفي بيقرأ رسائل SMS من البنك والمحافظ على تلفونك "
                + "ويسجل المصاريف لوحده، يصنّفها، ويسألك عن أي مبلغ مش واضح. "
                + "بيستخدم صلاحية الرسائل (READ_SMS) لأنها الأسهل والأأمن ومجانية: "
                + "مفيش إنترنت، مفيش حساب، ومفيش أي بيانات بتخرج من التلفون.", 12, Ui.SUB, false);
        t.setLineSpacing(Ui.dp(a, 4), 1f);
        t.setPadding(0, Ui.dp(a, 8), 0, 0);
        about.addView(t);
        col.addView(about);
        return a.wrap(col);
    }

    static void setChip(TextView chip, boolean on) {
        chip.setText(on ? "مفعّل" : "موقوف");
        chip.setBackground(on ? Ui.solid(chip.getContext(), Ui.ACCENT, 20)
                : Ui.glass(chip.getContext(), 20));
        chip.setTextColor(on ? Ui.ACCENT_DARK : Ui.TEXT);
    }

    /** Switching a sender off asks first, then clears its movements and flips the chip. */
    static void confirmOffSender(final MainActivity a, final String key, final TextView chip,
                                 final boolean[] state) {
        new AlertDialog.Builder(a)
            .setMessage("توقف رسايل " + SenderFilter.display(key)
                    + " وتتحذف حركاته من الحسابات؟")
            .setPositiveButton("استبعد", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    try {
                        a.db.deleteBySender(key);
                        a.db.setSenderEnabled(key, false);
                        state[0] = false;
                        setChip(chip, false);
                        a.toast("اتوقف واتحذفت حركاته");
                        a.refreshTab();
                    } catch (Exception e) {
                        a.toast("مقدرتش أحفظ");
                    }
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    /** Switching a whole institution off clears its movements too. */
    static void confirmOffSource(final MainActivity a, final Sources.Item item,
                                 final TextView chip, final boolean[] state) {
        int n = 0;
        for (Txn t : a.db.all()) {
            Sources.Item s = Sources.find(t.sender);
            if (s != null && s.id.equals(item.id)) n++;
        }
        final int count = n;
        new AlertDialog.Builder(a)
            .setMessage("توقف " + item.label + "؟ هتتحذف " + count + " حركة محسوبة منه.")
            .setPositiveButton("استبعد", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    try {
                        for (Txn t : a.db.all()) {
                            Sources.Item s = Sources.find(t.sender);
                            if (s != null && s.id.equals(item.id)) a.db.delete(t.id);
                        }
                        a.db.setSourceEnabled(item.id, false);
                        state[0] = false;
                        setChip(chip, false);
                        a.toast("اتوقف — اتحذف " + count + " حركة");
                        a.refreshTab();
                    } catch (Exception e) {
                        a.toast("مقدرتش أحفظ");
                    }
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }
}
