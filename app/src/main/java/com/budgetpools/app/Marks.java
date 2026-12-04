package com.budgetpools.app;

/** Quiet identity colours for categories, pools and booking types. */
public class Marks {

    /** Colours come from the active theme, never from a second palette. */
    public static int presetColor(String key) {
        if (key == null) {
            return Theme.poolColors(0);
        }
        if ("fuel".equals(key) || "side_job".equals(key) || "utilities".equals(key)) {
            return Theme.poolColors(0);
        }
        if ("groceries".equals(key) || "salary".equals(key)
                || "drugstore".equals(key)) {
            return Theme.poolColors(1);
        }
        if ("leisure".equals(key) || "household".equals(key)) {
            return Theme.poolColors(2);
        }
        if ("clothing".equals(key) || "gift".equals(key) || "insurance".equals(key)) {
            return Theme.poolColors(3);
        }
        if ("tobacco".equals(key) || "refund".equals(key)
                || "reserve".equals(key) || "rent".equals(key)) {
            return Theme.poolColors(4);
        }
        return Theme.poolColors(5);
    }

    public static int customColor(long id) {
        return Theme.poolColors((int) (Math.abs(id)
                % Theme.POOL_COLORS_DARK.length));
    }

    public static int categoryColor(Category cat) {
        if (cat == null) {
            return Theme.muted;
        }
        return cat.presetKey == null ? customColor(cat.id) : presetColor(cat.presetKey);
    }

    public static int typeColor(String type) {
        if ("income".equals(type) || "cash_in".equals(type)) {
            return Theme.good;
        }
        if ("transfer".equals(type)) {
            return Theme.exact;
        }
        if ("saving".equals(type)) {
            return Theme.poolColors(4);
        }
        if ("cash_out".equals(type)) {
            return Theme.muted;
        }
        return Theme.muted;
    }

    public static int poolColor(Pool pool) {
        // 0 means "use the accent", so the default pool still has an identity
        // instead of disappearing into the grey.
        return pool.color == 0 ? Theme.action : displayColor(pool.color);
    }

    /**
     * A colour picked in the other theme is remapped to the same slot of the
     * active palette, so a sage pool stays sage instead of turning pale. The
     * editor uses the same mapping so its selected swatch stays visible.
     */
    public static int displayColor(int color) {
        int[] from = Theme.dark ? Theme.POOL_COLORS_LIGHT : Theme.POOL_COLORS_DARK;
        int[] to = Theme.dark ? Theme.POOL_COLORS_DARK : Theme.POOL_COLORS_LIGHT;
        for (int i = 0; i < from.length; i++) {
            if (from[i] == color) {
                return to[i];
            }
        }
        return color;
    }
}
