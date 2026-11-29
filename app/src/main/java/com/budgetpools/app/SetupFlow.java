package com.budgetpools.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Three-step start: language and name, income, pools. */
public class SetupFlow {

    static final int STEPS = 3;

    static class Draft {
        String name = "";
        String incomeMode = "fixed";
        long income;
        List<Pool> pools = new ArrayList<Pool>();
    }

    private static class Row {
        EditText name;
        EditText amount;
    }

    private static Draft draft;
    private static int lastStep;
    private static EditText nameField;
    private static EditText incomeField;
    private static final List<Row> rows = new ArrayList<Row>();

    static void reset() {
        draft = null;
        lastStep = 0;
        nameField = null;
        incomeField = null;
        rows.clear();
    }

    static int resumeStep() {
        return lastStep;
    }

    private static Draft draft(MainActivity a) {
        if (draft == null) {
            draft = new Draft();
            draft.name = Prefs.name(a);
            draft.income = Prefs.incomeAmount(a);
            draft.incomeMode = Prefs.incomeMode(a);
        }
        return draft;
    }

    static View build(final MainActivity a, final int step) {
        final Draft d = draft(a);
        lastStep = step;

        LinearLayout content = Comp.col(a);
        content.setPadding(Theme.dp(a, 24), Theme.dp(a, 28), Theme.dp(a, 24), Theme.dp(a, 16));

        // Schritt-Dots oben
        LinearLayout dotsRow = Comp.row(a);
        dotsRow.setPadding(0, 0, 0, Theme.dp(a, 20));
        for (int i = 0; i < STEPS; i++) {
            View dot = new View(a);
            boolean done = i <= step;
            android.graphics.drawable.GradientDrawable dShape =
                    new android.graphics.drawable.GradientDrawable();
            dShape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dShape.setColor(done ? Theme.accent : Theme.raised);
            int dotSize = i == step ? Theme.dp(a, 10) : Theme.dp(a, 7);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotParams.rightMargin = Theme.dp(a, 7);
            dotParams.gravity = android.view.Gravity.CENTER_VERTICAL;
            dot.setBackground(dShape);
            dot.setLayoutParams(dotParams);
            dotsRow.addView(dot);
        }
        content.addView(dotsRow);

        int titleRes = step == 0 ? R.string.setup_title
                : step == 1 ? R.string.setup_step_income
                : R.string.setup_step_pools;
        content.addView(Comp.title(a, a.getString(titleRes)));
        content.addView(Comp.spacer(a, 22));

        if (step == 0) {
            buildProfile(a, content, d);
        } else if (step == 1) {
            buildIncome(a, content, d);
        } else {
            buildPools(a, content, d);
        }

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(content);

        LinearLayout footer = Comp.col(a);
        footer.setBackgroundColor(Color.TRANSPARENT);
        footer.setPadding(Theme.dp(a, 24), Theme.dp(a, 10), Theme.dp(a, 24), Theme.dp(a, 24));

        TextView primary = Comp.primary(a, a.getString(step == STEPS - 1
                ? R.string.setup_finish : R.string.setup_next), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                capture(a, step);
                if (step == STEPS - 1) {
                    apply(a);
                    a.finishSetup();
                } else {
                    a.startSetup(step + 1);
                }
            }
        });
        footer.addView(primary, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout links = Comp.row(a);
        links.setGravity(Gravity.CENTER);
        links.setPadding(0, Theme.dp(a, 10), 0, 0);
        if (step > 0) {
            links.addView(Comp.link(a, a.getString(R.string.setup_back), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, step);
                            a.startSetup(step - 1);
                        }
                    }));
        }
        if (Prefs.onboarded(a)) {
            TextView cancelLink = Comp.link(a, a.getString(R.string.action_cancel), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.finishSetup();
                        }
                    });
            cancelLink.setPadding(Theme.dp(a, 18), Theme.dp(a, 6), Theme.dp(a, 4), Theme.dp(a, 6));
            links.addView(cancelLink);
        } else {
            TextView skipLink = Comp.link(a, a.getString(R.string.setup_skip), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, step);
                            apply(a);
                            a.finishSetup();
                        }
                    });
            skipLink.setPadding(Theme.dp(a, 18), Theme.dp(a, 6), Theme.dp(a, 4), Theme.dp(a, 6));
            links.addView(skipLink);
        }
        LinearLayout.LayoutParams linksParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footer.addView(links, linksParams);

        LinearLayout foreground = Comp.col(a);
        foreground.setBackgroundColor(Color.TRANSPARENT);
        foreground.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        foreground.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(Theme.bg);
        root.addView(new WaveBackgroundView(a), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(foreground, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        animateEntrance(a, content, footer);
        return root;
    }

    private static void animateEntrance(Context c, LinearLayout content, LinearLayout footer) {
        PathInterpolator ease = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
        int delay = 0;
        for (int i = 0; i < content.getChildCount(); i++) {
            View child = content.getChildAt(i);
            if (child.getLayoutParams() != null && child.getLayoutParams().height > 0
                    && child.getClass() == View.class) {
                continue;
            }
            child.setAlpha(0f);
            child.setTranslationY(Theme.dp(c, 16));
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(500)
                    .setStartDelay(delay)
                    .setInterpolator(ease)
                    .withLayer()
                    .start();
            delay = Math.min(delay + 35, 180);
        }
        footer.setAlpha(0f);
        footer.setTranslationY(Theme.dp(c, 16));
        footer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .setStartDelay(Math.min(delay, 180))
                .setInterpolator(ease)
                .withLayer()
                .start();
    }

    /** Subtle slow dark-blue wave background for the setup flow. */
    private static class WaveBackgroundView extends View {
        private final Paint paint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path1 = new Path();
        private final Path path2 = new Path();
        private float phase = 0f;
        private ValueAnimator animator;

        WaveBackgroundView(Context c) {
            super(c);
            paint1.setStyle(Paint.Style.FILL);
            paint1.setColor(Theme.dark ? 0x240B2554 : 0x120D2D66);
            paint2.setStyle(Paint.Style.FILL);
            paint2.setColor(Theme.dark ? 0x1A071838 : 0x0B081F4A);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (animator == null) {
                animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
                animator.setDuration(24000L);
                animator.setRepeatCount(ValueAnimator.INFINITE);
                animator.setRepeatMode(ValueAnimator.RESTART);
                animator.setInterpolator(new LinearInterpolator());
                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        phase = (float) animation.getAnimatedValue();
                        invalidate();
                    }
                });
            }
            animator.start();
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
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            drawWave(canvas, path1, paint1, w, h, h * 0.78f, Theme.dp(getContext(), 13), 1.2f, phase);
            drawWave(canvas, path2, paint2, w, h, h * 0.85f, Theme.dp(getContext(), 9), 1.6f, -phase * 0.75f + 1.4f);
        }

        private void drawWave(Canvas canvas, Path path, Paint paint, int w, int h,
                              float baseY, float amp, float cycles, float offset) {
            path.reset();
            path.moveTo(0f, h);
            int step = Math.max(8, w / 48);
            for (int x = 0; x <= w + step; x += step) {
                float norm = Math.min(1f, x / (float) w);
                double angle = norm * Math.PI * 2.0 * cycles + offset;
                float y = baseY + (float) Math.sin(angle) * amp;
                path.lineTo(Math.min(x, w), y);
            }
            path.lineTo(w, h);
            path.close();
            canvas.drawPath(path, paint);
        }
    }

    // ------------------------------------------------------------------ step 1

    private static void buildProfile(final MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Comp.label(a, a.getString(R.string.settings_language)));
        LinearLayout langs = Comp.row(a);
        final String[] codes = {"de", "en", "pl"};
        final String[] names = {"Deutsch", "English", "Polski"};
        for (int i = 0; i < codes.length; i++) {
            final String code = codes[i];
            TextView chip = Comp.chip(a, names[i], code.equals(Prefs.lang(a)),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, 0);
                            Prefs.setLang(a, code);
                            a.applyLanguage();
                        }
                    });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Theme.dp(a, 6);
            langs.addView(chip, params);
        }
        col.addView(langs);

        col.addView(Comp.label(a, a.getString(R.string.setup_name_hint)));
        nameField = Comp.field(a, d.name, a.getString(R.string.setup_name_hint),
                InputType.TYPE_CLASS_TEXT);
        nameField.setTextSize(20);
        col.addView(nameField);

        final LinearLayout currencyRow = Comp.settingFlat(a,
                a.getString(R.string.settings_currency),
                Money.code() + "  " + Money.symbol(Money.code()), null);
        currencyRow.addView(Comp.text(a, "\u203A", 20, Theme.faint, false));
        currencyRow.setClickable(true);
        currencyRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String[] codes = Money.CODES;
                String[] items = new String[codes.length];
                int selected = 0;
                for (int i = 0; i < codes.length; i++) {
                    items[i] = codes[i] + "   " + Money.symbol(codes[i]);
                    if (codes[i].equals(Prefs.currency(a))) {
                        selected = i;
                    }
                }
                Dlg.choose(a, a.getString(R.string.currency_dialog_title), items, selected,
                        new Dlg.IndexResult() {
                            @Override
                            public void onIndex(int index) {
                                capture(a, 0);
                                Prefs.setCurrency(a, codes[index]);
                                Money.configure(a);
                                a.applyLookAndFeel();
                            }
                        });
            }
        });
        col.addView(currencyRow);

        final LinearLayout monthRow = Comp.settingFlat(a,
                a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)), null);
        monthRow.addView(Comp.text(a, "\u203A", 20, Theme.faint, false));
        monthRow.setClickable(true);
        monthRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String[] items = new String[31];
                for (int i = 1; i <= 31; i++) {
                    items[i - 1] = a.getString(R.string.settings_month_start_value, i);
                }
                Dlg.choose(a, a.getString(R.string.month_day_title), items,
                        Prefs.monthStart(a) - 1, new Dlg.IndexResult() {
                            @Override
                            public void onIndex(int index) {
                                capture(a, 0);
                                Prefs.setMonthStart(a, index + 1);
                                a.startSetup(0);
                            }
                        });
            }
        });
        col.addView(monthRow);
    }

    // ------------------------------------------------------------------ step 2

    private static void buildIncome(final MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Comp.label(a, a.getString(R.string.settings_income_amount)));
        incomeField = Comp.amount(a, d.income > 0 ? Money.plain(d.income) : "");
        incomeField.setTextSize(26);
        col.addView(incomeField);

        col.addView(Comp.label(a, a.getString(R.string.setup_income_mode)));
        LinearLayout chips = Comp.row(a);
        final TextView fixed = Comp.chip(a, a.getString(R.string.settings_income_fixed),
                "fixed".equals(d.incomeMode), null);
        final TextView manual = Comp.chip(a, a.getString(R.string.settings_income_manual),
                !"fixed".equals(d.incomeMode), null);
        fixed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.incomeMode = "fixed";
                style(a, fixed, true);
                style(a, manual, false);
            }
        });
        manual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.incomeMode = "manual";
                style(a, fixed, false);
                style(a, manual, true);
            }
        });
        LinearLayout.LayoutParams fixedParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fixedParams.rightMargin = Theme.dp(a, 6);
        chips.addView(fixed, fixedParams);
        chips.addView(manual);
        col.addView(chips);

        TextView hint = Comp.muted(a, a.getString("fixed".equals(d.incomeMode)
                ? R.string.setup_income_fixed_hint : R.string.setup_income_manual_hint, 
                Prefs.monthStart(a)), 12);
        hint.setPadding(0, Theme.dp(a, 14), 0, 0);
        col.addView(hint);
    }

    private static void style(MainActivity a, TextView chip, boolean active) {
        chip.setTextColor(active ? Theme.onAccent : Theme.text);
        chip.setBackground(Comp.shape(a, active ? Theme.accent : Theme.raised, 20,
                active ? null : Theme.line));
        chip.setTypeface(active ? android.graphics.Typeface.DEFAULT_BOLD
                : android.graphics.Typeface.DEFAULT);
    }

    // ------------------------------------------------------------------ step 3

    private static void buildPools(final MainActivity a, LinearLayout col, final Draft d) {
        rows.clear();
        if (d.pools.isEmpty()) {
            d.pools.add(new Pool());
            d.pools.add(new Pool());
        }
        final List<Pool> models = d.pools;
        for (int i = 0; i < models.size(); i++) {
            final Pool model = models.get(i);
            Row row = new Row();
            row.name = Comp.field(a, model.name, a.getString(R.string.field_name),
                    InputType.TYPE_CLASS_TEXT);
            row.amount = Comp.amount(a, model.budget > 0 ? Money.plain(model.budget) : "");
            LinearLayout line = Comp.row(a);
            line.setPadding(0, Theme.dp(a, 6), 0, 0);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f);
            nameParams.rightMargin = Theme.dp(a, 8);
            line.addView(row.name, nameParams);
            line.addView(row.amount, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(line);
            rows.add(row);
        }

        final TextView sum = Comp.muted(a, "", 12);
        sum.setPadding(0, Theme.dp(a, 12), 0, 0);
        col.addView(sum);
        final Runnable update = new Runnable() {
            @Override
            public void run() {
                long total = 0;
                for (Row r : rows) {
                    Long value = Sheets.parse(r.amount);
                    total += value == null ? 0 : Math.max(0, value);
                }
                long income = d.income;
                if (income > 0) {
                    sum.setText(a.getString(R.string.setup_pools_sum,
                            Money.format(total), Money.format(income)));
                } else {
                    sum.setText(Money.format(total));
                }
            }
        };
        for (Row r : rows) {
            r.amount.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    update.run();
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }
        update.run();

        TextView add = Comp.secondary(a, a.getString(R.string.setup_add_pool),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        capture(a, 2);
                        d.pools.add(new Pool());
                        a.startSetup(2);
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Theme.dp(a, 14);
        col.addView(add, addParams);
    }

    // ---------------------------------------------------------------- capture

    private static void capture(MainActivity a, int step) {
        Draft d = draft(a);
        if (step == 0) {
            if (nameField != null) {
                d.name = nameField.getText().toString().trim();
            }
        } else if (step == 1) {
            if (incomeField != null) {
                Long cents = Sheets.parse(incomeField);
                d.income = cents == null ? 0 : cents;
            }
        } else if (step == 2) {
            d.pools.clear();
            for (Row row : rows) {
                Pool pool = new Pool();
                pool.name = row.name.getText().toString().trim();
                Long cents = Sheets.parse(row.amount);
                pool.budget = cents == null ? 0 : Math.max(0, cents);
                d.pools.add(pool);
            }
        }
        lastStep = step;
    }

    // ------------------------------------------------------------------ apply

    private static void apply(MainActivity a) {
        Draft d = draft(a);
        Prefs.setName(a, d.name);
        Prefs.setIncomeMode(a, d.incomeMode);
        Prefs.setIncomeAmount(a, d.income);

        boolean first = a.db.poolCount() == 0;
        int index = 0;
        for (Pool p : d.pools) {
            if (p.name.isEmpty() || p.budget <= 0) {
                continue;
            }
            p.balance = p.budget;
            p.rollover = -1;
            p.color = Theme.poolColors(index++);
            a.db.insertPool(p);
        }

        Prefs.setOnboarded(a, true);
        if (first) {
            Prefs.setLastMonth(a, MonthEngine.currentKey(a));
        }
        Reminders.schedule(a);
        reset();
    }
}
