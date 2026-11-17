package com.budgetpools.app;

/** Plain data objects used across the app. */
class Pool {
    long id;
    String name = "";
    long budget;
    long balance;
    int color;
    int rollover = -1; // -1 global, 0 reset, 1 carry over
    long categoryId;   // optional: expenses of this category default to the pool
    int pos;
}

class Tx {
    long id;
    String type = "expense";
    long amount;
    long poolId;
    long dstPoolId;
    long categoryId;
    String note = "";
    long ts;
    String monthKey;
}

class FixedCost {
    long id;
    String name = "";
    long amount;
    long poolId;
    int auto = -1; // -1 global, 0 manual, 1 automatic
    String paidMonth = "";
}

class Category {
    long id;
    String nameDe = "";
    String nameEn = "";
    String presetKey;
    boolean hidden;
    int pos;

    String name(boolean german) {
        if (german) {
            return nameDe;
        }
        return nameEn == null || nameEn.trim().isEmpty() ? nameDe : nameEn;
    }
}
