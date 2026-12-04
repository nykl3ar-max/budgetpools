package com.budgetpools.app;

import android.content.Context;

import java.text.DateFormat;
import java.util.Calendar;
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
        return cat.displayName(c);
    }

    /** Resource of a preset category name, used for the Polish translation. */
    static int presetRes(String key) {
        if ("fuel".equals(key)) {
            return R.string.preset_fuel;
        }
        if ("groceries".equals(key)) {
            return R.string.preset_groceries;
        }
        if ("tobacco".equals(key)) {
            return R.string.preset_tobacco;
        }
        if ("leisure".equals(key)) {
            return R.string.preset_leisure;
        }
        if ("subscriptions".equals(key)) {
            return R.string.preset_subscriptions;
        }
        if ("clothing".equals(key)) {
            return R.string.preset_clothing;
        }
        if ("drugstore".equals(key)) {
            return R.string.preset_drugstore;
        }
        if ("reserve".equals(key)) {
            return R.string.preset_reserve;
        }
        if ("salary".equals(key)) {
            return R.string.preset_salary;
        }
        if ("side_job".equals(key)) {
            return R.string.preset_side_job;
        }
        if ("deposit_return".equals(key)) {
            return R.string.preset_deposit_return;
        }
        if ("refund".equals(key)) {
            return R.string.preset_refund;
        }
        if ("gift".equals(key)) {
            return R.string.preset_gift;
        }
        return 0;
    }

    /** Today, yesterday or the date, used for day headers in the history. */
    public static String dayLabel(Context c, long ts) {
        Calendar now = Calendar.getInstance();
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(ts);
        if (sameDay(now, day)) {
            return c.getString(R.string.today);
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(yesterday, day)) {
            return c.getString(R.string.yesterday);
        }
        return date(c, ts);
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    /** Correct singular/plural for the remaining days in the month. */
    public static String daysLeft(Context c, int days) {
        return c.getResources().getQuantityString(R.plurals.days_left_count, days, days);
    }

    /** "X von Y gespart" in the current language. */
    public static String savedLine(Context c, long saved, long goal) {
        return c.getString(R.string.pool_goal_line, Money.format(saved), Money.format(goal));
    }

    /** Clock time for the booking rows. */
    public static String time(Context c, long ts) {
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        DateFormat f = DateFormat.getTimeInstance(DateFormat.SHORT,
                locale == null ? Locale.getDefault() : locale);
        return f.format(new Date(ts));
    }

    public static String date(Context c, long ts) {
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        DateFormat f = DateFormat.getDateInstance(DateFormat.MEDIUM,
                locale == null ? Locale.getDefault() : locale);
        return f.format(new Date(ts));
    }
}
