package com.abdalrhman.masareef;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.Locale;

/**
 * Optional online lookup of a shop name: the shops the offline dictionary does not know
 * are sent to OpenStreetMap (free, no account, no key) and their type becomes a category.
 * Only the shop name and the country go out. No amounts, no card numbers, no message text.
 * Answers are cached on the phone, so a shop is never looked up twice.
 */
public final class WebLookup {
    private WebLookup() {}

    private static final String ENDPOINT = "https://nominatim.openstreetmap.org/search";
    private static final long MIN_GAP_MS = 1100;
    private static long lastAt = 0;

    /** Looks up the shops still waiting for a review, in the background, then refreshes. */
    public static void fillUnknown(final MainActivity a, final int max) {
        if (a == null || a.db == null) return;
        if (a.db.kvInt("web_lookup", 1) != 1) return;
        if (!online(a)) return;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                boolean changed = false;
                try {
                    List<String> names = a.db.unknownMerchants(max);
                    for (String name : names) {
                        if (a.db.kvInt("web_lookup", 1) != 1) break;
                        String cat = a.db.webCached(name);
                        if (cat == null) {
                            cat = askAll(name);
                            if (cat != null) a.db.saveWeb(name, cat);
                        }
                        if (cat != null && !cat.isEmpty()) {
                            a.db.categorizeMerchant(name, cat);
                            changed = true;
                        }
                    }
                } catch (Throwable ignored) {
                    // a lookup must never take the app down
                }
                if (changed) {
                    a.runOnUiThread(new Runnable() {
                        @Override public void run() {
                            try {
                                a.refreshTab();
                            } catch (Throwable ignored) {
                                // tab already gone
                            }
                        }
                    });
                }
            }
        }, "web-lookup");
        t.setDaemon(true);
        t.start();
    }

    private static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo n = cm.getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Throwable e) {
            return true;
        }
    }

    /** Tries the name as written, without the shop word, and as one word. */
    private static String askAll(String name) {
        boolean failed = false;
        for (String v : variants(name)) {
            String r = ask(v);
            if (r == null) {
                failed = true;
                continue;
            }
            if (!r.isEmpty()) return r;
        }
        return failed ? null : "";
    }

    private static String[] variants(String name) {
        String base = name == null ? "" : name.trim();
        String stripped = base.replaceAll("(?i)\\b(pharmacy|pharmacies|supermarket|super market"
                + "|hyper market|market|store|shop|cafe|coffee|restaurant|rest|grill|bakery"
                + "|supermarket|mall)\\b", " ").replaceAll("\\s{2,}", " ").trim();
        String joined = base.replaceAll("\\s+", "");
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (!base.isEmpty()) set.add(base);
        if (!stripped.isEmpty() && !stripped.equals(base)) set.add(stripped);
        if (!joined.isEmpty() && !joined.equals(base)) set.add(joined);
        return set.toArray(new String[0]);
    }

    /** The category for a shop name, "" when nothing was found, null when the lookup failed. */
    private static synchronized String ask(String name) {
        long wait = MIN_GAP_MS - (System.currentTimeMillis() - lastAt);
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ignored) {
                return null;
            }
        }
        lastAt = System.currentTimeMillis();
        HttpURLConnection c = null;
        try {
            String q = URLEncoder.encode(name, "UTF-8");
            URL u = new URL(ENDPOINT + "?format=jsonv2&limit=1&addressdetails=0&countrycodes=eg&q=" + q);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "Masareef/1.7 (personal expense app)");
            c.setRequestProperty("Accept-Language", "ar,en");
            if (c.getResponseCode() != 200) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) > 0) b.write(buf, 0, r);
            in.close();
            JSONArray arr = new JSONArray(b.toString("UTF-8"));
            if (arr.length() == 0) return "";
            JSONObject o = arr.getJSONObject(0);
            String cat = o.optString("category", "");
            if (cat.isEmpty()) cat = o.optString("class", "");
            return map(cat, o.optString("type", ""));
        } catch (Throwable e) {
            return null;
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable ignored) {
                    // nothing to do
                }
            }
        }
    }

    /** OpenStreetMap's place type turned into one of the app's categories. */
    private static String map(String category, String type) {
        String c = category == null ? "" : category.toLowerCase(Locale.US);
        String t = type == null ? "" : type.toLowerCase(Locale.US);
        if (t.equals("supermarket") || t.equals("convenience") || t.equals("greengrocer")
                || t.equals("butcher") || t.equals("bakery") || t.equals("seafood")
                || t.equals("marketplace") || t.equals("deli") || t.equals("farm")) {
            return Cat.GROCERIES;
        }
        if (t.equals("chemist") || t.equals("pharmacy")) return Cat.PHARMACY;
        if (t.equals("restaurant") || t.equals("fast_food") || t.equals("food_court")
                || t.equals("canteen")) return Cat.RESTAURANTS;
        if (t.equals("cafe") || t.equals("ice_cream")) return Cat.CAFES;
        if (t.equals("fuel")) return Cat.FUEL;
        if (t.equals("car_repair") || t.equals("car_parts") || t.equals("tyres")
                || t.equals("car_wash") || t.equals("parking") || t.equals("taxi")) {
            return Cat.TRANSPORT;
        }
        if (t.equals("hospital") || t.equals("clinic") || t.equals("dentist")
                || t.equals("doctors") || t.equals("veterinary") || t.equals("fitness_centre")
                || t.equals("sports_centre") || t.equals("spa")) {
            return Cat.HEALTH;
        }
        if (t.equals("school") || t.equals("university") || t.equals("college")
                || t.equals("kindergarten") || t.equals("library") || t.equals("books")
                || t.equals("stationery") || t.equals("copyshop")) {
            return Cat.EDUCATION;
        }
        if (t.equals("clothes") || t.equals("fashion") || t.equals("shoes") || t.equals("bag")
                || t.equals("jewelry") || t.equals("sports")) {
            return Cat.CLOTHING;
        }
        if (t.equals("cinema") || t.equals("theatre") || t.equals("nightclub")
                || t.equals("hotel") || t.equals("guest_house") || t.equals("motel")) {
            return Cat.ENTERTAINMENT;
        }
        if (t.equals("bank") || t.equals("bureau_de_change") || t.equals("atm")
                || t.equals("money_transfer")) {
            return Cat.TRANSFERS;
        }
        if (t.equals("telecommunication") || t.equals("company") || t.equals("it")) {
            return Cat.TELECOM;
        }
        if (t.equals("electronics") || t.equals("computer") || t.equals("mobile_phone")
                || t.equals("hardware") || t.equals("doityourself") || t.equals("furniture")
                || t.equals("houseware") || t.equals("appliance") || t.equals("florist")
                || t.equals("gift") || t.equals("toys") || t.equals("pet")) {
            return Cat.HOME;
        }
        return "";
    }
}
