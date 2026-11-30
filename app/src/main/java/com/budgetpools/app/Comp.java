package com.budgetpools.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** The small component set every screen is built from. */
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

    /** A page that scrolls, with the navigation-safe bottom padding. */
    public static ScrollView page(Context c, LinearLayout col) {
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(Theme.bg);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        col.setPadding(Theme.dp(c, 20), Theme.dp(c, 20), Theme.dp(c, 20), Theme.dp(c, 32));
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
        v.setBackgroundColor(Theme.line);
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
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView title(Context c, String value) {
        TextView t = text(c, value, 28, Theme.text, true);
        t.setLetterSpacing(-0.015f);
        return t;
    }

    public static TextView heading(Context c, String value) {
        return text(c, value, 20, Theme.text, true);
    }

    public static TextView section(Context c, String value) {
        TextView t = text(c, value, 11, Theme.muted, true);
        t.setLetterSpacing(0.08f);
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

    /** Label above a value, used in the overview card. */
    public static LinearLayout stat(Context c, String label, String value, int color) {
        LinearLayout box = col(c);
        TextView l = text(c, label, 11.5f, Theme.muted, false);
        box.addView(l);
        TextView v = money(c, value, 16, color, true);
        v.setPadding(0, Theme.dp(c, 5), Theme.dp(c, 4), 0);
        v.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            v.setAutoSizeTextTypeUniformWithConfiguration(11, 17, 1,
                    TypedValue.COMPLEX_UNIT_SP);
        } else {
            v.setEllipsize(TextUtils.TruncateAt.END);
        }
        box.addView(v);
        return box;
    }

    public static TextView label(Context c, String value) {
        TextView t = text(c, value, 13, Theme.muted, false);
        t.setPadding(0, Theme.dp(c, 14), 0, Theme.dp(c, 6));
        return t;
    }

    // ---------------------------------------------------------------- surfaces

    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(c, Theme.surface, 14, null));
        l.setPadding(Theme.dp(c, 16), Theme.dp(c, 14), Theme.dp(c, 16), Theme.dp(c, 14));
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

    // ----------------------------------------------------------------- buttons

    public static TextView primary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, 15.5f, Theme.onAccent, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.accent, 12, null));
        t.setMinHeight(Theme.dp(c, 50));
        t.setPadding(Theme.dp(c, 20), Theme.dp(c, 14), Theme.dp(c, 20), Theme.dp(c, 14));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView secondary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, 15.5f, Theme.text, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, android.graphics.Color.TRANSPARENT, 12, Theme.line));
        t.setMinHeight(Theme.dp(c, 50));
        t.setPadding(Theme.dp(c, 20), Theme.dp(c, 14), Theme.dp(c, 20), Theme.dp(c, 14));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }
    public static TextView link(Context c, String value, int color, View.OnClickListener click) {
        TextView t = text(c, value, 13, color, true);
        t.setPadding(Theme.dp(c, 4), Theme.dp(c, 6), Theme.dp(c, 4), Theme.dp(c, 6));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView chip(Context c, String value, boolean active, View.OnClickListener click) {
        TextView t = text(c, value, 13, active ? Theme.onAccent : Theme.text, active);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, active ? Theme.accent : android.graphics.Color.TRANSPARENT, 8,
                active ? null : Theme.line));
        t.setPadding(Theme.dp(c, 12), Theme.dp(c, 7), Theme.dp(c, 12), Theme.dp(c, 7));
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
            press(t);
        }
        return t;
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
        e.setBackground(shape(c, Theme.raised, 10, Theme.line));
        e.setPadding(Theme.dp(c, 14), Theme.dp(c, 12), Theme.dp(c, 14), Theme.dp(c, 12));
        e.setSelectAllOnFocus(true);
        return e;
    }

    public static EditText amount(Context c, String value) {
        return field(c, value, "0,00",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }

    // ------------------------------------------------------------------- rows

    public static LinearLayout setting(Context c, String title, String value,
                                       View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 54));
        r.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 12), Theme.dp(c, 12));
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

    /** Same as setting(), but aligned with sheet labels instead of page rows. */
    public static LinearLayout settingFlat(Context c, String title, String value,
                                           View.OnClickListener click) {
        LinearLayout row = setting(c, title, value, click);
        row.setPadding(0, Theme.dp(c, 12), 0, Theme.dp(c, 12));
        return row;
    }

    public static View settingsSwitch(Context c, String title, String description,
                                      boolean checked,
                                      CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout box = col(c);
        box.setPadding(Theme.dp(c, 16), Theme.dp(c, 10), Theme.dp(c, 12), Theme.dp(c, 10));
        LinearLayout top = row(c);
        top.addView(text(c, title, 15, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch toggle = new Switch(c);
        toggle.setChecked(checked);
        toggle.setThumbTintList(ColorStateList.valueOf(checked ? 0xFFFFFFFF : Theme.muted));
        toggle.setTrackTintList(ColorStateList.valueOf(checked ? Theme.accent : Theme.line));
        toggle.setOnCheckedChangeListener(listener);
        top.addView(toggle);
        box.addView(top);
        if (description != null && !description.isEmpty()) {
            TextView d = muted(c, description, 12);
            d.setPadding(0, Theme.dp(c, 2), Theme.dp(c, 12), 0);
            box.addView(d);
        }
        return box;
    }

    public static LinearLayout sectionHeader(Context c, String title, String action,
                                             View.OnClickListener click) {
        LinearLayout r = row(c);
        r.addView(section(c, title),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && click != null) {
            r.addView(link(c, action, Theme.accent, click));
        }
        r.setPadding(0, Theme.dp(c, 24), 0, Theme.dp(c, 10));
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

    // --------------------------------------------------------------- feedback

    public static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().alpha(0.8f).setDuration(90).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().alpha(1f).setDuration(140).start();
                }
                return false;
            }
        });
    }

    public static void fadeIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(Theme.dp(v.getContext(), 4));
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180)
                .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f))
                .withLayer()
                .start();
    }

    // -------------------------------------------------------------- progress bar

    /** Thin rounded bar; pass balance/budget so a negative balance fills it. */
    public static View progress(Context c, long balance, long budget, int color, int heightDp) {
        Bar bar = new Bar(c);
        float fraction = 0f;
        if (budget > 0) {
            fraction = (budget - balance) / (float) budget;
        }
        bar.set(Math.max(0f, Math.min(1f, fraction)), color, Theme.line);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(c, heightDp));
        bar.setLayoutParams(params);
        return bar;
    }

    static class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float fraction;
        private int fill;
        private int track;

        Bar(Context c) {
            super(c);
        }

        void set(float value, int fillColor, int trackColor) {
            fraction = value;
            fill = fillColor;
            track = trackColor;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float radius = getHeight() / 2f;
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
