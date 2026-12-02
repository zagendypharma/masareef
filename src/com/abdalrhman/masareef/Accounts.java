package com.abdalrhman.masareef;

import java.util.Locale;

/** Friendly names for banks and e-wallets, taken from the SMS sender and card digits. */
public final class Accounts {
    private Accounts() {}

    public static String label(Txn t) {
        String s = t.sender == null ? "" : t.sender.toUpperCase(Locale.US);
        if (s.contains("VODAFONE")) return "فودافون كاش";
        if (s.contains("ETISALAT")) return "اتصالات كاش";
        if (s.contains("ORANGE")) return "أورنج كاش";
        if (s.contains("WE PAY") || s.contains("WEPAY") || s.contains("WECASH")
                || s.trim().equals("WE")) return "WE Pay";
        if (s.contains("INSTAPAY") || s.contains("INSTA PAY")) return "إنستاباي";
        if (s.contains("PAYMOB")) return "بيموب";
        if (s.contains("TELDA")) return "تيلدا";
        if (s.contains("VALU")) return "فاليو";
        if (s.contains("MEEZA")) return "ميزة";
        if (s.contains("FAWRY")) return "فوري";
        String base = SenderFilter.display(t.sender);
        if (t.card != null && !t.card.isEmpty()) return base + " •" + t.card;
        return base;
    }
}
