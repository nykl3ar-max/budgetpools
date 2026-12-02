package com.budgetpools.app;

import android.content.Context;

import java.util.Locale;

/** Typed access to the settings table. */
public class Prefs {

    public static final String LANG = "lang";
    public static final String CURRENCY = "currency";
    public static final String CURRENCY_NOTICE = "currency_notice";
    public static final String NAME = "name";
    public static final String THEME = "theme";
    public static final String MONTH_START = "month_start";
    public static final String INCOME_MODE = "income_mode";
    public static final String INCOME_AMOUNT = "income_amount";
    public static final String AUTO_FIXED = "auto_fixed";
    public static final String ROLLOVER = "rollover";
    public static final String LAST_MONTH = "last_month";
    public static final String INCOME_BOOKED_MONTH = "income_booked_month";
    public static final String ONBOARDED = "onboarded";
    public static final String LOCK = "lock";
    public static final String REMIND_FIXED = "remind_fixed";
    public static final String REMIND_DAILY = "remind_daily";
    public static final String UPDATE_INTERVAL = "update_interval";
    public static final String UPDATE_LAST_CHECK = "update_last_check";
    public static final String UPDATE_NOTIFIED_VERSION = "update_notified_version";
    public static final String UPDATE_INTENT_TOKEN = "update_intent_token";
    public static final String HINT_HOME = "hint_home";
    public static final String CASH_ENABLED = "cash_enabled";
    public static final String HOME_LAYOUT = "home_layout";
    public static final String HOME_WIDGETS = "home_widgets";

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
        boolean supported = Money.isSupported(code);
        Db.get(c).put(CURRENCY, supported ? code : "EUR");
        // An explicit supported choice supersedes a pending migration notice.
        if (supported) {
            clearCurrencyNotice(c);
        }
    }

    /** A retired currency code waiting to be disclosed after startup. */
    public static String currencyNotice(Context c) {
        return Db.get(c).get(CURRENCY_NOTICE, "");
    }

    public static void setCurrencyNotice(Context c, String code) {
        if (code != null && !code.isEmpty()) {
            Db.get(c).put(CURRENCY_NOTICE, code);
        }
    }

    public static void clearCurrencyNotice(Context c) {
        Db.get(c).put(CURRENCY_NOTICE, "");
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
        return Db.get(c).get(INCOME_MODE, "fixed");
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

    public static String lastMonth(Context c) {
        return Db.get(c).get(LAST_MONTH, "");
    }

    public static void setLastMonth(Context c, String key) {
        Db.get(c).put(LAST_MONTH, key);
    }

    /** Financial month in which the fixed income was written to the ledger. */
    public static String incomeBookedMonth(Context c) {
        return Db.get(c).get(INCOME_BOOKED_MONTH, "");
    }

    public static void setIncomeBookedMonth(Context c, String key) {
        Db.get(c).put(INCOME_BOOKED_MONTH, key == null ? "" : key);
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

    /** daily, weekly, monthly or never. Network access is opt-in. */
    public static String updateInterval(Context c) {
        return Db.get(c).get(UPDATE_INTERVAL, "never");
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

    /** The release tag already announced, so an interval check does not repeat it. */
    public static String updateNotifiedVersion(Context c) {
        return Db.get(c).get(UPDATE_NOTIFIED_VERSION, "");
    }

    public static void setUpdateNotifiedVersion(Context c, String tag) {
        Db.get(c).put(UPDATE_NOTIFIED_VERSION, tag == null ? "" : tag);
    }

    /** One-time token so only our own notification can open the update flow. */
    public static String updateIntentToken(Context c) {
        return Db.get(c).get(UPDATE_INTENT_TOKEN, "");
    }

    public static void setUpdateIntentToken(Context c, String token) {
        Db.get(c).put(UPDATE_INTENT_TOKEN, token == null ? "" : token);
    }

    public static boolean hintHome(Context c) {
        return Db.get(c).getBool(HINT_HOME, false);
    }

    public static void setHintHome(Context c, boolean value) {
        Db.get(c).putBool(HINT_HOME, value);
    }

    public static boolean cashEnabled(Context c) {
        return Db.get(c).getBool(CASH_ENABLED, true);
    }

    public static void setCashEnabled(Context c, boolean value) {
        Db.get(c).putBool(CASH_ENABLED, value);
    }

    /** ledger, cards, focus or custom. */
    public static String homeLayout(Context c) {
        return HomeLayout.fromKey(Db.get(c).get(HOME_LAYOUT,
                HomeLayout.LEDGER.key)).key;
    }

    public static void setHomeLayout(Context c, String value) {
        Db.get(c).put(HOME_LAYOUT, HomeLayout.fromKey(value).key);
    }

    /** Ordered widget keys in key:enabled form; empty means all defaults. */
    public static String homeWidgets(Context c) {
        return Db.get(c).get(HOME_WIDGETS, "");
    }

    public static void setHomeWidgets(Context c, String value) {
        Db.get(c).put(HOME_WIDGETS, value == null ? "" : value);
    }

    public static boolean remindDaily(Context c) {
        return Db.get(c).getBool(REMIND_DAILY, false);
    }

    public static void setRemindDaily(Context c, boolean value) {
        Db.get(c).putBool(REMIND_DAILY, value);
    }
}
