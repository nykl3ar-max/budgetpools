package com.budgetpools.app;

import android.content.Context;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Labels derived from stored values, always in German. */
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

    /** Today, yesterday or the date, used for day headers in the history. */
    public static String dayLabel(Context c, long ts) {
        Calendar now = Calendar.getInstance(Locale.GERMANY);
        Calendar day = Calendar.getInstance(Locale.GERMANY);
        day.setTimeInMillis(ts);
        if (sameDay(now, day)) {
            return c.getString(R.string.today);
        }
        Calendar yesterday = Calendar.getInstance(Locale.GERMANY);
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

    /** "X von Y gespart". */
    public static String savedLine(Context c, long saved, long goal) {
        return c.getString(R.string.pool_goal_line, Money.format(saved), Money.format(goal));
    }

    public static String time(Context c, long ts) {
        DateFormat f = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.GERMANY);
        return f.format(new Date(ts));
    }

    public static String date(Context c, long ts) {
        DateFormat f = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.GERMANY);
        return f.format(new Date(ts));
    }

    /** Short month name for the history bars. */
    public static String shortMonth(Context c, int offset) {
        Calendar cal = MonthEngine.startOf(System.currentTimeMillis(), Prefs.monthStart(c));
        cal.add(Calendar.MONTH, offset);
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MMM", Locale.GERMANY);
        String value = f.format(new Date(cal.getTimeInMillis()));
        return value.replace(".", "");
    }
}
