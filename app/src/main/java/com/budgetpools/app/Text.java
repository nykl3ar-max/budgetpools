package com.budgetpools.app;

import android.content.Context;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/** Localized labels derived from stored values. */
public class Text {

    public static int typeRes(String type) {
        if ("income".equals(type)) {
            return R.string.type_income;
        }
        if ("saving".equals(type)) {
            return R.string.type_saving;
        }
        if ("cash_in".equals(type)) {
            return R.string.type_cash_in;
        }
        if ("cash_out".equals(type)) {
            return R.string.type_cash_out;
        }
        if ("transfer".equals(type)) {
            return R.string.type_transfer;
        }
        return R.string.type_expense;
    }

    public static String typeLabel(Context c, String type) {
        return c.getString(typeRes(type));
    }

    public static boolean incoming(String type) {
        return "income".equals(type) || "cash_in".equals(type);
    }

    public static String poolName(Context c, long id) {
        Pool p = Db.get(c).pool(id);
        return p == null ? "" : p.name;
    }

    public static String categoryName(Context c, long id) {
        Category cat = Db.get(c).category(id);
        if (cat == null) {
            return c.getString(R.string.uncategorized);
        }
        return cat.name(Prefs.german(c));
    }

    public static String date(Context c, long ts) {
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        DateFormat f = DateFormat.getDateInstance(DateFormat.MEDIUM,
                locale == null ? Locale.getDefault() : locale);
        return f.format(new Date(ts));
    }
}
