package com.budgetpools.app;

import java.util.Locale;

/**
 * The one place that guesses a category from what the person typed. It only
 * ever fills a field that is still empty; a manual choice always wins.
 */
public final class Categories {

    private Categories() {
    }

    /** Preset key for a note, a fixed-cost name or a pool name, 0 when unsure. */
    public static long byKeyword(Db db, String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0;
        }
        String s = text.toLowerCase(Locale.GERMANY);
        if (has(s, "miete", "mietzahlung", "wohnung", "nebenkosten")) {
            return db.categoryIdByPreset("rent");
        }
        if (has(s, "strom", "gas", "wasser", "heizung", "energie", "stadtwerke")) {
            return db.categoryIdByPreset("utilities");
        }
        if (has(s, "versicherung", "haftpflicht", "hausrat", "kfz-versicherung")) {
            return db.categoryIdByPreset("insurance");
        }
        if (has(s, "lebensmittel", "einkauf", "supermarkt", "aldi", "lidl", "rewe",
                "edeka", "kaufland", "penny", "netto", "dm", "rossmann")) {
            return db.categoryIdByPreset("groceries");
        }
        if (has(s, "tanken", "benzin", "diesel", "sprit", "tankstelle")) {
            return db.categoryIdByPreset("fuel");
        }
        if (has(s, "abo", "netflix", "spotify", "disney", "prime", "youtube", "dazn",
                "rundfunk")) {
            return db.categoryIdByPreset("subscriptions");
        }
        if (has(s, "apotheke", "drogerie", "drogeriemarkt")) {
            return db.categoryIdByPreset("drugstore");
        }
        if (has(s, "kleidung", "schuhe", "hemd", "hose", "jacke")) {
            return db.categoryIdByPreset("clothing");
        }
        if (has(s, "haushalt", "putzmittel", "reinigung", "moebel", "möbel", "geschirr")) {
            return db.categoryIdByPreset("household");
        }
        if (has(s, "freizeit", "kino", "restaurant", "cafe", "café", "essen gehen",
                "konzert", "verein", "fitness")) {
            return db.categoryIdByPreset("leisure");
        }
        if (has(s, "tabak", "zigarette", "zigaretten", "dampfen")) {
            return db.categoryIdByPreset("tobacco");
        }
        if (has(s, "sparen", "ruecklage", "rücklage", "notgroschen")) {
            return db.categoryIdByPreset("reserve");
        }
        if (has(s, "gehalt", "lohn", "einkommen", "bescheid")) {
            return db.categoryIdByPreset("salary");
        }
        return 0;
    }

    /**
     * Category for a booked fixed cost: its own name first, then the category
     * of its pool, then none. Rent stays rent even when the pool is "Wohnen".
     */
    public static long forFixed(Db db, FixedCost f) {
        if (f == null) {
            return 0;
        }
        if (f.categoryId > 0) {
            return f.categoryId;
        }
        long guessed = byKeyword(db, f.name);
        if (guessed > 0) {
            return guessed;
        }
        Pool pool = f.poolId > 0 ? db.pool(f.poolId) : null;
        return pool == null ? 0 : pool.categoryId;
    }

    /**
     * Category for a new expense: the pool name wins over a stored default, so
     * a pool called "Miete" stays rent even if its default was set years ago.
     */
    public static long forPool(Db db, Pool pool) {
        if (pool == null) {
            return 0;
        }
        long named = byKeyword(db, pool.name);
        if (named > 0) {
            return named;
        }
        return pool.categoryId;
    }

    private static boolean has(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
