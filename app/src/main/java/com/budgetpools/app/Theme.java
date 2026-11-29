package com.budgetpools.app;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

/** Single source of colour, type and spacing for the 2.0 interface. */
public class Theme {

    public static boolean dark = true;

    public static int bg;
    public static int surface;
    public static int raised;
    public static int line;
    public static int text;
    public static int muted;
    public static int faint;
    public static int accent;
    public static int onAccent;
    public static int good;
    public static int warn;
    public static int danger;
    public static int exact;

    /** Six rich pool colours; the accent stays reserved for actions. */
    public static final int[] POOL_COLORS_DARK = {
            0xFF4F8EF7, 0xFF34D399, 0xFFFBBF24, 0xFFFC8181, 0xFFA78BFA, 0xFF38BDF8
    };
    public static final int[] POOL_COLORS_LIGHT = {
            0xFF3B70E0, 0xFF10925E, 0xFFD97706, 0xFFE53E3E, 0xFF7C3AED, 0xFF0369A1
    };

    private static final int[] ACCENTS_DARK = {0xFF4F8EF7, 0xFF2DD4BF, 0xFF9F7AEA, 0xFFF472B6};
    private static final int[] ACCENTS_LIGHT = {0xFF3358C4, 0xFF0E7490, 0xFF7C3AED, 0xFFDB2777};

    public static void init(boolean isDark, int accentIndex) {
        dark = isDark;
        if (dark) {
            bg = 0xFF000000;
            surface = 0xFF101013;
            raised = 0xFF1A1A1F;
            line = 0xFF222228;
            text = 0xFFF5F5F7;
            muted = 0xFF8E8E95;
            faint = 0xFF5A5A62;
            good = 0xFF4ADE80;
            warn = 0xFFFBBF24;
            danger = 0xFFF87171;
            exact = 0xFF38BDF8;
            onAccent = 0xFFFFFFFF;
        } else {
            bg = 0xFFFFFFFF;
            surface = 0xFFF5F5F7;
            raised = 0xFFEAECEF;
            line = 0xFFE0E2E7;
            text = 0xFF111114;
            muted = 0xFF63636B;
            faint = 0xFF9A9AA3;
            good = 0xFF138A4B;
            warn = 0xFFB45309;
            danger = 0xFFD92D20;
            exact = 0xFF0369A1;
            onAccent = 0xFFFFFFFF;
        }
        accent = accentAt(accentIndex, dark);
        onAccent = dark ? 0xFF0B0D0F : 0xFFFFFFFF;
    }

    public static void accentAt(int index) {
        accent = accentAt(index, dark);
    }

    public static int accentAt(int index, boolean isDark) {
        int[] palette = isDark ? ACCENTS_DARK : ACCENTS_LIGHT;
        int i = Math.max(0, Math.min(palette.length - 1, index));
        return palette[i];
    }

    public static int poolColors(int index) {
        int[] palette = dark ? POOL_COLORS_DARK : POOL_COLORS_LIGHT;
        int i = Math.abs(index) % palette.length;
        return palette[i];
    }

    public static int dp(Context c, float value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                c.getResources().getDisplayMetrics());
    }

    /** Tabular figures keep money columns from jumping around. */
    public static void tabular(TextView view) {
        view.setFontFeatureSettings("tnum");
    }

    public static long spent(long balance, long budget) {
        return Math.max(0L, budget - balance);
    }

    /** 0 to 100, clamped. */
    public static int percent(long balance, long budget) {
        if (budget <= 0) {
            return 0;
        }
        long spent = budget - balance;
        if (spent <= 0) {
            return 0;
        }
        if (spent >= budget) {
            return 100;
        }
        return (int) (spent * 100L / budget);
    }

    public static int spentColor(long balance, long budget) {
        if (balance < 0) {
            return danger;
        }
        if (budget > 0 && balance == 0) {
            return exact;
        }
        if (budget > 0 && balance * 5 <= budget) {
            return warn;
        }
        return text;
    }

    /** Status text only when attention is useful; zero means "no label". */
    public static int statusRes(long balance, long budget) {
        if (budget <= 0) {
            return 0;
        }
        if (balance < 0) {
            return R.string.status_over;
        }
        if (balance == 0) {
            return R.string.status_exact;
        }
        if (balance * 5 <= budget) {
            return R.string.status_low;
        }
        return 0;
    }
}
