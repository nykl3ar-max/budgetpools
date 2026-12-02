package com.budgetpools.app;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

/**
 * Premium finance minimalism: neutral ink and paper, monochrome actions,
 * hairline rules, square controls and tabular figures. Every screen reads its
 * colours from here.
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
    /** Monochrome action colour: paper on dark, ink on light. */
    public static int action;
    public static int onAction;
    public static int good;
    public static int warn;
    public static int danger;
    public static int exact;

    /** Almost-square surfaces keep the interface architectural, not app-like. */
    public static final float RADIUS_CARD = 3f;
    public static final float RADIUS_CONTROL = 2f;
    public static final float RADIUS_CHIP = 2f;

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
            bg = 0xFF0B0C0D;
            surface = 0xFF141517;
            raised = 0xFF1C1E21;
            line = 0x1AFFFFFF;
            lineSoft = 0x0DFFFFFF;
            text = 0xFFF1F3F2;
            muted = 0xFFA0A4A9;
            faint = 0xFF888D93;
            good = 0xFF8FB7A0;
            warn = 0xFFC0927D;
            danger = 0xFFD08B84;
            exact = 0xFF92AFB8;
        } else {
            bg = 0xFFF2F3F1;
            surface = 0xFFFBFCFA;
            raised = 0xFFE7E8E4;
            line = 0x1A17181A;
            lineSoft = 0x0D17181A;
            text = 0xFF16181A;
            muted = 0xFF5C6066;
            faint = 0xFF62676D;
            good = 0xFF2E6A4F;
            warn = 0xFF875845;
            danger = 0xFF9D4C45;
            exact = 0xFF49666D;
        }
        action = text;
        onAction = readableOn(action);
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
