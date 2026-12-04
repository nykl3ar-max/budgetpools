package com.budgetpools.app;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

/**
 * Calm finance UI: neutral surfaces, one blue accent for primary actions and
 * selection, status colours only for status, and tabular figures. Every screen
 * reads its colours from here.
 */
public class Theme {

    public static boolean dark = true;

    public static int bg;
    public static int surface;
    public static int raised;
    public static int line;
    public static int lineSoft;
    public static int text;
    public static int muted;
    public static int faint;
    /** Accent for links, icons and the active tab; readable on the background. */
    public static int action;
    public static int onAction;
    public static int accent;
    public static int onAccent;
    public static int good;
    public static int warn;
    public static int danger;
    public static int exact;

    /** Soft, consistent surfaces; one accent carries actions and selection. */
    public static final float RADIUS_CARD = 12f;
    public static final float RADIUS_CONTROL = 10f;
    public static final float RADIUS_CHIP = 8f;

    /**
     * One type scale for the whole app: seven steps, no half sizes.
     * 11 label · 12 meta · 14 control · 16 body · 20 heading · 28 title · 40 figure
     */
    public static final float T_LABEL = 11f;
    public static final float T_META = 12f;
    public static final float T_CONTROL = 14f;
    public static final float T_BODY = 16f;
    public static final float T_HEADING = 20f;
    public static final float T_TITLE = 28f;
    public static final float T_FIGURE = 40f;

    /** Muted ledger colours: slate, sage, clay, stone, ash and ocean. */
    public static final int[] POOL_COLORS_DARK = {
            0xFFA9B1B9, 0xFF8FAF9D, 0xFFB7A6A2, 0xFF8C9DAA, 0xFFA8A49D, 0xFF7F9FA5
    };
    public static final int[] POOL_COLORS_LIGHT = {
            0xFF5A6672, 0xFF4A6D56, 0xFF7C5D59, 0xFF4F6070, 0xFF625F58, 0xFF4B6C70
    };

    public static void init(boolean isDark) {
        dark = isDark;
        if (dark) {
            bg = 0xFF0B0D12;
            surface = 0xFF15181D;
            raised = 0xFF1E232B;
            line = 0x24FFFFFF;
            lineSoft = 0x12FFFFFF;
            text = 0xFFF4F6F9;
            muted = 0xFFA7AFBA;
            faint = 0xFF7C8794;
            good = 0xFF45C08A;
            warn = 0xFFE0A34A;
            danger = 0xFFE06C67;
            exact = 0xFF6FA8FF;
            // Fill is darker than the readable accent so white labels keep AA.
            accent = 0xFF3B66E0;
            onAccent = 0xFFFFFFFF;
        } else {
            bg = 0xFFF4F6F9;
            surface = 0xFFFFFFFF;
            raised = 0xFFEDF1F6;
            line = 0x2410141A;
            lineSoft = 0x1210141A;
            text = 0xFF10141A;
            muted = 0xFF5B6472;
            faint = 0xFF646D7A;
            good = 0xFF0C6B41;
            warn = 0xFF8A5A0F;
            danger = 0xFFB83A3A;
            exact = 0xFF1F6FB2;
            accent = 0xFF2F5FD0;
            onAccent = 0xFFFFFFFF;
        }
        // Links and active labels need a lighter blue on the dark background;
        // filled buttons and chips use the stronger accent above.
        action = dark ? 0xFF8FB3FF : accent;
        onAction = onAccent;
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

    public static int alpha(int color, float fraction) {
        int a = Math.max(0, Math.min(255, Math.round(255 * fraction)));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    /** Dark ink on light actions, paper white on dark actions. */
    public static int readableOn(int color) {
        double r = channel((color >> 16) & 0xFF);
        double g = channel((color >> 8) & 0xFF);
        double b = channel(color & 0xFF);
        double luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return luminance > 0.44 ? 0xFF101214 : 0xFFFFFFFF;
    }

    private static double channel(int value) {
        double c = value / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static long spent(long balance, long budget) {
        return Math.max(0L, budget - balance);
    }

    /**
     * Share of the budget already spent. The single source for that number:
     * rounded, at least 1 % as soon as something is spent, and not capped, so
     * an overdrawn pool reads above 100.
     */
    public static int percent(long balance, long budget) {
        if (budget <= 0) {
            return 0;
        }
        long spent = budget - balance;
        if (spent <= 0) {
            return 0;
        }
        long pct = (spent * 100L + budget / 2) / budget;
        if (pct == 0) {
            pct = 1;
        }
        return (int) Math.min(999L, pct);
    }

    /** Quiet green below 75 %, muted clay from 75 %, red from 90 % or overdrawn. */
    public static int usageColor(long balance, long budget, int base) {
        if (budget > 0) {
            long spent = budget - balance;
            if (spent > 0) {
                long pct = spent * 100L / budget;
                if (balance < 0 || pct >= 90) {
                    return danger;
                }
                if (pct >= 75) {
                    return warn;
                }
            }
        }
        return base;
    }

    public static int spentColor(long balance, long budget) {
        if (balance < 0) {
            return danger;
        }
        return text;
    }

}
