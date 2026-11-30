package com.budgetpools.app;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

/** Single source of colour, type and spacing for the interface. */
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
    public static int onAccent = 0xFFFFFFFF;
    public static int good;
    public static int warn;
    public static int danger;
    public static int exact;

    /** Pool colours are identity marks, not decoration: six quiet tones. */
    public static final int[] POOL_COLORS_DARK = {
            0xFF6C93D6, 0xFF5FAF8C, 0xFFD2A45C, 0xFFCB7F7F, 0xFF9C8CCB, 0xFF6FAEBF
    };
    public static final int[] POOL_COLORS_LIGHT = {
            0xFF3B6BB5, 0xFF2E7D5B, 0xFF9A6B1F, 0xFFA84949, 0xFF6B5AA8, 0xFF2C6C7C
    };

    public static void init(boolean isDark, int accentIndex) {
        dark = isDark;
        if (dark) {
            bg = 0xFF0B0C0D;
            surface = 0xFF141517;
            raised = 0xFF1C1E21;
            line = 0xFF27292D;
            text = 0xFFF3F4F6;
            muted = 0xFF9BA1A9;
            faint = 0xFF696F76;
            good = 0xFF57B981;
            warn = 0xFFD9A04A;
            danger = 0xFFD97171;
            exact = 0xFF6AA6CC;
        } else {
            bg = 0xFFFAFAF8;
            surface = 0xFFFFFFFF;
            raised = 0xFFF1F1EE;
            line = 0xFFE2E2DE;
            text = 0xFF141518;
            muted = 0xFF61656B;
            faint = 0xFF95999F;
            good = 0xFF2F8A5B;
            warn = 0xFF9A6A20;
            danger = 0xFFB34444;
            exact = 0xFF2C6C88;
        }
        accent = accentAt(accentIndex, dark);
        onAccent = 0xFFFFFFFF;
    }

    public static void accentAt(int index) {
        accent = accentAt(index, dark);
    }

    public static int accentAt(int index, boolean isDark) {
        return Tokens.accent(index, isDark);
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
