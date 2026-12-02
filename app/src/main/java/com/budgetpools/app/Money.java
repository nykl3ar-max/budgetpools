package com.budgetpools.app;

import android.content.Context;
import android.content.res.Configuration;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/** Amount parsing and formatting for the selected currency and language. */
public class Money {

    /** Euro, Zloty, Pound and US dollar only. */
    public static final String[] CODES = {"EUR", "PLN", "GBP", "USD"};

    private static String code = "EUR";
    private static Locale locale = Locale.US;

    public static void configure(Context c) {
        String selected = Prefs.currency(c);
        code = isSupported(selected) ? selected : "EUR";
        if (!code.equals(selected)) {
            // An older install may still store a currency this build no longer
            // offers. Fall back to Euro once and leave a notice; stored amounts
            // are not converted and must not silently change meaning.
            Prefs.setCurrency(c, code);
            Prefs.setCurrencyNotice(c, selected);
        }
        Configuration cfg = c.getResources().getConfiguration();
        locale = cfg.getLocales().get(0);
        if (locale == null) {
            locale = Locale.getDefault();
        }
    }

    public static boolean isSupported(String currencyCode) {
        for (String supported : CODES) {
            if (supported.equals(currencyCode)) {
                return true;
            }
        }
        return false;
    }

    public static String code() {
        return code;
    }

    public static String symbol(String currencyCode) {
        if ("EUR".equals(currencyCode)) {
            return "\u20AC";
        }
        if ("PLN".equals(currencyCode)) {
            return "z\u0142";
        }
        if ("GBP".equals(currencyCode)) {
            return "\u00A3";
        }
        if ("USD".equals(currencyCode)) {
            return "$";
        }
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
        // German and Polish locales render PLN as the code; show the symbol
        // used in the picker instead, without changing the locale's placement.
        String currencySymbol = symbol(code);
        if (nf instanceof DecimalFormat) {
            DecimalFormat df = (DecimalFormat) nf;
            DecimalFormatSymbols symbols = df.getDecimalFormatSymbols();
            symbols.setCurrencySymbol(currencySymbol);
            df.setDecimalFormatSymbols(symbols);
        }
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return spaceAlphabeticSymbol(nf.format(cents / 100.0d), currencySymbol);
    }

    /**
     * An alphabetic symbol such as zł needs a separator when the locale places
     * it before the amount. Keep a leading sign outside that check so English
     * renders -zł1,234.56 as -zł 1,234.56.
     */
    static String spaceAlphabeticSymbol(String formatted, String currencySymbol) {
        if (formatted == null || currencySymbol == null || currencySymbol.isEmpty()
                || !Character.isLetter(currencySymbol.charAt(currencySymbol.length() - 1))) {
            return formatted;
        }
        int start = formatted.startsWith("-") || formatted.startsWith("+") ? 1 : 0;
        if (!formatted.startsWith(currencySymbol, start)) {
            return formatted;
        }
        int next = start + currencySymbol.length();
        if (next >= formatted.length()
                || formatted.charAt(next) == ' ' || formatted.charAt(next) == '\u00A0') {
            return formatted;
        }
        return formatted.substring(0, next) + "\u00A0" + formatted.substring(next);
    }

    public static String signed(long cents, boolean incoming) {
        return (incoming ? "+" : "-") + format(Math.abs(cents));
    }

    /**
     * Parses 1.234,56, 1,234.56, 1234.56 and plain integers. A separator before
     * exactly two digits is decimal; three-digit groups are thousands. More than
     * two decimal places, signs, 0,123 and inconsistent groups are invalid.
     */
    public static long parse(String input) {
        if (input == null) {
            throw new NumberFormatException("empty");
        }
        String raw = input.trim().replace('\u00A0', ' ').replace(" ", "");
        if (raw.isEmpty() || raw.charAt(0) == '-' || raw.charAt(0) == '+') {
            throw new NumberFormatException("sign or empty");
        }
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (!((ch >= '0' && ch <= '9') || ch == ',' || ch == '.')) {
                throw new NumberFormatException("not numeric");
            }
        }
        int lastComma = raw.lastIndexOf(',');
        int lastDot = raw.lastIndexOf('.');
        int sep = Math.max(lastComma, lastDot);
        String whole = raw;
        String frac = "";
        if (sep >= 0) {
            String after = raw.substring(sep + 1);
            if (after.length() <= 2) {
                whole = raw.substring(0, sep);
                frac = after;
            } else if (after.length() == 3) {
                // Three digits are a thousands group (1.234, 1.234.567); the
                // grouping validation below rejects 0,123 and inconsistent rows.
                whole = raw;
            } else {
                throw new NumberFormatException("invalid grouping");
            }
        }
        // Thousands grouping may use either separator, but must be consistent
        // and every group after the first has exactly three digits.
        String wholeDigits = whole.replace(",", "").replace(".", "");
        if (wholeDigits.isEmpty() || !wholeDigits.matches("\\d+")) {
            throw new NumberFormatException("invalid number");
        }
        if (whole.length() != wholeDigits.length()) {
            char groupSep = whole.indexOf(',') >= 0 ? ',' : '.';
            String[] groups = whole.split(groupSep == '.' ? "\\." : ",", -1);
            if (groups.length < 2 || groups[0].isEmpty() || groups[0].length() > 3
                    || "0".equals(groups[0])) {
                throw new NumberFormatException("invalid grouping");
            }
            for (int i = 1; i < groups.length; i++) {
                if (groups[i].length() != 3) {
                    throw new NumberFormatException("invalid grouping");
                }
            }
        }
        if (wholeDigits.length() > 8) {
            throw new NumberFormatException("too large");
        }
        StringBuilder fracDigits = new StringBuilder();
        for (int i = 0; i < frac.length(); i++) {
            char ch = frac.charAt(i);
            if (ch >= '0' && ch <= '9') {
                fracDigits.append(ch);
            }
        }
        if (fracDigits.length() > 2) {
            throw new NumberFormatException("too many decimals");
        }
        while (fracDigits.length() < 2) {
            fracDigits.append('0');
        }
        long cents = Long.parseLong(wholeDigits) * 100L + Long.parseLong(fracDigits.toString());
        if (cents > 9999999999L) {
            throw new NumberFormatException("too large");
        }
        return cents;
    }

    public static String plain(long cents) {
        NumberFormat nf = NumberFormat.getNumberInstance(locale);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(cents / 100.0d);
    }
}
