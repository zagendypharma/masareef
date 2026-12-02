package com.abdalrhman.masareef;

import java.util.Locale;

/**
 * Which senders are allowed to create a transaction.
 *
 * Only banks, e-wallets and installment / consumer-finance companies count. Every other
 * sender (friends, shops, marketing, telecom offers, delivery companies) is ignored, so a
 * message that merely mentions money can never inflate the totals.
 */
public final class SenderFilter {
    private SenderFilter() {}

    /** Banks and their short names, matched as a substring of the normalised sender. */
    private static final String[] BANKS = {
        "CIB", "COMMERCIAL INTERNATIONAL", "NBE", "NATIONAL BANK", "BANQUE MISR",
        "BANQUEMISR", "BANQUE DU CAIRE", "QNB", "QATAR NATIONAL", "HSBC", "AAIB",
        "ARAB AFRICAN", "ALEXBANK", "ALEX BANK", "SAIB", "SOCIETE ARABE", "ADIB",
        "ABU DHABI ISLAMIC", "FIRST ABU DHABI", "EGBANK", "EG BANK", "ALBARAKA",
        "AL BARAKA", "BARAKA", "FAISAL", "KFH", "KUWAIT FINANCE", "MASHREQ", "NBK",
        "BURGAN", "AHLI UNITED", "AL AHLI", "AHLI", "MISR", "BANQUE", "BANK",
        "HDB", "HOUSING", "EDBE", "ATTIJARI", "CREDIT AGRICOLE", "CREDITAGRICOLE",
        "NILE", "MEEZA", "VISA", "MASTERCARD", "CAIRO",
        "AL RAJHI", "ALRAJHI", "RAJHI", "SNB", "SAUDI NATIONAL", "RIYAD",
        "SABB", "SAUDI BRITISH", "SAUDI FRANSI", "FRANSI", "ALINMA", "AL BILAD",
        "ALBILAD", "BILAD", "ANB", "ARAB NATIONAL", "SAUDI AWWAL", "AWWAL",
        "MADA", "SADAD"
    };

    /** E-wallets and payment apps. */
    private static final String[] WALLETS = {
        "VODAFONE", "VODACASH", "VODA CASH", "VF CASH", "VFCASH", "ETISALAT",
        "ORANGE", "WE PAY", "WEPAY", "WE CASH", "WECASH", "INSTAPAY", "INSTA PAY",
        "PAYMOB", "FAWRY", "TELDA", "KASHAT", "MONEYFELLOWS", "MASARY", "PAYIT",
        "PAY IT", "BEE", "MOMMA", "HALAN",
        "STC PAY", "STCPAY", "URPAY", "UR PAY", "MOBILY PAY", "MOBILYPAY",
        "HALALA", "ENJAZ"
    };

    /** Installment and consumer-finance companies. */
    private static final String[] FINANCE = {
        "VALU", "CONTACT", "CONTACTNOW", "AMAN", "SYMPL", "SOUHOOLA", "FORSA",
        "SARWA", "KHAZNA", "TASAHEEL", "MOGO", "SEYADAT", "KARMA", "SAFE",
        "TAMWEEL", "ADVANCE", "EIIC", "SOUHOULA"
    };

    /** Arabic display names for wallets and finance companies. */
    private static final String[][] NAMES = {
        {"VODAFONE", "فودافون كاش"}, {"VODACASH", "فودافون كاش"}, {"VF CASH", "فودافون كاش"},
        {"ETISALAT", "اتصالات كاش"}, {"ORANGE", "أورنج كاش"},
        {"WE PAY", "WE Pay"}, {"WEPAY", "WE Pay"}, {"WE CASH", "WE Pay"}, {"WECASH", "WE Pay"},
        {"INSTAPAY", "إنستاباي"}, {"INSTA PAY", "إنستاباي"}, {"PAYMOB", "بيموب"},
        {"FAWRY", "فوري"}, {"TELDA", "تيلدا"}, {"MEEZA", "ميزة"}, {"KASHAT", "كاشات"},
        {"VALU", "فاليو"}, {"CONTACT", "كونتاكت"}, {"AMAN", "أمان"}, {"SYMPL", "سيمبل"},
        {"SOUHOOLA", "سهولة"}, {"SOUHOULA", "سهولة"}, {"MONEYFELLOWS", "موني فيلوز"},
        {"MOGO", "موجو"}, {"TASAHEEL", "تسهيل"}, {"KHAZNA", "خزنة"}
    };

