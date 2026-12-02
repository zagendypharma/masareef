package com.abdalrhman.masareef;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Local SQLite store. Everything stays on the phone. */
public class Db extends SQLiteOpenHelper {
    private static final String NAME = "masareef.db";
    private static final int V = 7;

    public Db(Context c) {
        super(c.getApplicationContext(), NAME, null, V);
    }

    @Override
    public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE txn("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "ts INTEGER NOT NULL,"
                + "amount INTEGER NOT NULL,"
                + "dir INTEGER NOT NULL,"
                + "merchant TEXT,"
                + "raw TEXT,"
                + "sender TEXT,"
                + "card TEXT,"
                + "category TEXT,"
                + "note TEXT,"
                + "source INTEGER DEFAULT 0,"
                + "needs_review INTEGER DEFAULT 0,"
                + "is_cash INTEGER DEFAULT 0,"
                + "cash_tagged INTEGER DEFAULT 1,"
                + "balance INTEGER DEFAULT -1,"
                + "sms_ts INTEGER DEFAULT 0,"
                + "hash TEXT UNIQUE)");
        d.execSQL("CREATE INDEX idx_txn_ts ON txn(ts)");
        d.execSQL("CREATE TABLE rule(merchant TEXT PRIMARY KEY, category TEXT)");
        d.execSQL("CREATE TABLE budget(category TEXT PRIMARY KEY, amount INTEGER)");
        d.execSQL("CREATE TABLE sender(sender TEXT PRIMARY KEY, cnt INTEGER, enabled INTEGER)");
        d.execSQL("CREATE TABLE kv(k TEXT PRIMARY KEY, v TEXT)");
        d.execSQL("CREATE TABLE recurring(k TEXT PRIMARY KEY, label TEXT, category TEXT,"
                + " amount INTEGER, period INTEGER, day INTEGER, remind INTEGER)");
        d.execSQL("CREATE TABLE excluded(hash TEXT PRIMARY KEY, ts INTEGER, sender TEXT, body TEXT)");
        d.execSQL("CREATE TABLE source(id TEXT PRIMARY KEY, enabled INTEGER)");
        d.execSQL("CREATE TABLE category(id TEXT PRIMARY KEY, label TEXT, icon TEXT, color INTEGER)");
        d.execSQL("CREATE TABLE webcat(name TEXT PRIMARY KEY, cat TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase d, int o, int n) {
        if (o < 2) {
            // v1 counted every sender and every number it could find, which produced
            // absurd totals. Start clean and let the new rules import again.
            d.execSQL("DELETE FROM txn");
            d.execSQL("DELETE FROM sender");
            d.execSQL("DELETE FROM kv WHERE k='last_import'");
        }
        if (o < 3) {
            d.execSQL("CREATE TABLE IF NOT EXISTS excluded(hash TEXT PRIMARY KEY, ts INTEGER,"
                    + " sender TEXT, body TEXT)");
        }
        if (o < 4) {
            d.execSQL("CREATE TABLE IF NOT EXISTS source(id TEXT PRIMARY KEY, enabled INTEGER)");
        }
        if (o < 5) {
            d.execSQL("ALTER TABLE txn ADD COLUMN sms_ts INTEGER DEFAULT 0");
        }
        if (o < 6) {
            d.execSQL("CREATE TABLE IF NOT EXISTS category(id TEXT PRIMARY KEY, label TEXT,"
                    + " icon TEXT, color INTEGER)");
        }
        if (o < 7) {
            d.execSQL("CREATE TABLE IF NOT EXISTS webcat(name TEXT PRIMARY KEY, cat TEXT)");
        }
    }

    private static final String[] COLS = {"id", "ts", "amount", "dir", "merchant", "raw",
        "sender", "card", "category", "note", "source", "needs_review", "is_cash",
        "cash_tagged", "balance", "hash", "sms_ts"};

    private static Txn read(Cursor c) {
        Txn t = new Txn();
        t.id = c.getLong(0);
        t.ts = c.getLong(1);
        t.amount = c.getLong(2);
        t.debit = c.getInt(3) == 0;
        t.merchant = c.getString(4) == null ? "" : c.getString(4);
        t.raw = c.getString(5) == null ? "" : c.getString(5);
        t.sender = c.getString(6) == null ? "" : c.getString(6);
        t.card = c.getString(7) == null ? "" : c.getString(7);
        t.category = c.getString(8) == null ? Cat.UNCATEGORIZED : c.getString(8);
        t.note = c.getString(9) == null ? "" : c.getString(9);
        t.source = c.getInt(10);
        t.needsReview = c.getInt(11) == 1;
        t.cash = c.getInt(12) == 1;
        t.cashTagged = c.getInt(13) == 1;
        t.balance = c.getLong(14);
        t.hash = c.getString(15) == null ? "" : c.getString(15);
        t.smsTs = c.getLong(16);
        return t;
    }

