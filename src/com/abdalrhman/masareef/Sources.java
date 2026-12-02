package com.abdalrhman.masareef;

import java.util.Locale;

/**
 * The institutions this app reads from.
 *
 * Only a source that is switched on may create a movement, so an advertisement or a message
 * from anybody else can never reach the totals or the review list. The catalogue is written
 * once per person: edit the "on" flag of each item, or let the user toggle them in Settings.
 */
public final class Sources {
    private Sources() {}

    public static final int BANK = 0;
    public static final int WALLET = 1;
    public static final int FINANCE = 2;

    public static final class Item {
        public final String id;
        public final String label;
        public final int kind;
        public final boolean on;
        public final String[] match;

        Item(String id, String label, int kind, boolean on, String[] match) {
            this.id = id;
            this.label = label;
            this.kind = kind;
            this.on = on;
            this.match = match;
        }
    }

    // الترتيب مهم: أول مصدر كلمته تطابق اسم المرسل هو اللي بيتاخد.
    // "on" معناها شغال افتراضيًا؛ المستخدم يقدر يغيّره من الإعدادات.
    /** Order matters: the first item whose keyword matches the sender wins. */
    public static final Item[] ALL = {
        // ---- the sources this user actually has, switched on
        new Item("qnb", "QNB", BANK, true,
                new String[]{"QNB", "QATAR NATIONAL"}),
        new Item("bdc", "بنك القاهرة", BANK, true,
                new String[]{"BANQUE DU CAIRE", "BANQUEDUCAIRE", "BDC", "بنك القاهره"}),
        new Item("bm", "بنك مصر", BANK, true,
                new String[]{"BANQUE MISR", "BANQUEMISR", "MISR", "بنك مصر"}),
        new Item("hdb", "بنك التعمير والإسكان HDB", BANK, true,
                new String[]{"HDB", "HOUSING", "التعمير"}),
        new Item("telda", "تيلدا Telda", BANK, true,
                new String[]{"TELDA", "تيلدا"}),
        new Item("fawry", "فوري Fawry", BANK, true,
                new String[]{"FAWRY", "فوري"}),
        new Item("vodafone", "فودافون كاش", WALLET, true,
                new String[]{"VODAFONE", "VODACASH", "VF CASH", "فودافون"}),
        new Item("etisalat", "اتصالات كاش / e&", WALLET, true,
                new String[]{"ETISALAT", "اتصالات"}),
        new Item("aman", "أمان", FINANCE, true,
                new String[]{"AMAN", "امان"}),
        new Item("valu", "فاليو valU", FINANCE, true,
                new String[]{"VALU", "فاليو"}),
        new Item("contact", "كونتاكت Contact", FINANCE, true,
                new String[]{"CONTACT", "كونتاكت"}),

        // ---- Saudi Arabia: on by default so the same app works for a friend there
        new Item("rajhi", "مصرف الراجحي Al Rajhi", BANK, true,
                new String[]{"AL RAJHI", "ALRAJHI", "RAJHI", "الراجحي"}),
        new Item("snb", "الأهلي السعودي SNB", BANK, true,
                new String[]{"SNB", "SAUDI NATIONAL", "AL AHLI", "ALAHLI", "الاهلي"}),
        new Item("riyad", "بنك الرياض Riyad Bank", BANK, true,
                new String[]{"RIYAD", "RIYADBANK", "الرياض"}),
        new Item("sabb", "بنك ساب SABB", BANK, true,
                new String[]{"SABB", "SAUDI BRITISH", "ساب"}),
        new Item("bsf", "البنك السعودي الفرنسي", BANK, true,
                new String[]{"SAUDI FRANSI", "FRANSI", "الفرنسي"}),
        new Item("saibsa", "البنك السعودي للاستثمار SAIB", BANK, true,
                new String[]{"SAIB", "SAUDI INVESTMENT"}),
        new Item("alinma", "مصرف الإنماء Alinma", BANK, true,
                new String[]{"ALINMA", "INMA", "الانماء"}),
        new Item("bilad", "بنك البلاد Albilad", BANK, true,
                new String[]{"ALBILAD", "BILAD", "البلاد"}),
        new Item("anb", "البنك العربي الوطني ANB", BANK, true,
                new String[]{"ANB", "ARAB NATIONAL", "العربي الوطني"}),
        new Item("sab", "البنك السعودي الأول SAB", BANK, true,
                new String[]{"SAUDI AWWAL", "SAB", "الاول"}),
        new Item("stcpay", "STC Pay", WALLET, true,
                new String[]{"STC PAY", "STCPAY"}),
        new Item("urpay", "urpay", WALLET, true,
                new String[]{"URPAY", "UR PAY"}),
        new Item("mobilipay", "Mobily Pay", WALLET, true,
                new String[]{"MOBILY PAY", "MOBILYPAY"}),

        // ---- available, switched off until somebody needs them
        new Item("cib", "CIB", BANK, false,
                new String[]{"CIB", "COMMERCIAL INTERNATIONAL"}),
        new Item("nbe", "البنك الأهلي NBE", BANK, false,
                new String[]{"NBE", "NATIONAL BANK", "الاهلي"}),
        new Item("aaib", "البنك العربي الأفريقي AAIB", BANK, false,
                new String[]{"AAIB", "ARAB AFRICAN"}),
        new Item("alex", "بنك الإسكندرية AlexBank", BANK, false,
                new String[]{"ALEXBANK", "ALEX BANK", "الاسكندريه"}),
        new Item("adib", "ADIB", BANK, false,
                new String[]{"ADIB", "ABU DHABI ISLAMIC"}),
        new Item("fab", "بنك أبوظبي الأول FAB", BANK, false,
                new String[]{"FAB", "FIRST ABU DHABI"}),
        new Item("faisal", "بنك فيصل", BANK, false,
                new String[]{"FAISAL", "فيصل"}),
        new Item("albaraka", "البركة", BANK, false,
                new String[]{"ALBARAKA", "AL BARAKA", "BARAKA", "البركه"}),
        new Item("kfh", "KFH", BANK, false,
                new String[]{"KFH", "KUWAIT FINANCE"}),
        new Item("egbank", "EG Bank", BANK, false,
                new String[]{"EGBANK", "EG BANK"}),
        new Item("saib", "SAIB", BANK, false,
                new String[]{"SAIB", "SOCIETE ARABE"}),
        new Item("attijari", "Attijariwafa", BANK, false,
                new String[]{"ATTIJARI"}),
        new Item("ca", "Crédit Agricole", BANK, false,
                new String[]{"CREDIT AGRICOLE", "CREDITAGRICOLE"}),
        new Item("hsbc", "HSBC", BANK, false,
                new String[]{"HSBC"}),
        new Item("orange", "أورنج كاش", WALLET, false,
                new String[]{"ORANGE", "اورنج"}),
        new Item("wepay", "WE Pay", WALLET, false,
                new String[]{"WE PAY", "WEPAY", "WE CASH", "WECASH"}),
        new Item("instapay", "إنستاباي", WALLET, false,
                new String[]{"INSTAPAY", "INSTA PAY", "انستاباي"}),
        new Item("paymob", "بيموب Paymob", WALLET, false,
                new String[]{"PAYMOB"}),
        new Item("meeza", "ميزة", WALLET, false,
                new String[]{"MEEZA", "ميزه"}),
        new Item("kashat", "كاشات", WALLET, false,
                new String[]{"KASHAT"}),
        new Item("sympl", "سيمبل Sympl", FINANCE, false,
                new String[]{"SYMPL"}),
        new Item("souhoola", "سهولة Souhoola", FINANCE, false,
                new String[]{"SOUHOOLA", "SOUHOULA", "سهوله"}),
        new Item("forsa", "فرصة Forsa", FINANCE, false,
                new String[]{"FORSA"}),
        new Item("sarwa", "سروة Sarwa", FINANCE, false,
                new String[]{"SARWA"}),
        new Item("khazna", "خزنة Khazna", FINANCE, false,
                new String[]{"KHAZNA", "خزنه"}),
        new Item("tasaheel", "تسهيل", FINANCE, false,
                new String[]{"TASAHEEL"})
    };

