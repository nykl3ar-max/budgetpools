package com.budgetpools.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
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

/** Small design system: calm surfaces, one accent, tabular amounts. */
public class Ui {

    public static boolean dark;
    public static boolean compact;
    public static int accentIndex;
    public static Pal pal = Pal.light();

    /** Muted palette for charts only; pool cards stay neutral. */
    public static final int[] POOL_COLORS = {
            0xFF5B8CFF, 0xFF2FB5A0, 0xFF8A94A6, 0xFFC05C86, 0xFF7A8B3F, 0xFF4C7E9E,
            0xFFA8783F, 0xFF6E5AA8
    };

    public static class Pal {
        public final int bg;
        public final int surface;
        public final int surfaceAlt;
        public final int line;
        public final int text;
        public final int muted;
        public final int faint;
        public final int accent;
        public final int onAccent;
        public final int good;
        public final int warn;
        public final int exact;
        public final int danger;

        Pal(int bg, int surface, int surfaceAlt, int line, int text, int muted, int faint,
            int accent, int onAccent, int good, int warn, int exact, int danger) {
            this.bg = bg;
            this.surface = surface;
            this.surfaceAlt = surfaceAlt;
            this.line = line;
            this.divider = line;
            this.text = text;
            this.muted = muted;
            this.faint = faint;
            this.accent = accent;
            this.onAccent = onAccent;
            this.good = good;
            this.warn = warn;
            this.exact = exact;
            this.danger = danger;
        }

        /** Kept for older call sites. */
        public final int divider;

        static Pal dark() {
            return new Pal(Tokens.D_BG, Tokens.D_CARD, Tokens.D_RAISED, Tokens.D_LINE,
                    Tokens.D_TEXT, Tokens.D_MUTED, Tokens.D_FAINT,
                    Tokens.accent(accentIndex, true), 0xFFFFFFFF,
                    Tokens.GOOD, Tokens.WARN, Tokens.EXACT, Tokens.DANGER);
        }

        static Pal light() {
            return new Pal(Tokens.L_BG, Tokens.L_CARD, Tokens.L_RAISED, Tokens.L_LINE,
                    Tokens.L_TEXT, Tokens.L_MUTED, Tokens.L_FAINT,
                    Tokens.accent(accentIndex, false), 0xFFFFFFFF,
                    Tokens.GOOD_LIGHT, Tokens.WARN_LIGHT, Tokens.EXACT_LIGHT, Tokens.DANGER_LIGHT);
        }
    }

    public static void init(boolean isDark) {
        dark = isDark;
        pal = isDark ? Pal.dark() : Pal.light();
    }

    public static void applyAccent(int index) {
        accentIndex = index;
        pal = dark ? Pal.dark() : Pal.light();
    }