    /** Arabic sender names, already unified (no hamza, teh marbuta written as heh). */
    private static final String[] ARABIC = {
        "بنك", "مصرف", "الاهلي", "مصر", "القاهره", "الاسكندريه", "التجاري", "العربي",
        "الاسلامي", "فودافون", "اتصالات", "اورنج", "انستاباي", "فاليو", "امان",
        "كونتاكت", "فوري", "ميزه", "كاش", "محفظه", "تيلدا", "سهوله", "خزنه",
        "الراجحي", "الرياض", "الانماء", "البلاد", "الفرنسي", "ساب"
    };

    /** Words that only a bank / wallet message carries. Used for numeric shortcode senders. */
    private static final String[] BODY_MARKERS = {
        "بنك", "مصرف", "bank", "بطاق", "كارت", "card", "حساب", "account", "رصيد",
        "balance", "avail", "instapay", "محفظ", "wallet", "atm", "credit", "debit",
        "ريال", "sar", "mada", "مدى"
    };

    /** Uppercase, letters and digits only, single spaces, Arabic letters unified. */
    public static String norm(String sender) {
        if (sender == null) return "";
        String s = sender.toUpperCase(Locale.US);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u064B' && c <= '\u0652') continue;   // Arabic diacritics
            if (c == '\u0623' || c == '\u0625' || c == '\u0622') c = '\u0627';
            else if (c == '\u0629') c = '\u0647';
            else if (c == '\u0649') c = '\u064A';
            else if (c == '\u0624') c = '\u0648';
            else if (c == '\u0626') c = '\u064A';
            b.append(Character.isLetterOrDigit(c) ? c : ' ');
        }
        return b.toString().replaceAll("\\s{2,}", " ").trim();
    }

    /** A numeric shortcode such as 123456, but not an 11-digit mobile number. */
    public static boolean isShortcode(String sender) {
        if (sender == null) return false;
        return sender.trim().matches("\\+?\\d{3,8}");
    }

    private static boolean containsAny(String s, String[] list) {
        for (String k : list) if (s.contains(k)) return true;
        return false;
    }

    /** True when the sender is a known bank, e-wallet or finance company. */
    public static boolean known(String sender) {
        String s = norm(sender);
        if (s.isEmpty()) return false;
        if (s.equals("WE")) return true;
        return containsAny(s, BANKS) || containsAny(s, WALLETS) || containsAny(s, FINANCE)
                || containsAny(s, ARABIC);
    }

    /** True when the body carries bank wording, used to trust a bare numeric shortcode. */
    public static boolean hasBankMarker(String body) {
        if (body == null) return false;
        String t = body.toLowerCase(Locale.US);
        for (String k : BODY_MARKERS) if (t.contains(k)) return true;
        return false;
    }

    /**
     * The gate: may this sender produce a transaction?
     * A known bank / wallet / finance sender always may. An unknown numeric shortcode may
     * only when the message itself carries bank wording. Everything else is ignored.
     */
    public static boolean isFinancial(String sender, String body) {
        if (known(sender)) return true;
        return isShortcode(sender) && hasBankMarker(body);
    }

    /** Arabic name for a wallet / finance sender, or null for banks and unknown senders. */
    public static String friendly(String sender) {
        String s = norm(sender);
        if (s.isEmpty()) return null;
        for (String[] n : NAMES) if (s.contains(n[0])) return n[1];
        return null;
    }

    /** A readable sender name: the Arabic brand when known, otherwise the raw sender. */
    public static String display(String sender) {
        String f = friendly(sender);
        if (f != null) return f;
        if (sender == null || sender.trim().isEmpty()) return "رسائل";
        return sender.trim();
    }
}
