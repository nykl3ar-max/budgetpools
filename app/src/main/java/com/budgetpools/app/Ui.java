package com.budgetpools.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small design system: flat surfaces, one accent colour per element, no gradients. */
public class Ui {

    public static boolean dark;
    public static Pal pal = Pal.LIGHT;

    /** Muted accent colours that stay readable on light and dark surfaces. */
    public static final int[] POOL_COLORS = {
            0xFF4C6FFF, 0xFF2E7D6B, 0xFF7A5AF8, 0xFFB45309, 0xFF0E7490, 0xFF7C6A00,
            0xFFB4436C, 0xFF3F5C7A, 0xFF5B6B2F, 0xFF6B4E9E, 0xFF1F6F8B, 0xFF8A5A44
    };

    public static class Pal {
        public final int bg;
        public final int surface;
        public final int surfaceAlt;
        public final int text;
        public final int muted;
        public final int divider;
        public final int accent;
        public final int onAccent;
        public final int warn;
        public final int danger;
        public final int good;
        public final int exact;

        Pal(int bg, int surface, int surfaceAlt, int text, int muted, int divider,
            int accent, int onAccent, int good, int warn, int exact, int danger) {
            this.bg = bg;
            this.surface = surface;
            this.surfaceAlt = surfaceAlt;
            this.text = text;
            this.muted = muted;
            this.divider = divider;
            this.accent = accent;
            this.onAccent = onAccent;
            this.good = good;
            this.warn = warn;
            this.exact = exact;
            this.danger = danger;
        }

        static final Pal LIGHT = new Pal(
                0xFFF5F7FA, 0xFFFFFFFF, 0xFFEDF1F6, 0xFF11151B, 0xFF667085, 0xFFE1E6EE,
                0xFF0B7FA8, 0xFFFFFFFF, 0xFF1E9E57, 0xFFB45309, 0xFF0284C7, 0xFFDC2626);

        /** Deep slate background, anthracite cards, amber and blue traffic light. */
        static final Pal DARK = new Pal(
                0xFF0D0F12, 0xFF161A20, 0xFF1E242D, 0xFFF3F5F8, 0xFF949EAE, 0xFF262C36,
                0xFF38BDF8, 0xFF08131B, 0xFF2ECC71, 0xFFF59E0B, 0xFF38BDF8, 0xFFEF4444);
    }

    public static void init(boolean isDark) {
        dark = isDark;
        pal = isDark ? Pal.DARK : Pal.LIGHT;
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable shape(Context c, int fill, float radiusDp, Integer strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeColor != null) {
            g.setStroke(dp(c, 1), strokeColor);
        }
        return g;
    }

    public static GradientDrawable circle(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    private static Drawable pressable(Context c, int fill, float radiusDp, Integer strokeColor) {
        return new RippleDrawable(ColorStateList.valueOf(0x22808080),
                shape(c, fill, radiusDp, strokeColor), null);
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0f, 1.12f);
        return t;
    }

    public static TextView heading(Context c, String s, float sp) {
        TextView t = text(c, s, sp, pal.text, true);
        t.setLetterSpacing(-0.01f);
        return t;
    }

    public static TextView muted(Context c, String s, float sp) {
        return text(c, s, sp, pal.muted, false);
    }

    public static TextView sectionLabel(Context c, String s) {
        TextView t = text(c, s, 12, pal.muted, true);
        t.setLetterSpacing(0.08f);
        t.setAllCaps(true);
        return t;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        l.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        l.setBackground(shape(c, pal.surface, 16, pal.divider));
        return l;
    }

