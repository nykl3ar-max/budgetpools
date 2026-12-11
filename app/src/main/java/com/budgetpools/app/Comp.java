package com.budgetpools.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Arrays;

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

    /** A page that scrolls, with the app's 16 dp gutter and calm rhythm. */
    public static ScrollView page(Context c, LinearLayout col) {
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(Theme.bg);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        col.setPadding(Theme.dp(c, 16), Theme.dp(c, 16),
                Theme.dp(c, 16), Theme.dp(c, 32));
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

    /** A hairline that fills the space it is given. */
    public static View rule(Context c, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(c, 1))));
        return v;
    }

    // -------------------------------------------------------------------- text

    public static TextView text(Context c, String value, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        t.setTypeface(bold ? Theme.medium() : Theme.sans());
        t.setIncludeFontPadding(false);
        Theme.tabular(t);
        return t;
    }

    /** Display text keeps money tabular while sharing the app's sans family. */
    public static TextView display(Context c, String value, float size, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        t.setTypeface(Theme.sans());
        t.setIncludeFontPadding(false);
        Theme.tabular(t);
        return t;
    }

    public static TextView title(Context c, String value) {
        TextView t = display(c, value, Theme.T_TITLE, Theme.text);
        t.setTypeface(Theme.medium());
        // One line; it shrinks to fit and truncates only when even the smallest
        // step cannot hold the word (a doubled text size next to a header action).
        oneLine(t, 20, Theme.T_TITLE);
        return t;
    }

    /**
     * One line that shrinks to fit instead of clipping. Uses maxLines, not
     * setSingleLine: the latter measures the text unbounded, so autosize sees
     * room that the parent does not have.
     */
    public static void oneLine(TextView view, float minSp, float maxSp) {
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        if (Build.VERSION.SDK_INT >= 26) {
            // Auto-size rejects equal bounds; fall back to one fixed size.
            if (maxSp <= minSp) {
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, maxSp);
                return;
            }
            if (minSp == Math.round(minSp) && maxSp == Math.round(maxSp)) {
                view.setAutoSizeTextTypeUniformWithConfiguration(Math.round(minSp),
                        Math.round(maxSp), 1, TypedValue.COMPLEX_UNIT_SP);
            } else {
                int count = (int) Math.floor((maxSp - minSp) * 2f) + 1;
                int[] sizes = new int[count];
                int sizeCount = 0;
                for (int i = 0; i < count; i++) {
                    int px = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                            minSp + i * 0.5f, view.getResources().getDisplayMetrics()));
                    if (sizeCount == 0 || sizes[sizeCount - 1] != px) {
                        sizes[sizeCount++] = px;
                    }
                }
                view.setAutoSizeTextTypeUniformWithPresetSizes(
                        Arrays.copyOf(sizes, sizeCount), TypedValue.COMPLEX_UNIT_PX);
            }
        }
    }

    public static TextView heading(Context c, String value) {
        TextView t = display(c, value, Theme.T_HEADING, Theme.text);
        t.setTypeface(Theme.medium());
        return t;
    }

    /**
     * Page header: the title on the same line box on every screen, with an
     * optional action that keeps its 48 dp touch target.
     */
    public static LinearLayout header(Context c, String value, String action,
                                      View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setPadding(0, Theme.dp(c, 8), 0, Theme.dp(c, 4));
        r.setMinimumHeight(Theme.dp(c, 48));
        TextView t = title(c, value);
        t.setPadding(0, 0, Theme.dp(c, 12), 0);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && click != null) {
            r.addView(link(c, action, Theme.action, click));
        }
        return r;
    }

    /** Small label used above a value or as a day heading. */
    public static TextView section(Context c, String value) {
        return text(c, value, Theme.T_META, Theme.muted, true);
    }

    public static TextView muted(Context c, String value, float size) {
        return text(c, value, size, Theme.muted, false);
    }

    public static TextView money(Context c, String value, float size, int color, boolean bold) {
        TextView t = display(c, value, size, color);
        if (bold) {
            t.setTypeface(Theme.medium());
        }
        Theme.tabular(t);
        return t;
    }

    /** Label above a value, used in the overview rows. */
    public static LinearLayout stat(Context c, String label, String value, int color) {
        LinearLayout box = col(c);
        TextView l = text(c, label, 11, Theme.muted, true);
        l.setSingleLine(true);
        l.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(l);
        TextView v = display(c, value, 16, color);
        v.setPadding(0, Theme.dp(c, 4), Theme.dp(c, 4), 0);
        // Shrink before truncating, and keep the currency symbol when it has to.
        oneLine(v, 11, 16);
        box.addView(v);
        return box;
    }

    /** Three figures in one card row, separated by hairlines, not boxes. */
    public static LinearLayout statStrip(Context c, String[] labels, String[] values,
                                         int[] colors) {
        // At very large system fonts the three columns cannot hold a euro
        // amount; stack them instead of cutting the cents off.
        boolean stack = c.getResources().getConfiguration().fontScale >= 1.3f;
        LinearLayout strip = stack ? col(c) : row(c);
        for (int i = 0; i < labels.length; i++) {
            LinearLayout cell = col(c);
            TextView label = text(c, labels[i], 11, Theme.muted, true);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            if (Build.VERSION.SDK_INT >= 26) {
                label.setAutoSizeTextTypeUniformWithConfiguration(
                        10, 11, 1, TypedValue.COMPLEX_UNIT_SP);
            }
            cell.addView(label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView value = display(c, values[i], 16, colors[i]);
            value.setPadding(0, Theme.dp(c, 4), 0, 0);
            oneLine(value, 11, 16);
            cell.addView(value, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            if (stack) {
                strip.addView(cell, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                if (i < labels.length - 1) {
                    View rule = new View(c);
                    rule.setBackgroundColor(Theme.lineSoft);
                    LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            Math.max(1, Theme.dp(c, 1)));
                    ruleParams.topMargin = Theme.dp(c, 12);
                    ruleParams.bottomMargin = Theme.dp(c, 12);
                    strip.addView(rule, ruleParams);
                }
                continue;
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) {
                params.leftMargin = Theme.dp(c, 12);
            }
            if (i < labels.length - 1) {
                params.rightMargin = Theme.dp(c, 12);
            }
            strip.addView(cell, params);
            if (i < labels.length - 1) {
                View rule = new View(c);
                rule.setBackgroundColor(Theme.lineSoft);
                strip.addView(rule, new LinearLayout.LayoutParams(
                        Math.max(1, Theme.dp(c, 1)), Theme.dp(c, 28)));
            }
        }
        return strip;
    }

    public static TextView label(Context c, String value) {
        TextView t = text(c, value, Theme.T_META, Theme.muted, false);
        t.setPadding(0, Theme.dp(c, 16), 0, Theme.dp(c, 8));
        return t;
    }

    /** A label with the same rhythm plus a visible required marker. */
    public static LinearLayout requiredLabel(Context c, String value) {
        LinearLayout row = row(c);
        row.setPadding(0, Theme.dp(c, 16), 0, Theme.dp(c, 8));
        row.addView(text(c, value, Theme.T_META, Theme.muted, false));
        TextView mark = text(c, "*", Theme.T_META, Theme.action, true);
        mark.setPadding(Theme.dp(c, 4), 0, 0, 0);
        row.addView(mark);
        return row;
    }

    // ---------------------------------------------------------------- surfaces

    /** A quiet plate with soft corners and no shadow. */
    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(c, Theme.surface, Theme.RADIUS_CARD, null));
        l.setPadding(Theme.dp(c, 16), Theme.dp(c, 16), Theme.dp(c, 16), Theme.dp(c, 16));
        return l;
    }

    /** A card that holds rows: horizontal gutter, almost no vertical padding. */
    public static LinearLayout listCard(Context c) {
        LinearLayout l = card(c);
        l.setPadding(Theme.dp(c, 16), Theme.dp(c, 4), Theme.dp(c, 16), Theme.dp(c, 4));
        return l;
    }

    /** The slightly raised daily-budget surface. */
    public static LinearLayout heroCard(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(c, Theme.hero, Theme.RADIUS_CARD, null));
        l.setPadding(Theme.dp(c, 16), Theme.dp(c, 16), Theme.dp(c, 16), Theme.dp(c, 16));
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

    /** A small typographic mark in the text column, with no icon tile behind it. */
    public static TextView glyph(Context c, String value, int color, int sizeDp, int gapDp) {
        TextView t = text(c, value, 14, color, true);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Theme.dp(c, sizeDp), Theme.dp(c, sizeDp));
        params.rightMargin = Theme.dp(c, gapDp);
        t.setLayoutParams(params);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return t;
    }

    /** A monogram for the profile card; falls back to the app initial. */
    public static TextView avatar(Context c, String initial, int sizeDp) {
        TextView t = display(c, initial, 18, Theme.action);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(Theme.alpha(Theme.action, Theme.dark ? 0.16f : 0.12f));
        t.setBackground(d);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                Theme.dp(c, sizeDp), Theme.dp(c, sizeDp)));
        return t;
    }

    // ----------------------------------------------------------------- buttons

    public static TextView primary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_BODY, Theme.onAction, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.accent, Theme.RADIUS_CONTROL, null));
        t.setMinHeight(Theme.dp(c, 52));
        t.setPadding(Theme.dp(c, 24), Theme.dp(c, 16), Theme.dp(c, 24), Theme.dp(c, 16));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView secondary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, 14, Theme.text, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.raised, Theme.RADIUS_CONTROL, null));
        t.setMinHeight(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 16), Theme.dp(c, 12));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView link(Context c, String value, int color, View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_CONTROL, color, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Theme.dp(c, 48));
        // Arrow-only links must still offer a full 48 dp touch target.
        t.setMinWidth(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 8), Theme.dp(c, 8), Theme.dp(c, 8), Theme.dp(c, 8));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView chip(Context c, String value, boolean active, View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_CONTROL, active ? Theme.onAccent : Theme.text, active);
        t.setGravity(Gravity.CENTER);
        t.setSelected(active);
        t.setBackground(shape(c, active ? Theme.accent : Theme.raised,
                Theme.RADIUS_CHIP, null));
        t.setMinHeight(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 16), Theme.dp(c, 8), Theme.dp(c, 16), Theme.dp(c, 8));
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
            press(t);
        }
        return t;
    }

    /** Compact filter chip with a 48 dp hit target and a 36 dp visual surface. */
    public static TextView filterChip(Context c, String value, boolean active,
                                      View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_CONTROL,
                active ? Theme.onAccent : Theme.muted, active);
        t.setGravity(Gravity.CENTER);
        t.setSelected(active);
        t.setMinHeight(Theme.dp(c, 48));
        t.setPadding(Theme.dp(c, 12), 0, Theme.dp(c, 12), 0);
        t.setBackground(new InsetDrawable(
                shape(c, active ? Theme.accent : Theme.raised, Theme.RADIUS_CHIP, null),
                0, Theme.dp(c, 4), 0, Theme.dp(c, 4)));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public interface OnIndex {
        void onIndex(int index);
    }

    /**
     * Filters as a grid that keeps one text size. Three columns at normal text,
     * two at 1.3x and one at 1.8x, so a long label like "Umbuchungen" is never
     * shrunk or cut. A short last row shares its width instead of leaving a hole.
     */
    public static LinearLayout filterGrid(Context c, String[] labels, int selected,
                                          final OnIndex click) {
        float scale = c.getResources().getConfiguration().fontScale;
        int columns = scale >= 1.8f ? 1 : scale >= 1.3f ? 2 : 3;
        LinearLayout grid = col(c);
        LinearLayout row = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % columns == 0) {
                row = row(c);
                if (i > 0) {
                    row.setPadding(0, Theme.dp(c, 8), 0, 0);
                }
                grid.addView(row);
            }
            final int index = i;
            TextView chip = filterChip(c, labels[i], selected == i,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            click.onIndex(index);
                        }
                    });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % columns != columns - 1) {
                params.rightMargin = Theme.dp(c, 8);
            }
            row.addView(chip, params);
        }
        return grid;
    }

    /** Restrained status label with a quiet surface. */
    public static TextView badge(Context c, String value, int color) {
        TextView t = text(c, value, 11, color, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.alpha(color, 0.10f), 8, null));
        t.setPadding(Theme.dp(c, 8), Theme.dp(c, 4), Theme.dp(c, 8), Theme.dp(c, 4));
        return t;
    }

    // ---------------------------------------------------------- segmented control

    /** Equal-width segmented control for two to four mutually exclusive options. */
    public static class Segment extends LinearLayout {

        public interface OnSelect {
            void onSelect(int index);
        }

        private final TextView[] views;
        private final boolean quiet;
        private int selected;

        public Segment(Context c, String[] options, int selected, final OnSelect callback) {
            this(c, options, selected, callback, false);
        }

        /**
         * The quiet form is a surface step with a hairline, not a filled accent.
         * Use it for a view mode inside a screen; the one accent stays with the
         * primary action.
         */
        public Segment(Context c, String[] options, int selected, final OnSelect callback,
                       boolean quiet) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            this.quiet = quiet;
            setBackground(shape(c, quiet ? Theme.surface : Theme.raised,
                    Theme.RADIUS_CONTROL, quiet ? Integer.valueOf(Theme.line) : null));
            setPadding(Theme.dp(c, 4), Theme.dp(c, 4), Theme.dp(c, 4), Theme.dp(c, 4));
            this.selected = selected;
            views = new TextView[options.length];
            for (int i = 0; i < options.length; i++) {
                final int index = i;
                float optionSize = Theme.T_CONTROL;
                TextView option = text(c, options[i], optionSize, Theme.muted, false);
                option.setGravity(Gravity.CENTER);
                option.setMinHeight(Theme.dp(c, 48));
                option.setPadding(Theme.dp(c, 4), Theme.dp(c, 8),
                        Theme.dp(c, 4), Theme.dp(c, 8));
                oneLine(option, 11, optionSize);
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
                views[i].setTextColor(active
                        ? (quiet ? Theme.text : Theme.onAction) : Theme.muted);
                views[i].setTypeface(active ? Theme.medium() : Theme.sans());
                views[i].setBackground(active
                        ? shape(getContext(), quiet ? Theme.raised : Theme.accent,
                                Theme.RADIUS_CHIP, quiet ? Integer.valueOf(Theme.line) : null)
                        : null);
            }
        }
    }

    // ------------------------------------------------------------------ inputs

    public static EditText field(Context c, String value, String hint, int inputType) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint(hint == null ? "" : hint);
        e.setInputType(inputType);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, Theme.T_BODY);
        Theme.tabular(e);
        e.setSingleLine(true);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.faint);
        e.setBackground(shape(c, Theme.raised, Theme.RADIUS_CONTROL, null));
        e.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 16), Theme.dp(c, 12));
        e.setMinHeight(Theme.dp(c, 48));
        e.setSelectAllOnFocus(true);
        return e;
    }

    public static EditText amount(Context c, String value) {
        EditText e = field(c, value, "0,00",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        decimalKeys(e);
        formatOnBlur(e);
        return e;
    }

    /**
     * The decimal type only accepts the separator of the device language, so a
     * comma typed on an English phone was dropped and "12,50" became 1.250,00.
     * Both separators stay typeable; the parsed value still decides the amount.
     */
    private static void decimalKeys(EditText e) {
        e.setKeyListener(DigitsKeyListener.getInstance("0123456789,."));
        e.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }

    /** "900" becomes "900,00" once the field is left, like a printed form. */
    static void formatOnBlur(final EditText e) {
        e.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    return;
                }
                String raw = e.getText().toString().trim();
                if (raw.isEmpty() || raw.endsWith(",")) {
                    return;
                }
                try {
                    e.setText(Money.plain(Money.parse(raw)));
                } catch (Exception ignored) {
                    // Leave what was typed; the save step reports the error.
                }
            }
        });
    }

    /** Centered, tabular amount input for the entry form. */
    public static EditText amountCenter(Context c, String value) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint("0");
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        decimalKeys(e);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, Theme.T_FIGURE);
        e.setTypeface(Theme.sans());
        Theme.tabular(e);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.alpha(Theme.text, 0.25f));
        e.setBackground(null);
        e.setGravity(Gravity.CENTER);
        e.setSingleLine(true);
        e.setSelectAllOnFocus(true);
        e.setPadding(0, Theme.dp(c, 4), 0, Theme.dp(c, 4));
        e.setMinWidth(0);
        e.setMinimumWidth(0);
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        formatOnBlur(e);
        return e;
    }

    // ------------------------------------------------------------------- rows

    public static LinearLayout setting(Context c, String title, String value,
                                       View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 56));
        r.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));
        r.addView(text(c, title, Theme.T_BODY, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = text(c, value, Theme.T_CONTROL, Theme.muted, false);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setPadding(Theme.dp(c, 8), 0, Theme.dp(c, 4), 0);
            v.setMaxWidth(Theme.dp(c, 180));
            r.addView(v);
        }
        if (click != null) {
            r.addView(chevron(c));
            r.setClickable(true);
            r.setOnClickListener(click);
            press(r);
        }
        return r;
    }

    /** The one row chevron: glyph, size and gap in a single place. */
    public static TextView chevron(Context c) {
        TextView t = text(c, "\u203A", 19, Theme.faint, false);
        t.setPadding(Theme.dp(c, 8), 0, 0, 0);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return t;
    }

    /** A clickable row with a wrapping explanatory line below its title. */
    public static LinearLayout settingNote(Context c, String title, String note,
                                           View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 56));
        r.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));
        LinearLayout texts = col(c);
        texts.addView(text(c, title, Theme.T_BODY, Theme.text, false));
        TextView n = muted(c, note, Theme.T_META);
        n.setPadding(0, Theme.dp(c, 4), 0, 0);
        texts.addView(n);
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(chevron(c));
        r.setClickable(true);
        r.setOnClickListener(click);
        press(r);
        return r;
    }

    /** A quiet navigation row with a single leading icon and clear label. */
    public static LinearLayout menuRow(Context c, int iconRes, String title, String note,
                                       String value, View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 68));
        r.setPadding(0, Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));

        ImageView glyph = icon(c, iconRes, Theme.muted, 20);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                Theme.dp(c, 24), Theme.dp(c, 24));
        tileParams.rightMargin = Theme.dp(c, 16);
        r.addView(glyph, tileParams);

        LinearLayout texts = col(c);
        texts.addView(text(c, title, Theme.T_BODY, Theme.text, false));
        if (note != null && !note.isEmpty()) {
            TextView n = muted(c, note, Theme.T_META);
            n.setMaxLines(2);
            n.setEllipsize(TextUtils.TruncateAt.END);
            n.setPadding(0, Theme.dp(c, 4), 0, 0);
            texts.addView(n);
        }
        r.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (value != null && !value.isEmpty()) {
            TextView v = text(c, value, Theme.T_CONTROL, Theme.muted, false);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setPadding(Theme.dp(c, 8), 0, Theme.dp(c, 4), 0);
            v.setMaxWidth(Theme.dp(c, 120));
            r.addView(v);
        }
        if (click != null) {
            r.addView(chevron(c));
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
        box.setPadding(Theme.dp(c, 16), Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));
        LinearLayout top = row(c);
        top.addView(text(c, title, Theme.T_BODY, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        CompoundButton toggle = switchView(c, checked, listener);
        toggle.setContentDescription(title);
        top.addView(toggle);
        box.addView(top);
        if (description != null && !description.isEmpty()) {
            TextView d = muted(c, description, Theme.T_META);
            d.setPadding(0, Theme.dp(c, 4), Theme.dp(c, 64), 0);
            box.addView(d);
        }
        return box;
    }

    public static CompoundButton switchView(Context c, boolean checked,
                                            CompoundButton.OnCheckedChangeListener listener) {
        Toggle toggle = new Toggle(c);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        return toggle;
    }

    /**
     * A 48 dp touch target that draws its own 44 x 24 track. The framework
     * switch kept its construction-time tint when it was toggled, which made a
     * freshly switched-on row look off until the page was rebuilt.
     */
    static class Toggle extends CompoundButton {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float position;
        private ValueAnimator animator;

        Toggle(Context c) {
            super(c);
            setBackground(null);
            setButtonDrawable(null);
            setText(null);
            setPadding(0, 0, 0, 0);
            setMinimumWidth(0);
            setMinWidth(0);
            setMinimumHeight(0);
            setMinHeight(0);
            setClickable(true);
            setFocusable(true);
            position = isChecked() ? 1f : 0f;
        }

        @Override
        public void setChecked(boolean checked) {
            boolean changed = isChecked() != checked;
            super.setChecked(checked);
            float target = checked ? 1f : 0f;
            if (changed && isAttachedToWindow()) {
                if (animator != null) {
                    animator.cancel();
                }
                animator = ValueAnimator.ofFloat(position, target);
                animator.setDuration(150);
                animator.setInterpolator(new DecelerateInterpolator());
                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        position = (float) animation.getAnimatedValue();
                        invalidate();
                    }
                });
                animator.start();
            } else {
                position = target;
                invalidate();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int size = Theme.dp(getContext(), 48);
            setMeasuredDimension(resolveSize(size, widthMeasureSpec),
                    resolveSize(size, heightMeasureSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float width = getWidth();
            float height = getHeight();
            float trackWidth = Theme.dp(getContext(), 44);
            float trackHeight = Theme.dp(getContext(), 24);
            float left = (width - trackWidth) / 2f;
            float top = (height - trackHeight) / 2f;
            rect.set(left, top, left + trackWidth, top + trackHeight);
            paint.setColor(isChecked() ? Theme.accent
                    : Theme.alpha(Theme.muted, Theme.dark ? 0.28f : 0.32f));
            canvas.drawRoundRect(rect, trackHeight / 2f, trackHeight / 2f, paint);
            float knob = Theme.dp(getContext(), 18);
            float centerX = left + trackHeight / 2f
                    + position * (trackWidth - trackHeight);
            paint.setColor(isChecked() ? Theme.onAccent : Theme.faint);
            canvas.drawCircle(centerX, height / 2f, knob / 2f, paint);
        }
    }

    /** A quiet section lead with an optional action on the right. */
    public static LinearLayout sectionHeader(Context c, String title, String action,
                                             View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setPadding(0, Theme.dp(c, 24), 0, Theme.dp(c, 8));
        TextView label = display(c, title, Theme.T_SECTION, Theme.text);
        label.setTypeface(Theme.medium());
        oneLine(label, 14, Theme.T_SECTION);
        r.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && click != null) {
            TextView a = link(c, action, Theme.action, click);
            a.setPadding(Theme.dp(c, 8), Theme.dp(c, 4), 0, Theme.dp(c, 4));
            r.addView(a);
        }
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

    /** Empty state: a small icon, a clear message, and an optional quiet action. */
    public static LinearLayout empty(Context c, String title, String text,
                                     String action, View.OnClickListener click) {
        return empty(c, R.drawable.ic_list, title, text, action, click);
    }

    public static LinearLayout empty(Context c, int iconRes, String title, String text,
                                     String action, View.OnClickListener click) {
        LinearLayout box = card(c);
        box.setGravity(Gravity.CENTER);
        box.setPadding(Theme.dp(c, 16), Theme.dp(c, 24), Theme.dp(c, 16), Theme.dp(c, 24));
        ImageView icon = icon(c, iconRes, Theme.faint, 24);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                Theme.dp(c, 24), Theme.dp(c, 24));
        iconParams.bottomMargin = Theme.dp(c, 8);
        box.addView(icon, iconParams);
        TextView head = text(c, title, Theme.T_BODY, Theme.text, true);
        head.setGravity(Gravity.CENTER);
        box.addView(head);
        if (text != null && !text.isEmpty()) {
            TextView sub = muted(c, text, Theme.T_META);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, Theme.dp(c, 8), 0, 0);
            box.addView(sub);
        }
        if (action != null && click != null) {
            TextView button = secondary(c, action, click);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.topMargin = Theme.dp(c, 16);
            box.addView(button, p);
        }
        return box;
    }

    /** Primary quick action used above the tab bar. */
    public static ImageView fab(Context c, String label, View.OnClickListener click) {
        ImageView button = new ImageView(c);
        button.setImageResource(R.drawable.ic_add);
        button.setColorFilter(Theme.onAccent);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setBackground(shape(c, Theme.accent, 28, null));
        button.setContentDescription(label);
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(click);
        button.setElevation(Theme.dp(c, 4));
        button.setLayoutParams(new FrameLayout.LayoutParams(
                Theme.dp(c, 56), Theme.dp(c, 56)));
        press(button);
        return button;
    }

    // --------------------------------------------------------------- feedback

    /** Standard press feedback: a short dim, nothing that moves the layout. */
    public static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().alpha(0.72f).setDuration(90).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().alpha(1f).setDuration(150).start();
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

    /** Fills the check, confirms with a light haptic, then runs the action. */
    public static void celebrateCheck(final TextView box, final Runnable after) {
        box.setText("\u2713");
        box.setTextColor(Theme.readableOn(Theme.good));
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(box.getContext(), Theme.RADIUS_CHIP));
        shape.setColor(Theme.good);
        box.setBackground(shape);
        haptic(box);
        if (after != null) {
            box.postDelayed(after, 140);
        }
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

    /** Savings bar: fills as the amount saved grows toward the goal. */
    public static View progressSaved(Context c, long saved, long goal, int color, int heightDp) {
        long gap = goal > 0 ? Math.max(0L, goal - saved) : 0L;
        return progress(c, gap, goal, color, heightDp);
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

        /**
         * Drawn immediately. The earlier version animated from zero on attach,
         * which left every bar on the start screen empty.
         */
        void set(float value, int fillColor, int trackColor) {
            fraction = Math.max(0f, Math.min(1f, value));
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
