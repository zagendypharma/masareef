package com.abdalrhman.masareef;

/** Vector icon for each category. */
public final class Icons {
    private Icons() {}

    public static int res(String key) {
        if (key == null) return R.drawable.ic_cat_uncategorized;
        Cat.Custom cu = Cat.custom(key);
        if (cu != null) return res(cu.icon);
        switch (key) {
            case Cat.GROCERIES: return R.drawable.ic_cat_groceries;
            case Cat.PHARMACY: return R.drawable.ic_cat_pharmacy;
            case Cat.RESTAURANTS: return R.drawable.ic_cat_restaurants;
            case Cat.CAFES: return R.drawable.ic_cat_cafes;
            case Cat.FUEL: return R.drawable.ic_cat_fuel;
            case Cat.TRANSPORT: return R.drawable.ic_cat_transport;
            case Cat.TELECOM: return R.drawable.ic_cat_telecom;
            case Cat.UTILITIES: return R.drawable.ic_cat_utilities;
            case Cat.RENT: return R.drawable.ic_cat_rent;
            case Cat.HEALTH: return R.drawable.ic_cat_health;
            case Cat.EDUCATION: return R.drawable.ic_cat_education;
            case Cat.CLOTHING: return R.drawable.ic_cat_clothing;
            case Cat.ENTERTAINMENT: return R.drawable.ic_cat_entertainment;
            case Cat.HOME: return R.drawable.ic_cat_home;
            case Cat.SUBSCRIPTIONS: return R.drawable.ic_cat_subscriptions;
            case Cat.CASH: return R.drawable.ic_cat_cash;
            case Cat.TRANSFERS: return R.drawable.ic_cat_transfers;
            case Cat.CHARITY: return R.drawable.ic_cat_charity;
            case Cat.OTHER: return R.drawable.ic_cat_other;
            case "TOTAL": return R.drawable.ic_cat_total;
            case "car": return R.drawable.ic_cat_car;
            case "gift": return R.drawable.ic_cat_gift;
            case "pet": return R.drawable.ic_cat_pet;
            case "baby": return R.drawable.ic_cat_baby;
            case "travel": return R.drawable.ic_cat_travel;
            case "fitness": return R.drawable.ic_cat_fitness;
            case "tools": return R.drawable.ic_cat_tools;
            default: return R.drawable.ic_cat_uncategorized;
        }
    }
}