    /** Press feedback: the element dips slightly and springs back. */
    public static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, android.view.MotionEvent event) {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.96f).scaleY(0.96f)
                            .setDuration(90).start();
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                        || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f)
                            .setDuration(140).start();
                }
                return false;
            }
        });
    }

    /** Fades and lifts a freshly built screen into place. */
    public static void animateIn(View v, int direction) {
        Context c = v.getContext();
        v.setAlpha(0f);
        v.setTranslationY(dp(c, 16));
        v.setTranslationX(dp(c, 18) * direction);
        v.animate().alpha(1f).translationY(0f).translationX(0f)
                .setDuration(280)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    /** Progress track that fills smoothly when the step changes. */
    public static View stepBarAnimated(Context c, int step, int total) {
        final LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(shape(c, pal.surfaceAlt, 4, null));
        final float width = Math.max(1f, 1000f * (step + 1) / (float) total);
        final View fill = new View(c);
        fill.setBackground(shape(c, pal.accent, 4, null));
        final LinearLayout.LayoutParams fillParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        track.addView(fill, fillParams);
        final View rest = new View(c);
        final LinearLayout.LayoutParams restParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 999f);
        track.addView(rest, restParams);
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0f, width);
        animator.setDuration(420);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator animation) {
                float value = (Float) animation.getAnimatedValue();
                fillParams.weight = value;
                restParams.weight = Math.max(1f, 1000f - value);
                fill.setLayoutParams(fillParams);
                rest.setLayoutParams(restParams);
            }
        });
        animator.start();
        track.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 6)));
        return track;
    }

    /** Thin progress track for the setup wizard. */
    public static View stepBar(Context c, int step, int total) {
        LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(shape(c, pal.surfaceAlt, 4, null));
        int width = Math.max(1, Math.round(1000 * (step + 1) / (float) total));
        View fill = new View(c);
        fill.setBackground(shape(c, pal.accent, 4, null));
        track.addView(fill, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, width));
        View rest = new View(c);
        track.addView(rest, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1000 - width));
        track.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 6)));
        return track;
    }

    public static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    public static LinearLayout.LayoutParams lpWeight(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static View hline(Context c) {
        View v = new View(c);
        v.setBackgroundColor(pal.divider);
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        return v;
    }

    public static View dot(Context c, int color, int sizeDp) {
        View v = new View(c);
        v.setBackground(circle(color));
        v.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    public static TextView buttonPrimary(Context c, String label, View.OnClickListener l) {
        TextView t = text(c, label, 15, pal.onAccent, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        t.setBackground(pressable(c, pal.accent, 10, null));
        t.setOnClickListener(l);
        t.setClickable(true);
        press(t);
        return t;
    }

    public static TextView buttonSecondary(Context c, String label, View.OnClickListener l) {
        TextView t = text(c, label, 15, pal.text, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        t.setBackground(pressable(c, 0x00000000, 10, pal.divider));
        t.setOnClickListener(l);
        t.setClickable(true);
        press(t);
        return t;
    }

    public static TextView link(Context c, String label, int color, View.OnClickListener l) {
        TextView t = text(c, label, 13, color, true);
        t.setPadding(dp(c, 5), dp(c, 5), dp(c, 5), dp(c, 5));
        t.setOnClickListener(l);
        t.setClickable(true);
        return t;
    }

    public static TextView chip(Context c, String label, boolean active, View.OnClickListener l) {
        TextView t = text(c, label, 13, active ? pal.onAccent : pal.text, active);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 7), dp(c, 12), dp(c, 7));
        t.setBackground(pressable(c, active ? pal.accent : pal.surfaceAlt, 16, null));
        t.setOnClickListener(l);
        t.setClickable(true);
        press(t);
        return t;
    }

    public static int statusColor(long balance, long budget, int base) {
        if (balance <= 0) {
            return pal.danger;
        }
        if (budget > 0 && balance * 100.0d / budget <= 20.0d) {
            return pal.warn;
        }
        return base;
    }

    public static float fraction(long balance, long budget) {
        if (budget <= 0) {
            return 0f;
        }
        float f = (float) (balance / (double) budget);
        if (f < 0f) {
            return 0f;
        }
        return Math.min(1f, f);
    }

    public static String percent(long balance, long budget) {
        if (budget <= 0) {
            return "0%";
        }
        long pct = Math.round(balance * 100.0d / budget);
        if (pct < 0) {
            pct = 0;
        }
        return pct + "%";
    }

    public static View progress(Context c, long balance, long budget, int baseColor) {
        Bar bar = new Bar(c);
        bar.set(fraction(balance, budget), statusColor(balance, budget, baseColor), pal.divider);
        LinearLayout.LayoutParams params = lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 7));
        bar.setLayoutParams(params);
        return bar;
    }

    /** Amount text with tabular figures so columns line up. */
    public static TextView amount(Context c, String text, float sp, int color, boolean bold) {
        TextView t = text(c, text, sp, color, bold);
        t.setFontFeatureSettings("tnum");
        return t;
    }

    /** Card whose border carries the element colour. */
    public static LinearLayout cardTinted(Context c, int borderColor) {
        LinearLayout l = column(c);
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        l.setBackground(shape(c, pal.surface, 16, (borderColor & 0x00FFFFFF) | 0x55000000));
        return l;
    }

    /** Small tinted status label, for example "Low" or "Empty". */
    public static TextView pill(Context c, String label, int color) {
        TextView t = text(c, label, 11, color, true);
        t.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        t.setBackground(shape(c, (color & 0x00FFFFFF) | 0x22000000, 9, null));
        return t;
    }

    /** Returns 0 when the budget is unknown, otherwise the status string. */
    public static int statusRes(long balance, long budget) {
        if (budget <= 0) {
            return 0;
        }
        if (balance <= 0) {
            return R.string.status_empty;
        }
        if (balance * 100.0d / budget <= 20.0d) {
            return R.string.status_low;
        }
        return R.string.status_ok;
    }

    /** Share of the budget that is already spent, clamped to 0..1. */
    public static float spentFraction(long balance, long budget) {
        if (budget <= 0) {
            return 0f;
        }
        double spent = 1.0d - balance / (double) budget;
        if (spent < 0) {
            return 0f;
        }
        return spent > 1.0d ? 1f : (float) spent;
    }

    public static String spentPercent(long balance, long budget) {
        if (budget <= 0) {
            return "0%";
        }
        long pct = Math.round((1.0d - balance / (double) budget) * 100.0d);
        if (pct < 0) {
            pct = 0;
        }
        return pct + " %";
    }

    /**
     * Traffic light on the remaining amount: red only when the pool is really
     * over budget, positive when it lands exactly on zero.
     */
    public static int spentColor(long balance, long budget) {
        if (budget <= 0) {
            return pal.muted;
        }
        if (balance < 0) {
            return pal.danger;
        }
        if (balance == 0) {
            return pal.exact;
        }
        if (balance * 100.0d / budget <= 30.0d) {
            return pal.warn;
        }
        return pal.good;
    }

    public static int spentStatusRes(long balance, long budget) {
        if (budget <= 0) {
            return 0;
        }
        if (balance < 0) {
            return R.string.status_over;
        }
        if (balance == 0) {
            return R.string.status_exact;
        }
        if (balance * 100.0d / budget <= 30.0d) {
            return R.string.status_watch;
        }
        return R.string.status_ok;
    }

    /** Small filled action button for the pool cards. */
    public static TextView buttonSmall(Context c, String label, int fill, View.OnClickListener l) {
        TextView t = text(c, label, 12, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        t.setBackground(pressable(c, fill, 8, null));
        t.setOnClickListener(l);
        t.setClickable(true);
        return t;
    }

    /** Bar that grows with the spent share and uses the status colour. */
    public static View progressSpent(Context c, long balance, long budget) {
        Bar bar = new Bar(c);
        bar.set(spentFraction(balance, budget), spentColor(balance, budget), pal.divider);
        LinearLayout.LayoutParams params = lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 8));
        bar.setLayoutParams(params);
        return bar;
    }

    /** Small label and value pair used for headline figures. */
    public static View stat(Context c, String label, String value, int valueColor) {
        LinearLayout col = column(c);
        col.addView(text(c, label, 11, pal.muted, false));
        TextView v = amount(c, value, 15, valueColor, true);
        v.setPadding(0, dp(c, 3), 0, 0);
        col.addView(v);
        return col;
    }
}
