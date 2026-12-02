package com.abdalrhman.masareef;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads bank / wallet SMS from the phone inbox and stores them as transactions. */
public final class SmsImporter {
    private SmsImporter() {}

    /** How far back the import reaches. */
    public static final long WINDOW_DAYS = 366L;

    public interface Cb {
        /** Called on a background thread when the import finishes. */
        void done(int added, int scanned);
        /** Called on a background thread when the import could not run. */
        void fail(String reason);
    }

    /** Adds one SMS. Returns true when it was stored. */
    public static boolean addFromSms(Context ctx, Db db, String address, String body, long date) {
        String h = hash(address, body, date);
        if (db.isExcluded(h)) return false;
        if (!db.senderAllowed(address)) return false;
        SmsParser.Parsed p = SmsParser.parse(address, body, date, true);
        if (!p.isTxn) return false;
        Txn t = new Txn();
        t.ts = p.ts;
        t.smsTs = date;
        t.amount = p.amount;
        t.debit = p.debit;
        t.merchant = p.merchant;
        t.raw = p.raw;
        t.sender = address == null ? "" : address;
        t.card = p.card;
        t.balance = p.balance;
        t.cash = p.cash && p.debit;
        t.cashTagged = !t.cash;
        t.source = 0;
        String cat;
        if (!t.debit) {
            cat = Cat.INCOME;
        } else if (t.cash) {
            cat = Cat.CASH;
        } else {
            cat = Categorizer.categorize(t.merchant, db.rules());
            if (cat.equals(Cat.UNCATEGORIZED)) {
                // the shop name may be buried in the message: read the whole text too
                cat = Categorizer.categorize(t.raw, db.rules());
            }
            if (cat.equals(Cat.UNCATEGORIZED) && looksLikeTransfer(t.raw)) {
                cat = Cat.TRANSFERS;
            }
        }
        // only a real, named merchant on a real debit is worth asking about
        boolean ask = t.debit && !t.cash && cat.equals(Cat.UNCATEGORIZED)
                && !SmsParser.isGenericMerchant(t.merchant);
        if (!ask && t.debit && cat.equals(Cat.UNCATEGORIZED)) cat = Cat.OTHER;
        t.category = cat;
        t.needsReview = ask;
        t.hash = h;
        long id = db.insert(t);
        return id > 0;
    }

    static boolean looksLikeTransfer(String raw) {
        if (raw == null) return false;
        String low = SmsParser.normalize(raw).toLowerCase(java.util.Locale.US);
        return low.contains("تحويل") || low.contains("حوالة") || low.contains("transfer")
                || low.contains("instapay") || low.contains("محفظة") || low.contains("محفظتك");
    }

    public static String hash(String sender, String body, long date) {
        String s = (sender == null ? "" : sender) + "|" + (body == null ? "" : body) + "|" + date;
        long h = 1125899906842597L;
        for (int i = 0; i < s.length(); i++) h = 31 * h + s.charAt(i);
        return Long.toHexString(h);
    }

    /**
     * Scans the last 12 months of the SMS inbox in the background.
     *
     * Every bank / wallet sender that appears is listed in Settings, but only the ones the
     * user switched on (plus the senders he added himself) may store a movement.
     */
    public static void importInbox(final Context ctx, final Db db, final Cb cb) {
        final Context app = ctx.getApplicationContext() == null ? ctx : ctx.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                int added = 0;
                int scanned = 0;
                try {
                    long since = System.currentTimeMillis() - WINDOW_DAYS * 86400000L;
                    List<String[]> rows = new ArrayList<>();
                    Map<String, Integer> counts = new LinkedHashMap<>();
                    Map<String, Boolean> allowedBy = new LinkedHashMap<>();
                    Set<String> enabledIds = db.enabledSourceIds();
                    Map<String, Integer> states = db.senderStates();

                    Cursor c = app.getContentResolver().query(
                            Uri.parse("content://sms/inbox"),
                            new String[]{"address", "body", "date"},
                            "date >= ?", new String[]{"" + since}, "date DESC");
                    if (c == null) {
                        if (cb != null) cb.fail("مقدرتش أقرأ الرسائل");
                        return;
                    }
                    try {
                        while (c.moveToNext() && scanned < 40000) {
                            scanned++;
                            String addr = c.getString(0);
                            String body = c.getString(1);
                            long date = c.getLong(2);
                            if (addr == null) addr = "";
                            Sources.Item src = Sources.find(addr);
                            Integer state = states.get(addr);
                            boolean known = state != null || src != null
                                    || SenderFilter.isFinancial(addr, body);
                            if (!known) continue;
                            boolean allowed;
                            if (state != null) {
                                allowed = state == 1;
                            } else {
                                allowed = src != null && enabledIds.contains(src.id);
                            }
                            SmsParser.Parsed p = SmsParser.parse(addr, body, date, true);
                            if (!p.isTxn) continue;
                            Integer n = counts.get(addr);
                            counts.put(addr, n == null ? 1 : n + 1);
                            allowedBy.put(addr, allowed);
                            if (!allowed) continue;
                            rows.add(new String[]{addr, body, "" + date});
                        }
                    } finally {
                        c.close();
                    }
                    for (Map.Entry<String, Integer> e : counts.entrySet()) {
                        Boolean allowed = allowedBy.get(e.getKey());
                        db.upsertSender(e.getKey(), e.getValue(),
                                allowed != null && allowed);
                    }
                    for (String[] r : rows) {
                        if (addFromSms(app, db, r[0], r[1], Long.parseLong(r[2]))) added++;
                    }
                    db.setKv("last_import", "" + System.currentTimeMillis());
                    db.setKv("last_import_added", "" + added);
                    if (cb != null) cb.done(added, scanned);
                } catch (SecurityException e) {
                    if (cb != null) cb.fail("التطبيق مش مسموح له يقرأ الرسائل");
                } catch (Exception e) {
                    if (cb != null) cb.fail("حصلت مشكلة وأنا بقرأ الرسائل");
                }
            }
        }).start();
    }
}
