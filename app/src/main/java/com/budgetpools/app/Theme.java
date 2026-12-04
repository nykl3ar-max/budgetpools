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
    /** The quiet accent wash behind the one hero card on the start screen. */
    public static int hero;
    public static int heroLine;

    /** Soft, consistent surfaces; one accent carries actions and selection. */
    public static final float RADIUS_CARD = 20f;
    public static final float RADIUS_CONTROL = 14f;
    public static final float RADIUS_CHIP = 10f;
    public static final float RADIUS_SHEET = 24f;

    /**
     * One type scale for the whole app. Money and page titles are set in the
     * platform serif, the rest in the platform sans.
     * 11 label · 12 meta · 13 control · 15 body · 17 section · 19 heading ·
     * 26 title · 40 figure
     */
    public static final float T_LABEL = 11f;
    public static final float T_META = 12f;
    public static final float T_CONTROL = 13f;
    public static final float T_BODY = 15f;
    public static final float T_SECTION = 17f;
    public static final float T_HEADING = 19f;
    public static final float T_TITLE = 26f;
    public static final float T_FIGURE = 40f;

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

    /** Quiet ledger colours: slate, sage, clay, rose, violet and petrol. */
    public static final int[] POOL_COLORS_DARK = {
            0xFF7FA8D9, 0xFF7FB99A, 0xFFD3A878, 0xFFC78D8D, 0xFFA99BD4, 0xFF7DBAC2
    };
    public static final int[] POOL_COLORS_LIGHT = {
            0xFF3E6599, 0xFF3B7A5B, 0xFF97662C, 0xFF9C4F4F, 0xFF6D5AA5, 0xFF39757D
    };

    public static void init(boolean isDark) {
        dark = isDark;
        if (dark) {
            bg = 0xFF0D0E0C;
            surface = 0xFF161815;
            raised = 0xFF21241F;
            line = 0x26FFFFFF;
            lineSoft = 0x12FFFFFF;
            text = 0xFFF3F3EE;
            muted = 0xFFADB0A7;
            faint = 0xFF7D8178;
            good = 0xFF4DC58E;
            warn = 0xFFE4A74F;
            danger = 0xFFE4746C;
            exact = 0xFF77ADF7;
            // Fill is darker than the readable accent so white labels keep AA.
            accent = 0xFF2F6A85;
            onAccent = 0xFFFFFFFF;
            hero = 0xFF181F1F;
        } else {
            bg = 0xFFF6F5F1;
            surface = 0xFFFFFFFF;
            raised = 0xFFEFEEE8;
            line = 0x261C1D1A;
            lineSoft = 0x121C1D1A;
            text = 0xFF1B1C19;
            muted = 0xFF5C5E57;
            faint = 0xFF64665F;
            good = 0xFF0B6A40;
            warn = 0xFF8A5A0F;
            danger = 0xFFB03A37;
            exact = 0xFF1F6FB2;
            accent = 0xFF235A77;
            onAccent = 0xFFFFFFFF;
            hero = 0xFFEDF2F1;
        }
        action = dark ? 0xFFA7D3E9 : accent;
        onAction = onAccent;
        heroLine = alpha(action, dark ? 0.18f : 0.22f);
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

    /** Bold serif for the few figures that must carry the screen. */
    public static Typeface serifBold() {
        return Typeface.create(SERIF, Typeface.BOLD);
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

    /** Blends a translucent accent over an opaque surface, for quiet washes. */
    public static int blend(int base, int over, float fraction) {
        float f = Math.max(0f, Math.min(1f, fraction));
        int r = Math.round(((over >> 16) & 0xFF) * f + ((base >> 16) & 0xFF) * (1f - f));
        int g = Math.round(((over >> 8) & 0xFF) * f + ((base >> 8) & 0xFF) * (1f - f));
        int b = Math.round((over & 0xFF) * f + (base & 0xFF) * (1f - f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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

    /**
     * Share of the budget already spent. The single source for that number:
     * rounded, at least 1 % as soon as something is spent, and not capped, so
     * an overdrawn pool reads above 100.
     */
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

    /** Quiet green below 75 %, amber from 75 %, red from 90 %. */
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
