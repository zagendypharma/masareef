package com.abdalrhman.masareef;

/** Spending categories: stable keys, Arabic labels, emoji and colours. */
public final class Cat {
    private Cat() {}

    public static final String GROCERIES = "groceries";
    public static final String PHARMACY = "pharmacy";
    public static final String RESTAURANTS = "restaurants";
    public static final String CAFES = "cafes";
    public static final String FUEL = "fuel";
    public static final String TRANSPORT = "transport";
    public static final String TELECOM = "telecom";
    public static final String UTILITIES = "utilities";
    public static final String RENT = "rent";
    public static final String HEALTH = "health";
    public static final String EDUCATION = "education";
    public static final String CLOTHING = "clothing";
    public static final String ENTERTAINMENT = "entertainment";
    public static final String HOME = "home";
    public static final String SUBSCRIPTIONS = "subscriptions";
    public static final String CASH = "cash";
    public static final String TRANSFERS = "transfers";
    public static final String CHARITY = "charity";
    public static final String OTHER = "other";
    public static final String INCOME = "income";
    public static final String UNCATEGORIZED = "uncategorized";

    /** When true (the default) cash withdrawals sit in their own "سحب كاش" bucket and are
     *  kept out of the spending totals; the Settings switch turns this off. */
    public static volatile boolean separateCash = true;

    // سحب الكاش بيتفصل عن المصروف لما الخيار شغال (الافتراضي)، عشان لما تصرف الفلوس
    // دي بعدين مايتحسبوش مرتين.
    public static boolean isSeparatedCash(Txn t) {
        return separateCash && t.debit && CASH.equals(t.category);
    }

    public static final String[] ORDER = {
        GROCERIES, RESTAURANTS, CAFES, PHARMACY, FUEL, TRANSPORT, TELECOM, UTILITIES,
        RENT, HEALTH, EDUCATION, CLOTHING, ENTERTAINMENT, HOME, SUBSCRIPTIONS, CASH,
        TRANSFERS, CHARITY, OTHER, UNCATEGORIZED
    };

    /** A category the user created himself: a name and one icon from the built-in set. */
    public static final class Custom {
        public final String id;
        public final String label;
        public final String icon;
        public final int color;

        public Custom(String id, String label, String icon, int color) {
            this.id = id;
            this.label = label;
            this.icon = icon;
            this.color = color;
        }
    }

    private static final java.util.ArrayList<Custom> CUSTOMS = new java.util.ArrayList<>();

    /** Colours handed to new categories, one after another. */
    public static final int[] PALETTE = {
        0xFF2E9E6B, 0xFFE8833A, 0xFF3B9AE1, 0xFFB07A4A, 0xFF7C6BD6,
        0xFFE4577A, 0xFFD9A22E, 0xFF5C6BC0, 0xFF2FA8A0, 0xFFC25BA6
    };

    public static void setCustoms(java.util.List<Custom> list) {
        CUSTOMS.clear();
        if (list != null) CUSTOMS.addAll(list);
    }

    public static java.util.List<Custom> customs() {
        return CUSTOMS;
    }

    public static Custom custom(String key) {
        if (key == null) return null;
        for (Custom c : CUSTOMS) if (c.id.equals(key)) return c;
        return null;
    }

    /** Built-in categories in order, then the user's own, then "أخرى". */
    public static String[] order() {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String k : ORDER) {
            if (k.equals(OTHER) || k.equals(UNCATEGORIZED)) continue;
            out.add(k);
        }
        for (Custom c : CUSTOMS) out.add(c.id);
        out.add(OTHER);
        return out.toArray(new String[0]);
    }

    public static String label(String key) {
        if (key == null) return "غير مصنّف";
        Custom cu = custom(key);
        if (cu != null) return cu.label;
        if ("TOTAL".equals(key)) return "إجمالي الشهر";
        if (INCOME.equals(key)) return "دخل";
        switch (key) {
            case GROCERIES: return "سوبر ماركت";
            case PHARMACY: return "صيدلية";
            case RESTAURANTS: return "مطاعم";
            case CAFES: return "كافيهات";
            case FUEL: return "بنزين";
            case TRANSPORT: return "مواصلات";
            case TELECOM: return "موبايل وإنترنت";
            case UTILITIES: return "فواتير";
            case RENT: return "إيجار";
            case HEALTH: return "صحة";
            case EDUCATION: return "تعليم";
            case CLOTHING: return "ملابس";
            case ENTERTAINMENT: return "ترفيه";
            case HOME: return "البيت والأدوات";
            case SUBSCRIPTIONS: return "اشتراكات";
            case CASH: return "سحب كاش";
            case TRANSFERS: return "تحويلات";
            case CHARITY: return "صدقة";
            case OTHER: return "أخرى";
            default: return "غير مصنّف";
        }
    }

    public static String emoji(String key) {
        if (key == null) return "❓";
        Custom cu = custom(key);
        if (cu != null) return emoji(cu.icon);
        if ("TOTAL".equals(key)) return "🎯";
        if (INCOME.equals(key)) return "💰";
        switch (key) {
            case GROCERIES: return "🛒";
            case PHARMACY: return "💊";
            case RESTAURANTS: return "🍽️";
            case CAFES: return "☕";
            case FUEL: return "⛽";
            case TRANSPORT: return "🚗";
            case TELECOM: return "📱";
            case UTILITIES: return "🧾";
            case RENT: return "🏠";
            case HEALTH: return "🏥";
            case EDUCATION: return "🎓";
            case CLOTHING: return "👕";
            case ENTERTAINMENT: return "🎬";
            case HOME: return "🛋️";
            case SUBSCRIPTIONS: return "🔁";
            case CASH: return "💵";
            case TRANSFERS: return "🔀";
            case CHARITY: return "🤲";
            case OTHER: return "📦";
            default: return "❓";
        }
    }

    public static int color(String key) {
        if (key == null) return 0xFF9CA3AF;
        Custom cu = custom(key);
        if (cu != null) return cu.color;
        if ("TOTAL".equals(key)) return 0xFF6EE7B7;
        if (INCOME.equals(key)) return 0xFF34D399;
        switch (key) {
            case GROCERIES: return 0xFF2E9E6B;
            case RESTAURANTS: return 0xFFE8833A;
            case CAFES: return 0xFFB07A4A;
            case PHARMACY: return 0xFF3B9AE1;
            case FUEL: return 0xFF7C6BD6;
            case TRANSPORT: return 0xFF4C9FD6;
            case TELECOM: return 0xFFE4577A;
            case UTILITIES: return 0xFFD9A22E;
            case RENT: return 0xFF5C6BC0;
            case HEALTH: return 0xFFE0574F;
            case EDUCATION: return 0xFF2FA8A0;
            case CLOTHING: return 0xFFC25BA6;
            case ENTERTAINMENT: return 0xFF8E6BD1;
            case HOME: return 0xFF9A7B4F;
            case SUBSCRIPTIONS: return 0xFF4F8C4F;
            case CASH: return 0xFF6B8E23;
            case TRANSFERS: return 0xFF6C7A89;
            case CHARITY: return 0xFF3E8E7E;
            case OTHER: return 0xFF8892A0;
            default: return 0xFF9CA3AF;
        }
    }

    public static String[] labels() {
        String[] keys = order();
        String[] out = new String[keys.length];
        for (int i = 0; i < keys.length; i++) out[i] = emoji(keys[i]) + " " + label(keys[i]);
        return out;
    }
}
