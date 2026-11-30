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
    long alreadySpent; // setup only: amount already spent this month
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
}

class Category {
    long id;
    String nameDe = "";
    String nameEn = "";
    String presetKey;
    String kind = "expense";
    boolean hidden;
    int pos;

    String name(boolean german) {
        if (german) {
            return nameDe;
        }
        return nameEn == null || nameEn.trim().isEmpty() ? nameDe : nameEn;
    }

    /** Display name in the active language, including Polish presets. */
    String displayName(Context c) {
        String lang = Prefs.lang(c);
        if ("de".equals(lang)) {
            return nameDe;
        }
        if ("pl".equals(lang) && presetKey != null) {
            int res = Text.presetRes(presetKey);
            if (res != 0) {
                return c.getString(res);
            }
        }
        return nameEn == null || nameEn.trim().isEmpty() ? nameDe : nameEn;
    }
}
