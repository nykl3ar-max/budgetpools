package com.budgetpools.app;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/**
 * The app's one design system: warm paper, a single petrol accent, serif
 * figures for money and headings, sans for everything you operate. Colours,
 * radii and the two theme modes are the app's identity and live only here.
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
    public static final float RADIUS_CARD = 16f;
    public static final float RADIUS_CONTROL = 12f;
    public static final float RADIUS_CHIP = 8f;

    /**
     * One type scale for the whole app. Money and page titles are set in the
     * platform serif, the rest in the platform sans.
     * 11 label · 12 meta · 13 control · 15 body · 19 heading · 26 title · 38 figure
     */
    public static final float T_LABEL = 11f;
    public static final float T_META = 12f;
    public static final float T_CONTROL = 13f;
    public static final float T_BODY = 15f;
    public static final float T_HEADING = 19f;
    public static final float T_TITLE = 26f;
    public static final float T_FIGURE = 38f;

    private static final Typeface SANS = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface SANS_MEDIUM =
            Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface PLATFORM_SERIF =
            Typeface.create("serif", Typeface.NORMAL);
    /** Lora, bundled so the whole app looks the same on every phone. */
    private static Typeface SERIF = PLATFORM_SERIF;

    /**
     * Loads the bundled serif once. Everything falls back to the platform font
     * if the asset is ever missing, so a broken build still shows its figures.
     */
    public static void loadFonts(Context c) {
        if (SERIF != PLATFORM_SERIF) {
            return;
        }
        try {
            SERIF = Typeface.createFromAsset(c.getAssets(), "lora.ttf");
        } catch (Exception e) {
            SERIF = PLATFORM_SERIF;
        }
    }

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
            bg = 0xFF111210;
            surface = 0xFF1A1C19;
            raised = 0xFF242723;
            line = 0x24FFFFFF;
            lineSoft = 0x12FFFFFF;
            text = 0xFFF3F3EE;
            muted = 0xFFB0B1AA;
            faint = 0xFF85877F;
            good = 0xFF45C08A;
            warn = 0xFFE0A34A;
            danger = 0xFFE06C67;
            exact = 0xFF6FA8FF;
            // Fill is darker than the readable accent so white labels keep AA.
            accent = 0xFF2C637E;
            onAccent = 0xFFFFFFFF;
        } else {
            bg = 0xFFF7F6F2;
            surface = 0xFFFFFFFF;
            raised = 0xFFF0EFEA;
            line = 0x241C1D1A;
            lineSoft = 0x121C1D1A;
            text = 0xFF1C1D1A;
            muted = 0xFF5F615B;
            faint = 0xFF6C6E67;
            good = 0xFF0C6B41;
            warn = 0xFF8A5A0F;
            danger = 0xFFB83A3A;
            exact = 0xFF1F6FB2;
            accent = 0xFF245A78;
            onAccent = 0xFFFFFFFF;
        }
        action = dark ? 0xFF9AC8E3 : accent;
        onAction = onAccent;
    }

    public static Typeface sans() {
        return SANS;
    }

    public static Typeface medium() {
        return SANS_MEDIUM;
    }

    /** The platform serif: headings, money and the wordmark. */
    public static Typeface serif() {
        return SERIF;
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
        return percentOf(spent(balance, budget), budget);
    }

    /** Share of the budget spent, from a real ledger figure. */
    public static int percentOf(long spent, long budget) {
        if (budget <= 0 || spent <= 0) {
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
        return usageColorFor(spent(balance, budget), budget, base);
    }

    public static int usageColorFor(long spent, long budget, int base) {
        if (budget > 0 && spent > 0) {
            long pct = spent * 100L / budget;
            if (pct >= 90) {
                return danger;
            }
            if (pct >= 75) {
                return warn;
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
