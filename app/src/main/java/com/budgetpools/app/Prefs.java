package com.budgetpools.app;

import android.content.Context;

import java.util.Locale;

/** Typed access to the settings table. */
public class Prefs {

    public static final String LANG = "lang";
    public static final String CURRENCY = "currency";
    public static final String NAME = "name";
    public static final String THEME = "theme";
    public static final String MONTH_START = "month_start";
    public static final String INCOME_MODE = "income_mode";
    public static final String INCOME_AMOUNT = "income_amount";
    public static final String AUTO_FIXED = "auto_fixed";
    public static final String ROLLOVER = "rollover";
    public static final String TOTAL_COLOR = "total_color";
    public static final String LAST_MONTH = "last_month";
    public static final String ONBOARDED = "onboarded";
    public static final String LOCK = "lock";
    public static final String REMIND_FIXED = "remind_fixed";
    public static final String REMIND_DAILY = "remind_daily";
    public static final String UPDATE_INTERVAL = "update_interval";
    public static final String UPDATE_LAST_CHECK = "update_last_check";
    public static final String HINT_HOME = "hint_home";
    public static final String START_WIDGETS = "start_widgets";
    public static final String CASH_ENABLED = "cash_enabled";
    public static final String ACCENT = "accent";
    public static final String COMPACT = "compact";

    public static final String DEFAULT_WIDGETS = "overview,actions,pools,tasks,cash,activity";

    /** The app always starts in German, independent of the system language. */
    public static String lang(Context c) {
        String v = Db.get(c).get(LANG, null);
        if (v == null || v.isEmpty()) {
            return "de";
        }
        return v;
    }

    public static boolean polish(Context c) {
        return "pl".equals(lang(c));
    }

    public static void setLang(Context c, String code) {
        Db.get(c).put(LANG, code);
    }

    public static boolean german(Context c) {
        return "de".equals(lang(c));
    }

    public static String currency(Context c) {
        return Db.get(c).get(CURRENCY, "EUR");
    }

    public static void setCurrency(Context c, String code) {
        Db.get(c).put(CURRENCY, code);
    }

    public static String name(Context c) {
        return Db.get(c).get(NAME, "");
    }

    public static void setName(Context c, String value) {
        Db.get(c).put(NAME, value == null ? "" : value.trim());
    }

    public static String theme(Context c) {
        return Db.get(c).get(THEME, "dark");
    }

    public static void setTheme(Context c, String value) {
        Db.get(c).put(THEME, value);
    }

    public static int monthStart(Context c) {
        long v = Db.get(c).getLong(MONTH_START, 1);
        if (v < 1) {
            v = 1;
        }
        if (v > 31) {
            v = 31;
        }
        return (int) v;
    }

    public static void setMonthStart(Context c, int day) {
        Db.get(c).putLong(MONTH_START, day);
    }

    public static String incomeMode(Context c) {
        return Db.get(c).get(INCOME_MODE, "manual");
    }

    public static void setIncomeMode(Context c, String mode) {
        Db.get(c).put(INCOME_MODE, mode);
    }

    public static long incomeAmount(Context c) {
        return Db.get(c).getLong(INCOME_AMOUNT, 0);
    }

    public static void setIncomeAmount(Context c, long cents) {
        Db.get(c).putLong(INCOME_AMOUNT, cents);
    }

    public static boolean autoFixed(Context c) {
        return Db.get(c).getBool(AUTO_FIXED, true);
    }

    public static void setAutoFixed(Context c, boolean value) {
        Db.get(c).putBool(AUTO_FIXED, value);
    }

    public static boolean rolloverGlobal(Context c) {
        return Db.get(c).getBool(ROLLOVER, false);
    }

    public static void setRolloverGlobal(Context c, boolean value) {
        Db.get(c).putBool(ROLLOVER, value);
    }

    public static int totalColor(Context c) {
        long v = Db.get(c).getLong(TOTAL_COLOR, 0xFF4C6FFF);
        return (int) v;
    }

    public static void setTotalColor(Context c, int color) {
        Db.get(c).putLong(TOTAL_COLOR, color);
    }

    public static String lastMonth(Context c) {
        return Db.get(c).get(LAST_MONTH, "");
    }

    public static void setLastMonth(Context c, String key) {
        Db.get(c).put(LAST_MONTH, key);
    }

    public static boolean onboarded(Context c) {
        return Db.get(c).getBool(ONBOARDED, false);
    }

    public static void setOnboarded(Context c, boolean value) {
        Db.get(c).putBool(ONBOARDED, value);
    }

    public static boolean lock(Context c) {
        return Db.get(c).getBool(LOCK, false);
    }

    public static void setLock(Context c, boolean value) {
        Db.get(c).putBool(LOCK, value);
    }

    public static boolean remindFixed(Context c) {
        return Db.get(c).getBool(REMIND_FIXED, false);
    }

    public static void setRemindFixed(Context c, boolean value) {
        Db.get(c).putBool(REMIND_FIXED, value);
    }

    /** daily, weekly, monthly or never. */
    public static String updateInterval(Context c) {
        return Db.get(c).get(UPDATE_INTERVAL, "weekly");
    }

    public static void setUpdateInterval(Context c, String value) {
        Db.get(c).put(UPDATE_INTERVAL, value);
    }

    public static long updateLastCheck(Context c) {
        return Db.get(c).getLong(UPDATE_LAST_CHECK, 0);
    }

    public static void setUpdateLastCheck(Context c, long value) {
        Db.get(c).putLong(UPDATE_LAST_CHECK, value);
    }

    public static boolean hintHome(Context c) {
        return Db.get(c).getBool(HINT_HOME, false);
    }

    public static void setHintHome(Context c, boolean value) {
        Db.get(c).putBool(HINT_HOME, value);
    }

    public static String startWidgets(Context c) {
        String value = Db.get(c).get(START_WIDGETS, DEFAULT_WIDGETS);
        return value == null || value.trim().isEmpty() ? DEFAULT_WIDGETS : value;
    }

    public static void setStartWidgets(Context c, String value) {
        Db.get(c).put(START_WIDGETS, value);
    }

    public static boolean cashEnabled(Context c) {
        return Db.get(c).getBool(CASH_ENABLED, true);
    }

    public static void setCashEnabled(Context c, boolean value) {
        Db.get(c).putBool(CASH_ENABLED, value);
    }

    public static int accent(Context c) {
        return Tokens.accentIndex(Db.get(c).get(ACCENT, Tokens.ACCENT_KEYS[0]));
    }

    public static void setAccent(Context c, int index) {
        int safe = Math.max(0, Math.min(Tokens.ACCENT_KEYS.length - 1, index));
        Db.get(c).put(ACCENT, Tokens.ACCENT_KEYS[safe]);
    }

    public static boolean compact(Context c) {
        return Db.get(c).getBool(COMPACT, false);
    }

    public static void setCompact(Context c, boolean value) {
        Db.get(c).putBool(COMPACT, value);
    }

    public static boolean remindDaily(Context c) {
        return Db.get(c).getBool(REMIND_DAILY, false);
    }

    public static void setRemindDaily(Context c, boolean value) {
        Db.get(c).putBool(REMIND_DAILY, value);
    }
}
