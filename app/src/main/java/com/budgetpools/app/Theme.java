package com.budgetpools.app;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/** The app's shared color, type, and shape system. */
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
    /** The quiet surface behind the daily-budget hero. */
    public static int hero;

    /** Soft, consistent surfaces; one accent carries actions and selection. */
    public static final float RADIUS_CARD = 16f;
    public static final float RADIUS_CONTROL = 12f;
    public static final float RADIUS_CHIP = 8f;
    public static final float RADIUS_SHEET = 24f;

    /** 11 label · 12 meta · 14 control · 15 body · 16 section · 20 heading ·
     * 22 title · 40 figure. All text uses the platform sans family. */
    public static final float T_LABEL = 11f;
    public static final float T_META = 12f;
    public static final float T_CONTROL = 14f;
    public static final float T_BODY = 15f;
    public static final float T_SECTION = 16f;
    public static final float T_HEADING = 20f;
    public static final float T_TITLE = 22f;
    public static final float T_FIGURE = 40f;

    private static final Typeface SANS = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface SANS_MEDIUM =
            Typeface.create("sans-serif-medium", Typeface.NORMAL);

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
            bg = 0xFF0D0F10;
            surface = 0xFF16191B;
            raised = 0xFF1C2226;
            line = 0x1AFFFFFF;
            lineSoft = 0x12FFFFFF;
            text = 0xFFF3F5F6;
            muted = 0xFFA9B1B6;
            faint = 0xFF77838A;
            good = 0xFF4DC58E;
            warn = 0xFFE4A74F;
            danger = 0xFFE4746C;
            exact = 0xFF77ADF7;
            accent = 0xFF2F6A85;
            onAccent = 0xFFFFFFFF;
            hero = 0xFF1C2226;
        } else {
            bg = 0xFFF4F6F7;
            surface = 0xFFFFFFFF;
            raised = 0xFFEDF1F3;
            line = 0x1A1A252A;
            lineSoft = 0x121A252A;
            text = 0xFF15191B;
            muted = 0xFF56636A;
            faint = 0xFF68747A;
            good = 0xFF0B6A40;
            warn = 0xFF8A5A0F;
            danger = 0xFFB03A37;
            exact = 0xFF1F6FB2;
            accent = 0xFF235A77;
            onAccent = 0xFFFFFFFF;
            hero = 0xFFE7EFF3;
        }
        action = dark ? 0xFFA7D3E9 : accent;
        onAction = onAccent;
    }

    public static Typeface sans() {
        return SANS;
    }

    public static Typeface medium() {
        return SANS_MEDIUM;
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
