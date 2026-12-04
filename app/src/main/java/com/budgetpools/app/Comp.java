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

    /** A page that scrolls, with the app's 16 dp gutter and 6 dp rhythm. */
    public static ScrollView page(Context c, LinearLayout col) {
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(Theme.bg);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        col.setPadding(Theme.dp(c, 16), Theme.dp(c, 18), Theme.dp(c, 16), Theme.dp(c, 26));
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
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(bold ? Theme.medium() : Theme.sans());
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Serif display for screen titles, section leads and the money figures. */
    public static TextView display(Context c, String value, float size, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Theme.serif());
        t.setIncludeFontPadding(false);
        Theme.tabular(t);
        return t;
    }

    public static TextView title(Context c, String value) {
        TextView t = display(c, value, Theme.T_TITLE, Theme.text);
        // One line; it shrinks to fit and truncates only when even the smallest
        // step cannot hold the word (a doubled text size next to a header action).
        oneLine(t, 17, Theme.T_TITLE);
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
            view.setAutoSizeTextTypeUniformWithConfiguration(Math.round(minSp),
                    Math.round(maxSp), 1, TypedValue.COMPLEX_UNIT_SP);
        }
    }

    public static TextView heading(Context c, String value) {
        return display(c, value, Theme.T_HEADING, Theme.text);
    }

    /**
     * Page header: the title on the same line box on every screen, with an
     * optional action that keeps its 48 dp touch target.
     */
    public static LinearLayout header(Context c, String value, String action,
                                      View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 46));
        TextView t = title(c, value);
        t.setPadding(0, 0, Theme.dp(c, 12), 0);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null && click != null) {
            r.addView(link(c, action, Theme.muted, click));
        }
        return r;
    }

    /** Small label used above sections and inside cards. */
    public static TextView section(Context c, String value) {
        return text(c, value, Theme.T_LABEL, Theme.muted, true);
    }

    public static TextView muted(Context c, String value, float size) {
        return text(c, value, size, Theme.muted, false);
    }

    public static TextView money(Context c, String value, float size, int color, boolean bold) {
        TextView t = display(c, value, size, color);
        if (bold) {
            t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        }
        Theme.tabular(t);
        return t;
    }

    /** Label above a value, used in the overview rows. */
    public static LinearLayout stat(Context c, String label, String value, int color) {
        LinearLayout box = col(c);
        TextView l = text(c, label, Theme.T_LABEL, Theme.muted, true);
        l.setSingleLine(true);
        l.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(l);
        TextView v = display(c, value, Theme.T_HEADING, color);
        v.setPadding(0, Theme.dp(c, 3), Theme.dp(c, 4), 0);
        // Shrink before truncating, and keep the currency symbol when it has to.
        oneLine(v, 12, Theme.T_HEADING);
        box.addView(v);
        return box;
    }

    public static TextView label(Context c, String value) {
        TextView t = text(c, value, Theme.T_LABEL, Theme.muted, false);
        t.setPadding(0, Theme.dp(c, 14), 0, Theme.dp(c, 6));
        return t;
    }

    /** A label with the same rhythm plus a visible required marker. */
    public static LinearLayout requiredLabel(Context c, String value) {
        LinearLayout row = row(c);
        row.setPadding(0, Theme.dp(c, 16), 0, Theme.dp(c, 6));
        row.addView(text(c, value, Theme.T_LABEL, Theme.muted, false));
        TextView mark = text(c, "*", Theme.T_META, Theme.action, true);
        mark.setPadding(Theme.dp(c, 3), 0, 0, 0);
        row.addView(mark);
        return row;
    }

    // ---------------------------------------------------------------- surfaces

    /** A quiet plate with soft corners and no shadow. */
    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(c, Theme.surface, Theme.RADIUS_CARD, Theme.lineSoft));
        l.setPadding(Theme.dp(c, 14), Theme.dp(c, 14), Theme.dp(c, 14), Theme.dp(c, 14));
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
        TextView t = text(c, value, Theme.T_BODY, Theme.onAction, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.accent, Theme.RADIUS_CONTROL, null));
        t.setMinHeight(Theme.dp(c, 50));
        t.setPadding(Theme.dp(c, 24), Theme.dp(c, 13), Theme.dp(c, 24), Theme.dp(c, 13));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView secondary(Context c, String value, View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_CONTROL, Theme.text, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.raised, Theme.RADIUS_CONTROL, Theme.line));
        t.setMinHeight(Theme.dp(c, 46));
        t.setPadding(Theme.dp(c, 16), Theme.dp(c, 11), Theme.dp(c, 16), Theme.dp(c, 11));
        t.setClickable(true);
        t.setOnClickListener(click);
        press(t);
        return t;
    }

    public static TextView link(Context c, String value, int color, View.OnClickListener click) {
        TextView t = text(c, value, Theme.T_META, color, true);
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
        TextView t = text(c, value, Theme.T_CONTROL, active ? Theme.onAccent : Theme.text, active);
        t.setGravity(Gravity.CENTER);
        t.setSelected(active);
        t.setBackground(shape(c, active ? Theme.accent : Theme.raised,
                Theme.RADIUS_CHIP, active ? null : Theme.line));
        t.setMinHeight(Theme.dp(c, 46));
        t.setPadding(Theme.dp(c, 13), Theme.dp(c, 9), Theme.dp(c, 13), Theme.dp(c, 9));
        if (click != null) {
            t.setClickable(true);
            t.setOnClickListener(click);
            press(t);
        }
        return t;
    }

    /** Restrained status label: a hairline capsule, no coloured fill. */
    public static TextView badge(Context c, String value, int color) {
        TextView t = text(c, value, Theme.T_LABEL, color, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(c, Theme.alpha(color, 0.10f), Theme.RADIUS_CHIP,
                Theme.alpha(color, 0.45f)));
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
        private int selected;
        private int accentColor;

        public Segment(Context c, String[] options, int selected, final OnSelect callback) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackground(shape(c, android.graphics.Color.TRANSPARENT,
                    Theme.RADIUS_CONTROL, Theme.line));
            setPadding(Theme.dp(c, 3), Theme.dp(c, 3), Theme.dp(c, 3), Theme.dp(c, 3));
            this.selected = selected;
            this.accentColor = Theme.accent;
            views = new TextView[options.length];
            for (int i = 0; i < options.length; i++) {
                final int index = i;
                float optionSize = options.length > 3 ? 12.5f : 13f;
                TextView option = text(c, options[i], optionSize, Theme.muted, false);
                option.setGravity(Gravity.CENTER);
                option.setMinHeight(Theme.dp(c, 44));
                option.setPadding(0, Theme.dp(c, 9), 0, Theme.dp(c, 9));
                oneLine(option, 10, optionSize);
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

        /** Lets a screen tint the selected pill without changing the component. */
        public void setAccent(int color) {
            accentColor = color;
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
                views[i].setTextColor(active ? Theme.onAction : Theme.muted);
                views[i].setTypeface(active ? Theme.medium() : Theme.sans());
                views[i].setBackground(active
                        ? shape(getContext(), accentColor, Theme.RADIUS_CONTROL, null) : null);
            }
        }
    }

    // ------------------------------------------------------------------ inputs

    public static EditText field(Context c, String value, String hint, int inputType) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint(hint == null ? "" : hint);
        e.setInputType(inputType);
        e.setTextSize(Theme.T_BODY);
        e.setSingleLine(true);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.faint);
        e.setBackground(shape(c, Theme.raised, Theme.RADIUS_CHIP, Theme.line));
        e.setPadding(Theme.dp(c, 14), Theme.dp(c, 12), Theme.dp(c, 14), Theme.dp(c, 12));
        e.setSelectAllOnFocus(true);
        return e;
    }

    public static EditText amount(Context c, String value) {
        EditText e = field(c, value, "0,00",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        formatOnBlur(e);
        return e;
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

    /** Banking-style amount input: centred, large, serif, no box. */
    public static EditText amountCenter(Context c, String value) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setHint("0");
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setTextSize(Theme.T_FIGURE);
        e.setTypeface(Theme.serif());
        Theme.tabular(e);
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.alpha(Theme.text, 0.25f));
        e.setBackground(null);
        e.setGravity(Gravity.CENTER);
        e.setSingleLine(true);
        e.setSelectAllOnFocus(true);
        e.setPadding(0, Theme.dp(c, 6), 0, Theme.dp(c, 6));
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
        r.setMinimumHeight(Theme.dp(c, 54));
        r.setPadding(Theme.dp(c, 14), Theme.dp(c, 12), Theme.dp(c, 10), Theme.dp(c, 12));
        r.addView(text(c, title, Theme.T_BODY, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = text(c, value, Theme.T_META, Theme.muted, false);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setPadding(Theme.dp(c, 8), 0, Theme.dp(c, 2), 0);
            v.setMaxWidth(Theme.dp(c, 170));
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
        TextView t = text(c, "\u203A", 18, Theme.faint, false);
        t.setPadding(Theme.dp(c, 6), 0, 0, 0);
        return t;
    }

    /** A clickable row with a wrapping explanatory line below its title. */
    public static LinearLayout settingNote(Context c, String title, String note,
                                           View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setMinimumHeight(Theme.dp(c, 54));
        r.setPadding(Theme.dp(c, 14), Theme.dp(c, 12), Theme.dp(c, 10), Theme.dp(c, 12));
        LinearLayout texts = col(c);
        texts.addView(text(c, title, Theme.T_BODY, Theme.text, false));
        TextView n = muted(c, note, Theme.T_META);
        n.setPadding(0, Theme.dp(c, 3), 0, 0);
        texts.addView(n);
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(chevron(c));
        r.setClickable(true);
        r.setOnClickListener(click);
        press(r);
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
        box.setPadding(Theme.dp(c, 14), Theme.dp(c, 10), Theme.dp(c, 10), Theme.dp(c, 10));
        LinearLayout top = row(c);
        top.addView(text(c, title, Theme.T_BODY, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(switchView(c, checked, listener));
        box.addView(top);
        if (description != null && !description.isEmpty()) {
            TextView d = muted(c, description, Theme.T_META);
            d.setPadding(0, Theme.dp(c, 3), Theme.dp(c, 12), 0);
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
        // An off switch still has to look usable, so the track keeps a visible
        // neutral instead of fading into the card.
        toggle.setTrackTintList(ColorStateList.valueOf(checked ? Theme.accent
                : Theme.alpha(Theme.muted, Theme.dark ? 0.34f : 0.42f)));
        toggle.setOnCheckedChangeListener(listener);
        return toggle;
    }

    /**
     * A section lead: label, then a hairline to the edge, then the action.
     * Replaces the separate section heading and keeps one rule for all screens.
     */
    public static LinearLayout sectionHeader(Context c, String title, String action,
                                             View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setPadding(0, Theme.dp(c, 22), 0, Theme.dp(c, 6));
        TextView label = section(c, title);
        label.setSingleLine(true);
        r.addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View line = new View(c);
        line.setBackgroundColor(Theme.lineSoft);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                0, Math.max(1, Theme.dp(c, 1)), 1f);
        lineParams.leftMargin = Theme.dp(c, 10);
        lineParams.rightMargin = Theme.dp(c, 10);
        r.addView(line, lineParams);
        if (action != null && click != null) {
            TextView a = link(c, action, Theme.action, click);
            a.setPadding(Theme.dp(c, 4), 0, 0, Theme.dp(c, 4));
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

    /** Empty state: what is missing, what fills it, and one action. No decoration. */
    public static LinearLayout empty(Context c, String title, String text,
                                     String action, View.OnClickListener click) {
        LinearLayout box = card(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(Theme.dp(c, 20), Theme.dp(c, 20), Theme.dp(c, 20), Theme.dp(c, 20));
        TextView head = display(c, title, Theme.T_HEADING, Theme.text);
        head.setGravity(Gravity.CENTER);
        box.addView(head);
        if (text != null && !text.isEmpty()) {
            TextView sub = muted(c, text, Theme.T_META);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, Theme.dp(c, 4), 0, 0);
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

    // --------------------------------------------------------------- feedback

    /** Standard press feedback: a short dim, nothing that moves the layout. */
    public static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().alpha(0.7f).setDuration(90).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().alpha(1f).setDuration(140).start();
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

    /** Fade and lift a block in; delay keeps a short list from arriving at once. */
    public static void reveal(View v, int delayMs) {
        v.setAlpha(0f);
        v.setTranslationY(Theme.dp(v.getContext(), 6));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /** Reveal a whole block and its direct children, staggered by 35 ms. */
    public static void revealList(final ViewGroup group) {
        group.setAlpha(0f);
        group.animate().alpha(1f).setDuration(160).start();
        for (int i = 0; i < group.getChildCount(); i++) {
            final View child = group.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(Theme.dp(group.getContext(), 5));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(40L + i * 35L)
                    .setDuration(200)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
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
            float radius = Theme.dp(getContext(), 1.5f);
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
