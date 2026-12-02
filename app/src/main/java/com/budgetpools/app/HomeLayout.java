package com.budgetpools.app;

import android.content.Context;

/** The four start-screen compositions, in the order the picker shows them. */
public enum HomeLayout {
    LEDGER("ledger", R.string.layout_ledger, R.string.layout_ledger_desc),
    CARDS("cards", R.string.layout_cards, R.string.layout_cards_desc),
    FOCUS("focus", R.string.layout_focus, R.string.layout_focus_desc),
    CUSTOM("custom", R.string.layout_custom, R.string.layout_custom_desc);

    public final String key;
    private final int labelRes;
    private final int descriptionRes;

    HomeLayout(String key, int labelRes, int descriptionRes) {
        this.key = key;
        this.labelRes = labelRes;
        this.descriptionRes = descriptionRes;
    }

    public String label(Context c) {
        return c.getString(labelRes);
    }

    /** Fokus shows cash only while the cash card is enabled. */
    public String description(Context c, boolean cashEnabled) {
        if (this == FOCUS && !cashEnabled) {
            return c.getString(R.string.layout_focus_desc_no_cash);
        }
        return c.getString(descriptionRes);
    }

    public static HomeLayout fromKey(String key) {
        if (key != null) {
            for (HomeLayout layout : values()) {
                if (layout.key.equals(key)) {
                    return layout;
                }
            }
        }
        return LEDGER;
    }
}