    public static void applyDensity(boolean isCompact) {
        compact = isCompact;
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
        int ripple = dark ? 0x1FFFFFFF : 0x14000000;
        return new RippleDrawable(ColorStateList.valueOf(ripple),
                shape(c, fill, radiusDp, strokeColor), null);
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0f, 1.15f);
        return t;
    }

    public static TextView heading(Context c, String s, float sp) {
        TextView t = text(c, s, sp, pal.text, true);
        t.setLetterSpacing(-0.015f);
        return t;
    }

    public static TextView muted(Context c, String s, float sp) {
        return text(c, s, sp, pal.muted, false);
    }

    /** Quiet section caption, normal case. */
    public static TextView sectionLabel(Context c, String s) {
        TextView t = text(c, s, 12, pal.faint, true);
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
        int pad = compact ? 12 : 16;
        l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad));
        l.setBackground(shape(c, pal.surface, 14, pal.line));
        return l;
    }

    public static void press(View v) {
        Motion.press(v);
    }

    public static void animateIn(View v, int direction) {
        Motion.slideIn(v, direction);
    }

    public static View stepBarAnimated(Context c, int step, int total) {
        final LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(shape(c, pal.surfaceAlt, 3, null));
        final float width = Math.max(1f, 1000f * (step + 1) / (float) total);
        final View fill = new View(c);
        fill.setBackground(shape(c, pal.accent, 3, null));
        final LinearLayout.LayoutParams fillParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        track.addView(fill, fillParams);
        final View rest = new View(c);
        final LinearLayout.LayoutParams restParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 999f);
        track.addView(rest, restParams);
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0f, width);
        animator.setDuration(Motion.duration(c, 420));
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
        track.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 4)));
        return track;
    }

    public static View stepBar(Context c, int step, int total) {
        return stepBarAnimated(c, step, total);
    }

    /** Four short segments read faster than one long bar. */
    public static View stepSegments(Context c, int step, int total) {
        LinearLayout row = row(c);
        for (int i = 0; i < total; i++) {
            View segment = new View(c);
            segment.setBackground(shape(c, i <= step ? pal.accent : pal.surfaceAlt, 2, null));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(c, 4), 1f);
            params.rightMargin = i == total - 1 ? 0 : dp(c, 6);
            row.addView(segment, params);
        }
        row.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 4)));
        return row;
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
        v.setBackgroundColor(pal.line);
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
        t.setPadding(dp(c, 18), dp(c, 13), dp(c, 18), dp(c, 13));
        t.setMinHeight(dp(c, 48));
        t.setBackground(pressable(c, pal.accent, 12, null));
        t.setOnClickListener(l);
        t.setClickable(true);
        press(t);
        return t;
    }

    public static TextView buttonSecondary(Context c, String label, View.OnClickListener l) {
        TextView t = text(c, label, 15, pal.text, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 13), dp(c, 18), dp(c, 13));
        t.setMinHeight(dp(c, 48));
        t.setBackground(pressable(c, pal.surfaceAlt, 12, pal.line));
        t.setOnClickListener(l);
        t.setClickable(true);
        press(t);
        return t;
    }

    public static TextView link(Context c, String label, int color, View.OnClickListener l) {
        TextView t = text(c, label, 13, color, true);
        t.setPadding(dp(c, 5), dp(c, 6), dp(c, 5), dp(c, 6));
        t.setOnClickListener(l);
        t.setClickable(true);
        return t;
    }

    public static TextView chip(Context c, String label, boolean active, View.OnClickListener l) {
        TextView t = text(c, label, 13, active ? pal.onAccent : pal.text, active);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setMinHeight(dp(c, 36));
        t.setBackground(pressable(c, active ? pal.accent : pal.surfaceAlt, 18, null));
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
        bar.set(fraction(balance, budget), statusColor(balance, budget, baseColor), pal.line);
        bar.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 6)));
        return bar;
    }

    public static TextView amount(Context c, String text, float sp, int color, boolean bold) {
        TextView t = text(c, text, sp, color, bold);
        t.setFontFeatureSettings("tnum");
        return t;
    }

    /** Kept for older call sites: pool cards are neutral now. */
    public static LinearLayout cardTinted(Context c, int borderColor) {
        return card(c);
    }

    public static TextView pill(Context c, String label, int color) {
        TextView t = text(c, label, 11, color, true);
        t.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        t.setBackground(shape(c, pal.surfaceAlt, 8, null));
        return t;
    }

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

    public static TextView buttonSmall(Context c, String label, int fill, View.OnClickListener l) {
        TextView t = text(c, label, 12, pal.text, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 12), dp(c, 7), dp(c, 12), dp(c, 7));
        t.setBackground(pressable(c, pal.surfaceAlt, 9, pal.line));
        t.setOnClickListener(l);
        t.setClickable(true);
        return t;
    }

    public static View progressSpent(Context c, long balance, long budget) {
        Bar bar = new Bar(c);
        bar.set(spentFraction(balance, budget), spentColor(balance, budget), pal.line);
        bar.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 6)));
        return bar;
    }

    public static View stat(Context c, String label, String value, int valueColor) {
        LinearLayout col = column(c);
        col.addView(text(c, label, 11, pal.muted, false));
        TextView v = amount(c, value, 15, valueColor, true);
        v.setPadding(0, dp(c, 3), 0, 0);
        col.addView(v);
        return col;
    }

    // ------------------------------------------------------------------ glyphs

    public static View glyph(Context c, int kind, int sizeDp, int color) {
        Glyph g = new Glyph(c, kind, color);
        g.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        return g;
    }

    /** Simple line glyphs so the app needs no icon assets. */
    public static class Glyph extends View {
        public static final int HOME = 0;
        public static final int LIST = 1;
        public static final int CLOCK = 2;
        public static final int SLIDERS = 3;
        public static final int PLUS = 4;
        public static final int CHECK = 5;
        public static final int WALLET = 6;
        public static final int ARROW_UP = 7;
        public static final int ARROW_DOWN = 8;
        public static final int GRID = 9;

        private final int kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Glyph(Context c, int kind, int color) {
            super(c);
            this.kind = kind;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
        }

        public void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h) / 24f;
            paint.setStrokeWidth(Math.max(1.4f * s, 1.2f * getResources().getDisplayMetrics().density));
            canvas.save();
            canvas.translate((w - 24 * s) / 2f, (h - 24 * s) / 2f);
            canvas.scale(s, s);
            path.reset();
            switch (kind) {
                case HOME:
                    path.moveTo(4, 10.5f);
                    path.lineTo(12, 4);
                    path.lineTo(20, 10.5f);
                    path.lineTo(20, 20);
                    path.lineTo(14.5f, 20);
                    path.lineTo(14.5f, 14);
                    path.lineTo(9.5f, 14);
                    path.lineTo(9.5f, 20);
                    path.lineTo(4, 20);
                    path.close();
                    canvas.drawPath(path, paint);
                    break;
                case LIST:
                    canvas.drawCircle(5, 7, 1.2f, paint);
                    canvas.drawCircle(5, 12, 1.2f, paint);
                    canvas.drawCircle(5, 17, 1.2f, paint);
                    canvas.drawLine(9, 7, 20, 7, paint);
                    canvas.drawLine(9, 12, 20, 12, paint);
                    canvas.drawLine(9, 17, 16, 17, paint);
                    break;
                case CLOCK:
                    canvas.drawCircle(12, 12, 8, paint);
                    canvas.drawLine(12, 7.5f, 12, 12, paint);
                    canvas.drawLine(12, 12, 15.5f, 14, paint);
                    break;
                case SLIDERS:
                    canvas.drawLine(3, 7, 21, 7, paint);
                    canvas.drawLine(3, 12, 21, 12, paint);
                    canvas.drawLine(3, 17, 21, 17, paint);
                    canvas.drawCircle(8, 7, 2, paint);
                    canvas.drawCircle(16, 12, 2, paint);
                    canvas.drawCircle(10, 17, 2, paint);
                    break;
                case PLUS:
                    canvas.drawLine(12, 5, 12, 19, paint);
                    canvas.drawLine(5, 12, 19, 12, paint);
                    break;
                case CHECK:
                    path.moveTo(5, 12.5f);
                    path.lineTo(10, 17);
                    path.lineTo(19, 7);
                    canvas.drawPath(path, paint);
                    break;
                case WALLET:
                    path.addRoundRect(3, 6, 21, 19, 3, 3, Path.Direction.CW);
                    canvas.drawPath(path, paint);
                    canvas.drawLine(3, 10, 21, 10, paint);
                    canvas.drawCircle(17, 14.5f, 1.2f, paint);
                    break;
                case ARROW_UP:
                    canvas.drawLine(12, 19, 12, 6, paint);
                    canvas.drawLine(6.5f, 11.5f, 12, 6, paint);
                    canvas.drawLine(17.5f, 11.5f, 12, 6, paint);
                    break;
                case ARROW_DOWN:
                    canvas.drawLine(12, 5, 12, 18, paint);
                    canvas.drawLine(6.5f, 12.5f, 12, 18, paint);
                    canvas.drawLine(17.5f, 12.5f, 12, 18, paint);
                    break;
                default:
                    canvas.drawRoundRect(4, 4, 10.5f, 10.5f, 2, 2, paint);
                    canvas.drawRoundRect(13.5f, 4, 20, 10.5f, 2, 2, paint);
                    canvas.drawRoundRect(4, 13.5f, 10.5f, 20, 2, 2, paint);
                    canvas.drawRoundRect(13.5f, 13.5f, 20, 20, 2, 2, paint);
                    break;
            }
            canvas.restore();
        }
    }
}
