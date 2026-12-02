package com.budgetpools.app;

import android.content.Context;

/** The blocks that can be shown and ordered on the custom home screen. */
public enum HomeWidget {
    DAY("day", R.string.widget_day, R.string.widget_day_desc),
    AVAILABLE("available", R.string.widget_available, R.string.widget_available_desc),
    POOLS("pools", R.string.widget_pools, R.string.widget_pools_desc),
    TASKS("tasks", R.string.widget_tasks, R.string.widget_tasks_desc),
    CASH("cash", R.string.widget_cash, R.string.widget_cash_desc),
    RECENT("recent", R.string.widget_recent, R.string.widget_recent_desc);

    public final String key;
    private final int labelRes;
    private final int descriptionRes;

    HomeWidget(String key, int labelRes, int descriptionRes) {
        this.key = key;
        this.labelRes = labelRes;
        this.descriptionRes = descriptionRes;
    }

    public String label(Context c) {
        return c.getString(labelRes);
    }

    public String description(Context c) {
        return c.getString(descriptionRes);
    }

    public static HomeWidget fromKey(String key) {
        if (key != null) {
            for (HomeWidget widget : values()) {
                if (widget.key.equals(key)) {
                    return widget;
                }
            }
        }
        return null;
    }
}
