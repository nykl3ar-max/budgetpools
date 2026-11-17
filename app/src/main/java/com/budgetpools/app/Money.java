package com.budgetpools.app;

import android.content.Context;
import android.content.res.Configuration;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/** Amount parsing and formatting for the selected currency and language. */
public class Money {

    public static final String[] CODES = {
            "EUR", "USD", "CHF", "GBP", "JPY", "CAD", "AUD", "SEK", "NOK", "DKK", "PLN", "TRY"
    };

    private static String code = "EUR";
    private static Locale locale = Locale.US;

    public static void configure(Context c) {
        code = Prefs.currency(c);
        Configuration cfg = c.getResources().getConfiguration();
        locale = cfg.getLocales().get(0);
        if (locale == null) {
            locale = Locale.getDefault();
        }
    }

    public static String code() {
        return code;
    }

    public static String symbol(String currencyCode) {
        try {
            return Currency.getInstance(currencyCode).getSymbol(locale);
        } catch (Exception e) {
            return currencyCode;
        }
    }

    public static String format(long cents) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(locale);
        try {
            nf.setCurrency(Currency.getInstance(code));
        } catch (Exception ignored) {
            // Keep the locale default when a currency is unknown to the platform.
        }
        if ("JPY".equals(code)) {
            nf.setMinimumFractionDigits(0);
            nf.setMaximumFractionDigits(0);
        } else {
            nf.setMinimumFractionDigits(2);
            nf.setMaximumFractionDigits(2);
        }
        return nf.format(cents / 100.0d);
    }

    public static String signed(long cents, boolean incoming) {
        return (incoming ? "+" : "-") + format(Math.abs(cents));
    }

    /** Accepts 1.234,56 as well as 1234.56 and plain integers. */
    public static long parse(String input) {
        if (input == null) {
            throw new NumberFormatException("empty");
        }
        String raw = input.trim().replace('\u00A0', ' ').replace(" ", "");
        boolean negative = raw.startsWith("-");
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if ((ch >= '0' && ch <= '9') || ch == ',' || ch == '.') {
                digits.append(ch);
            }
        }
        String value = digits.toString();
        if (value.isEmpty()) {
            throw new NumberFormatException("empty");
        }
        int lastComma = value.lastIndexOf(',');
        int lastDot = value.lastIndexOf('.');
        int sep = Math.max(lastComma, lastDot);
        String whole;
        String frac = "";
        if (sep >= 0 && value.length() - sep - 1 <= 2) {
            whole = value.substring(0, sep);
            frac = value.substring(sep + 1);
        } else {
            whole = value;
        }
        StringBuilder wholeDigits = new StringBuilder();
        for (int i = 0; i < whole.length(); i++) {
            char ch = whole.charAt(i);
            if (ch >= '0' && ch <= '9') {
                wholeDigits.append(ch);
            }
        }
        if (wholeDigits.length() == 0) {
            wholeDigits.append('0');
        }
        StringBuilder fracDigits = new StringBuilder();
        for (int i = 0; i < frac.length() && fracDigits.length() < 2; i++) {
            char ch = frac.charAt(i);
            if (ch >= '0' && ch <= '9') {
                fracDigits.append(ch);
            }
        }
        while (fracDigits.length() < 2) {
            fracDigits.append('0');
        }
        if (wholeDigits.length() > 12) {
            throw new NumberFormatException("too large");
        }
        long cents = Long.parseLong(wholeDigits.toString()) * 100L + Long.parseLong(fracDigits.toString());
        return negative ? -cents : cents;
    }

    public static String plain(long cents) {
        NumberFormat nf = NumberFormat.getNumberInstance(locale);
        nf.setMinimumFractionDigits("JPY".equals(code) ? 0 : 2);
        nf.setMaximumFractionDigits("JPY".equals(code) ? 0 : 2);
        return nf.format(cents / 100.0d);
    }
}
