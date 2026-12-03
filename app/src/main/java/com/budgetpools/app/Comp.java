package com.budgetpools.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** The component set every screen is built from. */
public class Comp {

    // ------------------------------------------------------------------ layout

    public static LinearLayout col(Context c) {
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

    /** A page that scrolls, with navigation-safe padding on the 8 dp grid. */
    public static ScrollView page(Context c, LinearLayout col) {
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(Theme.bg);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        col.setPadding(Theme.dp(c, 24), Theme.dp(c, 28), Theme.dp(c, 24), Theme.dp(c, 40));
        scroll.addView(col);
        return scroll;
    }

    public static View spacer(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, Theme.dp(c, dp)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Theme.lineSoft);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(c, 1))));
        return v;
    }

    // -------------------------------------------------------------------- text

    public static TextView text(Context c, String value, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        // A medium cuts give the interface a calmer, more editorial hierarchy
        // than the platform's default bold.
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif",
                Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Sans-serif display for screen titles and the largest money figures. */
    public static TextView display(Context c, String value, float size, int color) {
        TextView t = text(c, value, size, color, false);
        t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        t.setLetterSpacing(-0.01f);
        Theme.tabular(t);
        return t;
    }

    public static TextView title(Context c, String value) {
        return display(c, value, 30, Theme.text);
    }

    public static TextView heading(Context c, String value) {
        return display(c, value, 22, Theme.text);
    }

    /** Small label used above sections and inside cards. */
    public static TextView section(Context c, String value) {
        TextView t = text(c, value, 11, Theme.muted, true);
        t.setLetterSpacing(0.04f);
        return t;
    }

    public static TextView muted(Context c, String value, float size) {
        return text(c, value, size, Theme.muted, false);
    }

    public static TextView money(Context c, String value, float size, int color, boolean bold) {
        TextView t = text(c, value, size, color, bold);
        Theme.tabular(t);
        return t;
    }

    /** Label above a value, used in the overview rows. */
    public static LinearLayout stat(Context c, String label, String value, int color) {
        LinearLayout box = col(c);
        TextView l = text(c, label, 10, Theme.muted, true);
        l.setLetterSpacing(0.08f);
        l.setSingleLine(true);
        l.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(l);
        TextView v = display(c, value, 19, color);
        v.setPadding(0, Theme.dp(c, 7), Theme.dp(c, 4), 0);
        v.setMaxLines(1);
        if (Build.VERSION.SDK_INT >= 26) {
            v.setAutoSizeTextTypeUniformWithConfiguration(12, 19, 1,
                    TypedValue.COMPLEX_UNIT_SP);
        } else {
            v.setEllipsize(TextUtils.TruncateAt.END);
        }
        box.addView(v);
        return box;
    }

    public static TextView label(Context c, String value) {
        TextView t = text(c, value, 11, Theme.muted, false);
        t.setLetterSpacing(0.04f);
        t.setPadding(0, Theme.dp(c, 18), 0, Theme.dp(c, 8));
        return t;
    }

    /** A label with the same rhythm plus a visible required marker. */
    public static LinearLayout requiredLabel(Context c, String value) {
        LinearLayout row = row(c);
        row.setPadding(0, Theme.dp(c, 18), 0, Theme.dp(c, 8));
        row.addView(text(c, value, 11, Theme.muted, false));
        TextView mark = text(c, "*", 12, Theme.action, true);
        mark.setPadding(Theme.dp(c, 3), 0, 0, 0);
        row.addView(mark);
        return row;
    }

    // ---------------------------------------------------------------- surfaces

    /** A quiet plate with soft corners and no shadow. */
    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(c, Theme.surface, Theme.RADIUS_CARD, Theme.lineSoft));
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, 18), Theme.dp(c, 18), Theme.dp(c, 18));
        return l;
    }

    public static GradientDrawable shape(Context c, int color, float radiusDp, Integer stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(Theme.dp(c, radiusDp));
        if (stroke != null) {
            d.setStroke(Math.max(1, Theme.dp(c, 1)), stroke);
        }
        return d;
    }

    public static View dot(Context c, int color, int sizeDp) {
        View v = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        v.setBackground(d);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                Theme.dp(c, sizeDp), Theme.dp(c, sizeDp)));
        return v;
    }

    /** A short monogram in a soft tinted rounded square. */
    public static TextView iconBadge(Context c, String glyph, int color, int sizeDp,
                                     float textSize, float radiusDp) {
        TextView t = text(c, glyph, textSize, color, true);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        // The monogram repeats information already present in the row title.
        // It is decorative and must not be announced by TalkBack.
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        t.setBackground(shape(c, Theme.alpha(color, Theme.dark ? 0.08f : 0.06f),
                Theme.RADIUS_CHIP, null));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                Theme.dp(c, sizeDp), Theme.dp(c, sizeDp)));
        return t;
    }

    // ----------------------------------------------------------------- buttons

    public static TextView primary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, 14, Theme.onAction, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.02f);
        t.setBackground(shape(c, Theme.accent, Theme.RADIUS_CONTROL, null));
        t.setMinHeight(Theme.dp(c, 52));
        t.setPadding(Theme.dp(c, 22), Theme.dp(c, 15), Theme.dp(c, 22), Theme.dp(c, 15));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView secondary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, 13, Theme.text, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.02f);
        t.setBackground(shape(c, Theme.raised, Theme.RADIUS_CONTROL, Theme.line));
        t.setMinHeight(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 18), Theme.dp(c, 13), Theme.dp(c, 18), Theme.dp(c, 13));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView link(Context c, String value, int color, View.OnClickListener click) {
        TextView t = text(c, value, 12, color, true);
        t.setLetterSpacing(0.04f);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Theme.dp(c, 48));
        // Arrow-only links must still offer a full 48 dp touch target.
        t.setMinWidth(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 8), Theme.dp(c, 6), Theme.dp(c, 8), Theme.dp(c, 6));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView chip(Context c, String value, boolean active, View.OnClickListener click) {
        TextView t = text(c, value, 12.5f, active ? Theme.onAccent : Theme.text, active);
        t.setGravity(Gravity.CENTER);
        t.setSelected(active);
        t.setBackground(shape(c, active ? Theme.accent : Theme.raised,
                Theme.RADIUS_CHIP, active ? null : Theme.line));
        t.setMinHeight(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 14), Theme.dp(c, 12), Theme.dp(c, 14), Theme.dp(c, 12));
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
            press(t);
        }
        return t;
    }

    /** Restrained status label: a hairline capsule, no coloured fill. */
    public static TextView badge(Context c, String value, int color) {
        TextView t = text(c, value, 10, color, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.02f);
        t.setBackground(shape(c, Theme.alpha(color, 0.10f), Theme.RADIUS_CHIP,
                Theme.alpha(color, 0.45f)));
        t.setPadding(Theme.dp(c, 7), Theme.dp(c, 3), Theme.dp(c, 7), Theme.dp(c, 3));
        return t;
    }

    // ---------------------------------------------------------- segmented control

    /** Equal-width segmented control for two to four mutually exclusive options. */
    public static class Segment extends LinearLayout {

        public interface OnSelect {
            void onSelect(int index);
        }

        private final TextView[] views;
        private int selected;

        public Segment(Context c, String[] options, int selected, final OnSelect callback) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackground(shape(c, android.graphics.Color.TRANSPARENT,
                    Theme.RADIUS_CONTROL, Theme.line));
            setPadding(Theme.dp(c, 3), Theme.dp(c, 3), Theme.dp(c, 3), Theme.dp(c, 3));
            this.selected = selected;
            views = new TextView[options.length];
            for (int i = 0; i < options.length; i++) {
                final int index = i;
                TextView option = text(c, options[i],
                        options.length > 3 ? 12.5f : 13.5f, Theme.muted, false);
                option.setGravity(Gravity.CENTER);
                option.setMinHeight(Theme.dp(c, 48));
                option.setPadding(0, Theme.dp(c, 10), 0, Theme.dp(c, 10));
                option.setClickable(callback != null);
                if (callback != null) {
                    option.setOnClickListener(new OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            setSelected(index);
                            callback.onSelect(index);
                        }
                    });
                    press(option);
                }
                views[i] = option;
                addView(option, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            }
            style();
        }

        public void setSelected(int index) {
            selected = Math.max(0, Math.min(views.length - 1, index));
            style();
        }

        private void style() {
            for (int i = 0; i < views.length; i++) {
                boolean active = i == selected;
                views[i].setSelected(active);
                views[i].setTextColor(active ? Theme.onAccent : Theme.muted);
                views[i].setTypeface(Typeface.create(active
                        ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                views[i].setBackground(active
                        ? shape(getContext(), Theme.accent, Theme.RADIUS_CONTROL, null) : null);
            }
        }
    }

    // ------------------------------------------------------------------ inputs

    public static EditText field(Context c, String value, String hint, int inputType) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint(hint == null ? "" : hint);
        e.setInputType(inputType);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.faint);
        e.setBackground(shape(c, Theme.raised, Theme.RADIUS_CONTROL, Theme.line));
        e.setPadding(Theme.dp(c, 16), Theme.dp(c, 14), Theme.dp(c, 16), Theme.dp(c, 14));
        e.setSelectAllOnFocus(true);
        return e;
    }

    public static EditText amount(Context c, String value) {
        return field(c, value, "0,00",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }

    /** Banking-style amount input: centred, large, tabular, no box. */
    public static EditText amountCenter(Context c, String value) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint("0");
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setTextSize(44);
        e.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        e.setLetterSpacing(-0.01f);
        Theme.tabular(e);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.alpha(Theme.text, 0.25f));
        e.setBackground(null);
        e.setGravity(Gravity.CENTER);
        e.setSingleLine(true);
        e.setSelectAllOnFocus(true);
        e.setPadding(0, Theme.dp(c, 8), 0, Theme.dp(c, 8));
        e.setMinWidth(0);
        e.setMinimumWidth(0);
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    // ------------------------------------------------------------------- rows

    public static LinearLayout setting(Context c, String title, String value,
                                       View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 58));
        r.setPadding(Theme.dp(c, 18), Theme.dp(c, 15), Theme.dp(c, 14), Theme.dp(c, 15));
        r.addView(text(c, title, 15, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = text(c, value, 13, Theme.muted, false);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setPadding(Theme.dp(c, 10), 0, Theme.dp(c, 2), 0);
            v.setMaxWidth(Theme.dp(c, 170));
            r.addView(v);
        }
        if (click != null) {
            r.addView(text(c, "\u203A", 20, Theme.faint, false));
            r.setClickable(true);
            r.setOnClickListener(click);
            press(r);
        }
        return r;
    }

    /** A clickable row with a wrapping explanatory line below its title. */
    public static LinearLayout settingNote(Context c, String title, String note,
                                           View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 58));
        r.setPadding(Theme.dp(c, 18), Theme.dp(c, 15), Theme.dp(c, 14), Theme.dp(c, 15));
        LinearLayout texts = col(c);
        texts.addView(text(c, title, 15, Theme.text, false));
        TextView n = muted(c, note, 12);
        n.setPadding(0, Theme.dp(c, 4), 0, 0);
        texts.addView(n);
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(text(c, "\u203A", 20, Theme.faint, false));
        r.setClickable(true);
        r.setOnClickListener(click);
        press(r);
        return r;
    }

    /** Same as setting(), but aligned with sheet labels instead of page rows. */
    public static LinearLayout settingFlat(Context c, String title, String value,
                                           View.OnClickListener click) {
        LinearLayout row = setting(c, title, value, click);
        row.setPadding(0, Theme.dp(c, 14), 0, Theme.dp(c, 14));
        return row;
    }

    public static View settingsSwitch(Context c, String title, String description,
                                      boolean checked,
                                      CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout box = col(c);
        box.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 12), Theme.dp(c, 12));
        LinearLayout top = row(c);
        top.addView(text(c, title, 15, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(switchView(c, checked, listener));
        box.addView(top);
        if (description != null && !description.isEmpty()) {
            TextView d = muted(c, description, 12);
            d.setPadding(0, Theme.dp(c, 4), Theme.dp(c, 12), 0);
            box.addView(d);
        }
        return box;
    }

    public static Switch switchView(Context c, boolean checked,
                                    CompoundButton.OnCheckedChangeListener listener) {
        Switch toggle = new Switch(c);
        toggle.setChecked(checked);
        // The checked track is the action colour, so the thumb must invert with
        // it: ink on paper in dark mode, white on ink in light mode.
        int thumb = checked ? Theme.onAccent : Theme.muted;
        toggle.setThumbTintList(ColorStateList.valueOf(thumb));
        toggle.setTrackTintList(ColorStateList.valueOf(checked ? Theme.accent : Theme.line));
        toggle.setOnCheckedChangeListener(listener);
        return toggle;
    }

    public static LinearLayout sectionHeader(Context c, String title, String action,
                                             View.OnClickListener click) {
        LinearLayout r = row(c);
        r.addView(section(c, title),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && click != null) {
            r.addView(link(c, action, Theme.action, click));
        }
        r.setPadding(0, Theme.dp(c, 34), 0, Theme.dp(c, 12));
        return r;
    }

    public static ImageView icon(Context c, int res, int color, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                Theme.dp(c, sizeDp), Theme.dp(c, sizeDp)));
        return v;
    }

    /** Centered empty state with a quiet outline mark, copy and one action. */
    public static LinearLayout empty(Context c, String glyph, String title, String text,
                                     String action, View.OnClickListener click) {
        LinearLayout box = card(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(Theme.dp(c, 28), Theme.dp(c, 28), Theme.dp(c, 28), Theme.dp(c, 28));
        TextView badge = text(c, glyph, 16, Theme.muted, false);
        badge.setGravity(Gravity.CENTER);
        badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        badge.setBackground(shape(c, android.graphics.Color.TRANSPARENT,
                Theme.RADIUS_CHIP, Theme.line));
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                Theme.dp(c, 42), Theme.dp(c, 42));
        badgeParams.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(badge, badgeParams);
        TextView head = display(c, title, 20, Theme.text);
        head.setGravity(Gravity.CENTER);
        head.setPadding(0, Theme.dp(c, 16), 0, 0);
        box.addView(head);
        TextView sub = muted(c, text, 12);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Theme.dp(c, 4), 0, 0);
        box.addView(sub);
        if (action != null && click != null) {
            TextView button = secondary(c, action, click);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.topMargin = Theme.dp(c, 20);
            box.addView(button, p);
        }
        return box;
    }

    // --------------------------------------------------------------- feedback

    public static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().alpha(0.85f).scaleX(0.985f).scaleY(0.985f)
                            .setDuration(80).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                            .setDuration(130).start();
                }
                return false;
            }
        });
    }

    public static void haptic(View v) {
        if (Build.VERSION.SDK_INT >= 30) {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        } else {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    /** Fills a check circle, vibrates, and runs the action after a short pulse. */
    public static void celebrateCheck(final TextView box, final Runnable after) {
        box.setText("\u2713");
        box.setTextColor(Theme.readableOn(Theme.good));
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(box.getContext(), Theme.RADIUS_CHIP));
        shape.setColor(Theme.good);
        box.setBackground(shape);
        haptic(box);
        box.animate().scaleX(1.22f).scaleY(1.22f).setDuration(90).withEndAction(
                new Runnable() {
                    @Override
                    public void run() {
                        box.animate().scaleX(1f).scaleY(1f).setDuration(110)
                                .withEndAction(after).start();
                    }
                }).start();
    }

    public static void fadeIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(Theme.dp(v.getContext(), 8));
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f))
                .withLayer()
                .start();
    }

    // -------------------------------------------------------------- progress bar

    /** Rounded usage bar; pass balance/budget so an overdraw fills it. */
    public static View progress(Context c, long balance, long budget, int color, int heightDp) {
        Bar bar = new Bar(c);
        float fraction = 0f;
        if (budget > 0) {
            fraction = (budget - balance) / (float) budget;
        }
        bar.set(Math.max(0f, Math.min(1f, fraction)), color, Theme.lineSoft);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(c, heightDp));
        bar.setLayoutParams(params);
        return bar;
    }

    static class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float fraction;
        private float target;
        private int fill;
        private int track;
        private ValueAnimator animator;

        Bar(Context c) {
            super(c);
        }

        void set(float value, int fillColor, int trackColor) {
            target = value;
            fill = fillColor;
            track = trackColor;
            if (isAttachedToWindow()) {
                animateTo();
            } else {
                fraction = 0f;
            }
            invalidate();
        }

        private void animateTo() {
            if (animator != null) {
                animator.cancel();
            }
            animator = ValueAnimator.ofFloat(0f, target);
            animator.setDuration(420);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    fraction = (float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            animator.start();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            animateTo();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (animator != null) {
                animator.cancel();
            }
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float radius = 0f;
            rect.set(0, 0, getWidth(), getHeight());
            paint.setColor(track);
            canvas.drawRoundRect(rect, radius, radius, paint);
            if (fraction <= 0f) {
                return;
            }
            rect.set(0, 0, Math.max(getHeight(), getWidth() * fraction), getHeight());
            paint.setColor(fill);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }

}