    /** The sources that belong to Saudi Arabia rather than Egypt. */
    private static final String[] SAUDI = {
        "rajhi", "snb", "riyad", "sabb", "bsf", "saibsa", "alinma", "bilad", "anb", "sab",
        "stcpay", "urpay", "mobilipay"
    };

    public static boolean isSaudi(String id) {
        for (String s : SAUDI) if (s.equals(id)) return true;
        return false;
    }

    public static Item byId(String id) {
        if (id == null) return null;
        for (Item it : ALL) if (it.id.equals(id)) return it;
        return null;
    }

    public static boolean defaultOn(String id) {
        Item it = byId(id);
        return it != null && it.on;
    }

    /** The catalogue entry a sender belongs to, or null when nobody knows it. */
    public static Item find(String sender) {
        if (sender == null) return null;
        String s = SenderFilter.norm(sender);
        if (s.isEmpty()) return null;
        // "e&" writes its own name without a space: e&, e&money, e&cash
        String tight = sender.trim().toUpperCase(Locale.US).replaceAll("\\s+", "");
        if (tight.startsWith("E&")) return byId("etisalat");
        String padded = " " + s + " ";
        for (Item it : ALL) {
            for (String k : it.match) {
                String nk = SenderFilter.norm(k);
                if (nk.isEmpty()) continue;
                // short codes only match as a whole word, so "ORANGE CASH" is not "E CASH"
                if (nk.length() <= 4) {
                    if (padded.contains(" " + nk + " ")) return it;
                } else if (s.contains(nk)) {
                    return it;
                }
            }
        }
        return null;
    }

    /** Readable name for a sender, or null when it is not in the catalogue. */
    public static String labelOf(String sender) {
        Item it = find(sender);
        return it == null ? null : it.label;
    }

    public static String kindLabel(int kind) {
        return kind == WALLET ? "المحافظ" : kind == FINANCE ? "التقسيط" : "البنوك والكروت";
    }
}