    public long insert(Txn t) {
        ContentValues v = new ContentValues();
        v.put("ts", t.ts);
        v.put("amount", t.amount);
        v.put("dir", t.debit ? 0 : 1);
        v.put("merchant", t.merchant);
        v.put("raw", t.raw);
        v.put("sender", t.sender);
        v.put("card", t.card);
        v.put("category", t.category);
        v.put("note", t.note);
        v.put("source", t.source);
        v.put("needs_review", t.needsReview ? 1 : 0);
        v.put("is_cash", t.cash ? 1 : 0);
        v.put("cash_tagged", t.cashTagged ? 1 : 0);
        v.put("balance", t.balance);
        v.put("hash", t.hash);
        v.put("sms_ts", t.smsTs);
        return getWritableDatabase().insertWithOnConflict("txn", null, v,
                SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<Txn> list(long from, long to) {
        List<Txn> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("txn", COLS, "ts BETWEEN ? AND ?",
                new String[]{"" + from, "" + to}, null, null, "ts DESC, id DESC");
        while (c.moveToNext()) out.add(read(c));
        c.close();
        return out;
    }

    public List<Txn> all() {
        List<Txn> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("txn", COLS, null, null, null, null,
                "ts DESC, id DESC");
        while (c.moveToNext()) out.add(read(c));
        c.close();
        return out;
    }

    public List<Txn> pendingCash() {
        List<Txn> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("txn", COLS,
                "is_cash=1 AND cash_tagged=0 AND dir=0", null, null, null, "ts DESC");
        while (c.moveToNext()) out.add(read(c));
        c.close();
        return out;
    }

    /** Debits that still need a category, newest first. */
    public List<Txn> reviewQueue() {
        List<Txn> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("txn", COLS,
                "needs_review=1 AND dir=0 AND is_cash=0", null, null, null, "ts DESC, id DESC");
        while (c.moveToNext()) out.add(read(c));
        c.close();
        return out;
    }

    /** How many questions the user will be asked: one per unknown merchant. */
    public int reviewCount() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(DISTINCT merchant) FROM txn "
                + "WHERE needs_review=1 AND dir=0 AND is_cash=0", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    /** Applies one category to every movement of this merchant and stops asking. */
    public void categorizeMerchant(String merchant, String cat) {
        if (merchant == null || merchant.isEmpty()) return;
        ContentValues v = new ContentValues();
        v.put("category", cat);
        v.put("needs_review", 0);
        getWritableDatabase().update("txn", v, "merchant=? AND dir=0 AND needs_review=1",
                new String[]{merchant});
        setRule(merchant, cat);
    }

    /** Stops asking about this merchant and files it under "أخرى". */
    public void dismissMerchant(String merchant) {
        if (merchant == null || merchant.isEmpty()) return;
        ContentValues v = new ContentValues();
        v.put("category", Cat.OTHER);
        v.put("needs_review", 0);
        getWritableDatabase().update("txn", v, "merchant=? AND needs_review=1",
                new String[]{merchant});
    }

    public Txn byId(long id) {
        Cursor c = getReadableDatabase().query("txn", COLS, "id=?",
                new String[]{"" + id}, null, null, null);
        Txn t = null;
        if (c.moveToFirst()) t = read(c);
        c.close();
        return t;
    }

    public int count() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM txn", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public void setCategory(long id, String cat) {
        ContentValues v = new ContentValues();
        v.put("category", cat);
        v.put("needs_review", 0);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void setCash(long id, boolean cash) {
        ContentValues v = new ContentValues();
        v.put("is_cash", cash ? 1 : 0);
        v.put("cash_tagged", cash ? 0 : 1);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void setMerchant(long id, String merchant) {
        ContentValues v = new ContentValues();
        v.put("merchant", merchant == null ? "" : merchant);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void setAmount(long id, long amount) {
        ContentValues v = new ContentValues();
        v.put("amount", amount);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    /** Moves a movement to another date without touching anything else. */
    public void setTs(long id, long ts) {
        ContentValues v = new ContentValues();
        v.put("ts", ts);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void setNote(long id, String note) {
        ContentValues v = new ContentValues();
        v.put("note", note);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void tagCash(long id, String cat, String note) {
        ContentValues v = new ContentValues();
        v.put("category", cat);
        v.put("note", note);
        v.put("cash_tagged", 1);
        getWritableDatabase().update("txn", v, "id=?", new String[]{"" + id});
    }

    public void delete(long id) {
        getWritableDatabase().delete("txn", "id=?", new String[]{"" + id});
    }

    public void deleteAll() {
        getWritableDatabase().delete("txn", null, null);
        getWritableDatabase().delete("sender", null, null);
    }

    public Map<String, String> rules() {
        Map<String, String> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT merchant, category FROM rule", null);
        while (c.moveToNext()) m.put(c.getString(0), c.getString(1));
        c.close();
        return m;
    }

    public void setRule(String merchant, String cat) {
        ContentValues v = new ContentValues();
        v.put("merchant", Categorizer.normalize(merchant));
        v.put("category", cat);
        getWritableDatabase().insertWithOnConflict("rule", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Map<String, Long> budgets() {
        Map<String, Long> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT category, amount FROM budget", null);
        while (c.moveToNext()) m.put(c.getString(0), c.getLong(1));
        c.close();
        return m;
    }

    public void setBudget(String cat, long amount) {
        if (amount <= 0) {
            getWritableDatabase().delete("budget", "category=?", new String[]{cat});
        } else {
            ContentValues v = new ContentValues();
            v.put("category", cat);
            v.put("amount", amount);
            getWritableDatabase().insertWithOnConflict("budget", null, v,
                    SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public void upsertSender(String sender, int cnt, boolean enabled) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT enabled FROM sender WHERE sender=?", new String[]{sender});
        boolean exists = c.moveToFirst();
        int current = exists ? c.getInt(0) : (enabled ? 1 : 0);
        c.close();
        ContentValues v = new ContentValues();
        v.put("sender", sender);
        v.put("cnt", cnt);
        v.put("enabled", current);
        getWritableDatabase().insertWithOnConflict("sender", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Map<String, int[]> senders() {
        Map<String, int[]> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT sender, cnt, enabled FROM sender ORDER BY cnt DESC", null);
        while (c.moveToNext()) m.put(c.getString(0), new int[]{c.getInt(1), c.getInt(2)});
        c.close();
        return m;
    }

    public boolean senderEnabled(String sender) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT enabled FROM sender WHERE sender=?", new String[]{sender});
        boolean en = true;   // it already passed the bank / wallet filter
        if (c.moveToFirst()) en = c.getInt(0) == 1;
        c.close();
        return en;
    }

    public List<Txn> bySender(String sender) {
        List<Txn> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("txn", COLS, "sender=?",
                new String[]{sender}, null, null, "ts DESC, id DESC");
        while (c.moveToNext()) out.add(read(c));
        c.close();
        return out;
    }

    public void deleteByHash(String hash) {
        if (hash == null || hash.isEmpty()) return;
        getWritableDatabase().delete("txn", "hash=?", new String[]{hash});
    }

    public void deleteBySender(String sender) {
        getWritableDatabase().delete("txn", "sender=?", new String[]{sender});
    }

    /** True when the user threw this exact SMS out, so an import must not bring it back. */
    public boolean isExcluded(String hash) {
        if (hash == null || hash.isEmpty()) return false;
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM excluded WHERE hash=?", new String[]{hash});
        boolean yes = c.moveToFirst();
        c.close();
        return yes;
    }

    public void exclude(String hash, long ts, String sender, String body) {
        ContentValues v = new ContentValues();
        v.put("hash", hash);
        v.put("ts", ts);
        v.put("sender", sender);
        v.put("body", body);
        getWritableDatabase().insertWithOnConflict("excluded", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Every sender the user left switched on. Read once per import. */
    public java.util.Set<String> enabledSenders() {
        java.util.Set<String> out = new java.util.HashSet<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT sender FROM sender WHERE enabled=1", null);
        while (c.moveToNext()) out.add(c.getString(0));
        c.close();
        return out;
    }

    // ------------------------------------------------------- online lookup

    /** Shops still waiting for a review and never looked up online. */
    public java.util.List<String> unknownMerchants(int limit) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT merchant FROM txn WHERE dir=0 AND needs_review=1"
                + " AND merchant IS NOT NULL AND merchant<>'' AND category=?"
                + " AND merchant NOT IN (SELECT name FROM webcat) LIMIT ?",
                new String[]{Cat.UNCATEGORIZED, "" + limit});
        while (c.moveToNext()) out.add(c.getString(0));
        c.close();
        return out;
    }

    /** The stored answer for a shop, or null when it was never looked up. */
    public String webCached(String name) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT cat FROM webcat WHERE name=?", new String[]{name});
        String r = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return r;
    }

    public void saveWeb(String name, String cat) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("cat", cat == null ? "" : cat);
        getWritableDatabase().insertWithOnConflict("webcat", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------------------------------------------------------- categories

    /** Loads the user's own categories into the shared list the UI reads. */
    public void loadCategories() {
        java.util.List<Cat.Custom> list = new java.util.ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, label, icon, color FROM category ORDER BY rowid", null);
        while (c.moveToNext()) {
            list.add(new Cat.Custom(c.getString(0), c.getString(1),
                    c.getString(2) == null ? Cat.OTHER : c.getString(2), c.getInt(3)));
        }
        c.close();
        Cat.setCustoms(list);
    }

    public void addCategory(String id, String label, String icon, int color) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("label", label);
        v.put("icon", icon);
        v.put("color", color);
        getWritableDatabase().insertWithOnConflict("category", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
        loadCategories();
    }

    // ------------------------------------------------------------- sources

    /** Is this institution switched on? Falls back to the catalogue default. */
    public boolean sourceEnabled(String id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT enabled FROM source WHERE id=?", new String[]{id});
        boolean on;
        if (c.moveToFirst()) on = c.getInt(0) == 1;
        else on = Sources.defaultOn(id);
        c.close();
        return on;
    }

    public void setSourceEnabled(String id, boolean on) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("enabled", on ? 1 : 0);
        getWritableDatabase().insertWithOnConflict("source", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public java.util.Set<String> enabledSourceIds() {
        java.util.Set<String> out = new java.util.HashSet<>();
        for (Sources.Item it : Sources.ALL) if (sourceEnabled(it.id)) out.add(it.id);
        return out;
    }

    /** sender -> 1/0, for every sender the app has seen. */
    public Map<String, Integer> senderStates() {
        Map<String, Integer> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT sender, enabled FROM sender", null);
        while (c.moveToNext()) m.put(c.getString(0), c.getInt(1));
        c.close();
        return m;
    }

    /**
     * The one gate every message passes: an institution that is switched on, or a sender the
     * user added himself. Everything else may not create a movement.
     */
    public boolean senderAllowed(String sender) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT enabled FROM sender WHERE sender=?", new String[]{sender});
        boolean allowed;
        if (c.moveToFirst()) {
            allowed = c.getInt(0) == 1;
        } else {
            Sources.Item src = Sources.find(sender);
            allowed = src != null && sourceEnabled(src.id);
        }
        c.close();
        return allowed;
    }

    /** True when the user added this sender himself and left it switched on. */
    public boolean hasSender(String sender) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT enabled FROM sender WHERE sender=? AND enabled=1", new String[]{sender});
        boolean yes = c.moveToFirst();
        c.close();
        return yes;
    }

    /** Adds a sender the user typed himself, so an unknown bank is not missed. */
    public void addSender(String sender) {
        if (sender == null || sender.trim().isEmpty()) return;
        setSenderEnabled(sender.trim(), true);
    }

    public void setSenderEnabled(String sender, boolean en) {
        ContentValues v = new ContentValues();
        v.put("enabled", en ? 1 : 0);
        int n = getWritableDatabase().update("sender", v, "sender=?", new String[]{sender});
        if (n == 0) {
            ContentValues w = new ContentValues();
            w.put("sender", sender);
            w.put("cnt", 0);
            w.put("enabled", en ? 1 : 0);
            getWritableDatabase().insertWithOnConflict("sender", null, w,
                    SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public String kv(String k, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM kv WHERE k=?", new String[]{k});
        String out = c.moveToFirst() ? c.getString(0) : def;
        c.close();
        return out;
    }

    public void setKv(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        getWritableDatabase().insertWithOnConflict("kv", null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public java.util.Map<String, Recurring.Saved> recurring() {
        java.util.Map<String, Recurring.Saved> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT k, label, category, amount, period, day, remind FROM recurring", null);
        while (c.moveToNext()) {
            Recurring.Saved s = new Recurring.Saved();
            s.label = c.getString(1) == null ? "" : c.getString(1);
            s.category = c.getString(2) == null ? Cat.UNCATEGORIZED : c.getString(2);
            s.amount = c.getLong(3);
            s.periodDays = c.getInt(4);
            s.day = c.getInt(5);
            s.remind = c.getInt(6) == 1;
            m.put(c.getString(0), s);
        }
        c.close();
        return m;
    }

    /** "This is not a repeated payment": it stops showing and never comes back. */
    public void muteRecurring(String key, int periodDays, int day) {
        saveRecurring(key, "", Cat.UNCATEGORIZED, 0, periodDays, day, false);
    }

    public void saveRecurring(String key, String label, String category, long amount,
                              int periodDays, int day, boolean remind) {
        ContentValues v = new ContentValues();
        v.put("k", key);
        v.put("label", label);
        v.put("category", category);
        v.put("amount", amount);
        v.put("period", periodDays);
        v.put("day", day);
        v.put("remind", remind ? 1 : 0);
        getWritableDatabase().insertWithOnConflict("recurring", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Switches the sources of the chosen country on and the other country's off. */
    public void applyCountry(String country) {
        boolean sa = "sa".equals(country);
        for (Sources.Item it : Sources.ALL) {
            boolean mine = Sources.isSaudi(it.id) == sa;
            setSourceEnabled(it.id, mine && it.on);
        }
    }

    public int kvInt(String k, int def) {
        try {
            return Integer.parseInt(kv(k, "" + def));
        } catch (Exception e) {
            return def;
        }
    }
}
