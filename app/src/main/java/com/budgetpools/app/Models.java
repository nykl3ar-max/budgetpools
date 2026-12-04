package com.budgetpools.app;

import android.content.Context;

/** Plain data objects used across the app. */
class Pool {
    long id;
    String name = "";
    long budget;
    long balance;
    int color;
    int rollover = -1; // -1 global, 0 reset, 1 carry over
    long categoryId;   // optional: expenses of this category default to the pool
    long goal;         // optional savings goal, 0 when unused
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
    long parentId; // entry this one was booked with, e.g. the cash side of an expense
}

class FixedCost {
    long id;
    String name = "";
    long amount;
    long poolId;
    int auto = -1; // -1 global, 0 manual, 1 automatic
    String paidMonth = "";
    long paidEntryId; // booking created when the item was ticked off
    long categoryId;  // own category, so rent does not inherit its pool's
}

class Category {
    long id;
    String nameDe = "";
    String nameEn = "";
    String presetKey;
    String kind = "expense";
    boolean hidden;
    int pos;

    /** Category names are deliberately German throughout the app. */
    String displayName(Context c) {
        return nameDe;
    }
}
