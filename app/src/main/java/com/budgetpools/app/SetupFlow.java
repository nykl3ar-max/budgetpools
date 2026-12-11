package com.budgetpools.app;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Three-step start: you, income, pools. */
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
    private static String pendingPoolFocus;
    private static final List<Row> rows = new ArrayList<Row>();

    static void reset() {
        draft = null;
        lastStep = 0;
        nameField = null;
        incomeField = null;
        pendingPoolFocus = null;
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
            if (Prefs.onboarded(a)) {
                // Reopening the setup edits the existing pools; it must not create
                // a second copy of every row on the next "Finish".
                draft.pools.addAll(a.db.pools());
            }
        }
        return draft;
    }

    static View build(final MainActivity a, final int step, final int direction) {
        final Draft d = draft(a);
        lastStep = step;

        LinearLayout content = Comp.col(a);
        content.setPadding(Theme.dp(a, 20), Theme.dp(a, 24), Theme.dp(a, 20), Theme.dp(a, 12));

        // The progress counter is enough context; system Back and the footer
        // already provide navigation.
        LinearLayout masthead = Comp.row(a);
        masthead.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        String counter = a.getString(R.string.setup_counter, step + 1, STEPS);
        masthead.addView(Comp.text(a, counter, Theme.T_LABEL, Theme.faint, true));
        content.addView(masthead);

        // The path: three hairlines that fill as steps are completed.
        LinearLayout progress = Comp.row(a);
        progress.setPadding(0, Theme.dp(a, 16), 0, Theme.dp(a, 24));
        final View[] segments = new View[STEPS];
        for (int i = 0; i < STEPS; i++) {
            View segment = new View(a);
            segment.setBackgroundColor(i <= step ? Theme.accent : Theme.line);
            segments[i] = segment;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, Math.max(1, Theme.dp(a, 2)), 1f);
            if (i < STEPS - 1) {
                params.rightMargin = Theme.dp(a, 8);
            }
            progress.addView(segment, params);
        }
        content.addView(progress);

        int titleRes = step == 0 ? R.string.setup_hello
                : step == 1 ? R.string.setup_income_title
                : R.string.setup_pools_title;
        int descRes = step == 0 ? R.string.setup_profile_desc
                : step == 1 ? R.string.setup_income_desc
                : R.string.setup_pools_desc;
        content.addView(Comp.title(a, a.getString(titleRes)));
        TextView description = Comp.muted(a, a.getString(descRes), Theme.T_BODY);
        description.setLineSpacing(Theme.dp(a, 3), 1f);
        description.setPadding(0, Theme.dp(a, 8), 0, 0);
        content.addView(description);
        content.addView(Comp.spacer(a, 18));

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
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setBackgroundColor(Theme.bg);
        scroll.addView(content);

        LinearLayout footer = Comp.col(a);
        footer.setBackgroundColor(Theme.bg);
        footer.setPadding(Theme.dp(a, 20), Theme.dp(a, 8), Theme.dp(a, 20), Theme.dp(a, 16));
        footer.addView(Comp.divider(a), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1))));

        TextView primary = Comp.primary(a, a.getString(step == STEPS - 1
                ? R.string.setup_finish : R.string.setup_next), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (step == 1 && !validateIncome(a)) {
                    return;
                }
                if (step == 2 && !validatePools(a)) {
                    return;
                }
                capture(a, step);
                if (step == STEPS - 1) {
                    apply(a);
                    a.finishSetup();
                } else {
                    a.startSetup(step + 1);
                }
            }
        });
        LinearLayout.LayoutParams primaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        primaryParams.topMargin = Theme.dp(a, 16);
        footer.addView(primary, primaryParams);

        LinearLayout links = Comp.row(a);
        links.setGravity(Gravity.CENTER);
        links.setPadding(0, Theme.dp(a, 4), 0, 0);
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
            if (step > 0) {
                links.addView(new View(a), new LinearLayout.LayoutParams(Theme.dp(a, 8), 1));
            }
            TextView cancelLink = Comp.link(a, a.getString(R.string.action_cancel), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.finishSetup();
                        }
                    });
            cancelLink.setPadding(Theme.dp(a, 16), Theme.dp(a, 8), Theme.dp(a, 4), Theme.dp(a, 8));
            links.addView(cancelLink);
        } else if (step == 0) {
            // "Skip" belongs to the welcome step. The later steps offer their
            // own "later" path, so an accidental tap cannot discard income/pools.
            TextView skipLink = Comp.link(a, a.getString(R.string.setup_skip), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, step);
                            applySettingsOnly(a);
                            a.finishSetup();
                        }
                    });
            skipLink.setPadding(Theme.dp(a, 16), Theme.dp(a, 8), Theme.dp(a, 4), Theme.dp(a, 8));
            links.addView(skipLink);
        }
        footer.addView(links, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout foreground = Comp.col(a);
        foreground.setBackgroundColor(Theme.bg);
        foreground.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        foreground.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(Theme.bg);
        root.addView(foreground, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // A step arrives from the side it came from: forward slides in from the
        // right, back from the left, both with a short fade. The progress lines
        // then fill one after another.
        foreground.setAlpha(0f);
        foreground.setTranslationX(Theme.dp(a, direction >= 0 ? 26 : -26));
        foreground.animate().alpha(1f).translationX(0f)
                .setDuration(230)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        for (int i = 0; i < segments.length; i++) {
            final View segment = segments[i];
            final boolean filled = i <= step;
            segment.setScaleX(filled ? 0f : 1f);
            segment.setPivotX(0f);
            segment.animate().scaleX(1f)
                    .setStartDelay(90L + i * 55L)
                    .setDuration(filled ? 240 : 150)
                    .start();
        }
        return root;
    }

    // ------------------------------------------------------------------ step 1

    private static void buildProfile(final MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Comp.label(a, a.getString(R.string.setup_name)));
        nameField = Comp.field(a, d.name, a.getString(R.string.setup_name_hint),
                InputType.TYPE_CLASS_TEXT);
        nameField.setTextSize(Theme.T_HEADING);
        nameField.setContentDescription(a.getString(R.string.setup_name));
        col.addView(nameField);

        TextView nameNote = Comp.muted(a, a.getString(R.string.setup_name_note), Theme.T_META);
        nameNote.setPadding(0, Theme.dp(a, 8), 0, 0);
        col.addView(nameNote);

        LinearLayout monthRow = Comp.settingFlat(a,
                a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)), null);
        monthRow.addView(Comp.chevron(a));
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

        TextView later = Comp.muted(a, a.getString(R.string.setup_profile_hint), Theme.T_META);
        later.setPadding(0, Theme.dp(a, 16), 0, 0);
        col.addView(later);
    }

    // ------------------------------------------------------------------ step 2

    private static void buildIncome(final MainActivity a, LinearLayout col, final Draft d) {
        LinearLayout plate = Comp.col(a);
        plate.setBackground(Comp.shape(a, Theme.surface, Theme.RADIUS_CARD, null));
        plate.setPadding(Theme.dp(a, 16), Theme.dp(a, 12), Theme.dp(a, 16), Theme.dp(a, 12));
        plate.setGravity(Gravity.CENTER);

        incomeField = Comp.amountCenter(a, d.income > 0 ? Money.plain(d.income) : "");
        incomeField.setContentDescription(a.getString(R.string.setup_income_title));
        LinearLayout amountRow = Comp.row(a);
        amountRow.setGravity(Gravity.CENTER);
        amountRow.addView(incomeField);
        TextView euro = Comp.display(a, "\u20AC", Theme.T_HEADING, Theme.muted);
        euro.setPadding(Theme.dp(a, 8), 0, 0, 0);
        amountRow.addView(euro);
        plate.addView(amountRow);

        TextView optional = Comp.muted(a, a.getString(R.string.setup_income_optional), 11);
        optional.setPadding(0, Theme.dp(a, 4), 0, Theme.dp(a, 8));
        optional.setGravity(Gravity.CENTER);
        plate.addView(optional);
        col.addView(plate);

        col.addView(Comp.label(a, a.getString(R.string.setup_income_mode)));
        final TextView hint = Comp.muted(a, a.getString("fixed".equals(d.incomeMode)
                ? R.string.setup_income_fixed_hint
                : R.string.setup_income_manual_hint, Prefs.monthStart(a)), 12);
        hint.setPadding(0, Theme.dp(a, 8), 0, 0);

        Comp.Segment mode = new Comp.Segment(a, new String[]{
                a.getString(R.string.income_auto),
                a.getString(R.string.stat_manual)
        }, "fixed".equals(d.incomeMode) ? 0 : 1, new Comp.Segment.OnSelect() {
            @Override
            public void onSelect(int index) {
                d.incomeMode = index == 0 ? "fixed" : "manual";
                hint.setText(a.getString(index == 0
                                ? R.string.setup_income_fixed_hint
                                : R.string.setup_income_manual_hint,
                        Prefs.monthStart(a)));
            }
        }, true);
        col.addView(mode);
        col.addView(hint);

        if (!Prefs.onboarded(a)) {
            TextView later = Comp.link(a, a.getString(R.string.setup_income_later), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            d.income = 0;
                            incomeField.setText("");
                            a.startSetup(2);
                        }
                    });
            later.setPadding(0, Theme.dp(a, 16), 0, 0);
            col.addView(later);
        }
    }

    // ------------------------------------------------------------------ step 3

    private static void buildPools(final MainActivity a, LinearLayout col, final Draft d) {
        rows.clear();
        if (d.pools.isEmpty()) {
            d.pools.add(new Pool());
            d.pools.add(new Pool());
        }

        TextView intro = Comp.muted(a, a.getString(R.string.setup_pools_hint_short), 11);
        intro.setPadding(0, 0, 0, Theme.dp(a, 8));
        col.addView(intro);

        LinearLayout quick = Comp.row(a);
        String[] suggestions = {
                a.getString(R.string.preset_groceries),
                a.getString(R.string.preset_rent),
                a.getString(R.string.preset_leisure)
        };
        for (int i = 0; i < suggestions.length; i++) {
            final String suggestion = suggestions[i];
            TextView chip = Comp.chip(a, suggestion, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    fillPoolSuggestion(a, suggestion);
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < suggestions.length - 1) {
                params.rightMargin = Theme.dp(a, 8);
            }
            quick.addView(chip, params);
        }
        col.addView(quick);

        LinearLayout headers = Comp.row(a);
        headers.setPadding(Theme.dp(a, 24), Theme.dp(a, 16), 0, Theme.dp(a, 4));
        headers.addView(Comp.muted(a, a.getString(R.string.field_name), 11),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView budgetLabel = Comp.muted(a, a.getString(R.string.setup_pool_budget_label), 11);
        budgetLabel.setGravity(Gravity.END);
        headers.addView(budgetLabel, new LinearLayout.LayoutParams(
                Theme.dp(a, 84), ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(headers);

        final List<Pool> models = d.pools;
        for (int i = 0; i < models.size(); i++) {
            final int rowIndex = i;
            final Pool model = models.get(i);
            Row row = new Row();

            LinearLayout line = Comp.row(a);
            line.setPadding(0, Theme.dp(a, 4), 0, Theme.dp(a, 4));
            TextView index = Comp.text(a, String.format(java.util.Locale.GERMANY, "%02d", i + 1),
                    Theme.T_LABEL, Theme.faint, true);
            index.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams indexParams = new LinearLayout.LayoutParams(
                    Theme.dp(a, 24), Theme.dp(a, 48));
            line.addView(index, indexParams);

            row.name = Comp.field(a, model.name, a.getString(R.string.setup_pool_name_hint),
                    InputType.TYPE_CLASS_TEXT);
            row.name.setBackground(null);
            row.name.setPadding(0, Theme.dp(a, 8), Theme.dp(a, 8), Theme.dp(a, 8));
            row.name.setTextSize(Theme.T_BODY);
            line.addView(row.name, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.amount = Comp.amount(a, model.budget > 0 ? Money.plain(model.budget) : "");
            row.amount.setBackground(null);
            row.amount.setGravity(Gravity.END);
            row.amount.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 8));
            row.amount.setTextSize(Theme.T_BODY);
            line.addView(row.amount, new LinearLayout.LayoutParams(
                    Theme.dp(a, 80), ViewGroup.LayoutParams.WRAP_CONTENT));

            if (models.size() > 1 && model.id <= 0) {
                TextView remove = Comp.text(a, "\u00D7", 20, Theme.faint, false);
                remove.setGravity(Gravity.CENTER);
                remove.setContentDescription(a.getString(R.string.action_remove));
                remove.setPadding(Theme.dp(a, 8), 0, 0, 0);
                remove.setClickable(true);
                remove.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        capture(a, 2);
                        if (d.pools.size() > 1 && rowIndex < d.pools.size()) {
                            d.pools.remove(rowIndex);
                            a.startSetup(2);
                        }
                    }
                });
                Comp.press(remove);
                line.addView(remove, new LinearLayout.LayoutParams(
                        Theme.dp(a, 48), Theme.dp(a, 48)));
            }
            col.addView(line);
            View rule = Comp.rule(a, Theme.lineSoft);
            LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
            ruleParams.leftMargin = Theme.dp(a, 24);
            col.addView(rule, ruleParams);
            rows.add(row);
        }

        if (pendingPoolFocus != null) {
            for (Row row : rows) {
                if (pendingPoolFocus.equalsIgnoreCase(
                        row.name.getText().toString().trim())) {
                    row.amount.requestFocus();
                    break;
                }
            }
            pendingPoolFocus = null;
        }

        final TextView sum = Comp.muted(a, "", 12);
        sum.setPadding(0, Theme.dp(a, 12), 0, 0);
        col.addView(sum);
        final PlanBar planBar = new PlanBar(a);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 2));
        barParams.topMargin = Theme.dp(a, 8);
        col.addView(planBar, barParams);

        final TextView[] poolCountView = new TextView[1];
        final Runnable update = new Runnable() {
            @Override
            public void run() {
                long total = 0;
                int count = 0;
                for (Row r : rows) {
                    Long value = Sheets.parse(r.amount);
                    total += value == null ? 0 : Math.max(0, value);
                    if (!r.name.getText().toString().trim().isEmpty()
                            && value != null && value > 0) {
                        count++;
                    }
                }
                long income = d.income;
                if (income > 0) {
                    sum.setText(a.getString(R.string.setup_pool_live,
                            Money.format(income), Money.format(total),
                            Money.format(income - total)));
                    sum.setTextColor(total > income ? Theme.warn : Theme.muted);
                } else {
                    sum.setText(a.getString(R.string.setup_pool_total, Money.format(total)));
                    sum.setTextColor(Theme.muted);
                }
                float fraction = income > 0 ? total / (float) income : 0f;
                planBar.set(Math.max(0f, Math.min(1f, fraction)), total > income);
                if (poolCountView[0] != null) {
                    poolCountView[0].setText(String.valueOf(count));
                    poolCountView[0].setTextColor(count == 0 ? Theme.muted : Theme.text);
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
            r.name.addTextChangedListener(new TextWatcher() {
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
        addParams.topMargin = Theme.dp(a, 16);
        col.addView(add, addParams);

        if (!Prefs.onboarded(a)) {
            TextView withoutPools = Comp.link(a,
                    a.getString(R.string.setup_finish_without_pools), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, 2);
                            d.pools.clear();
                            apply(a);
                            a.finishSetup();
                        }
                    });
            withoutPools.setPadding(0, Theme.dp(a, 16), 0, 0);
            col.addView(withoutPools);
        }

        LinearLayout review = Comp.card(a);
        LinearLayout.LayoutParams reviewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        reviewParams.topMargin = Theme.dp(a, 16);
        review.addView(Comp.section(a, a.getString(R.string.setup_review_title)));
        addReviewRow(a, review, a.getString(R.string.setup_review_name),
                d.name.isEmpty() ? a.getString(R.string.setup_review_empty) : d.name,
                d.name.isEmpty());
        addReviewRow(a, review, a.getString(R.string.setup_review_income),
                d.income > 0 ? Money.format(d.income)
                        : a.getString(R.string.setup_review_empty), d.income <= 0);
        poolCountView[0] = addReviewRow(a, review,
                a.getString(R.string.setup_review_pools), "0", true);
        col.addView(review, reviewParams);
        update.run();
    }

    /** The planned share of the income, drawn as a plain two-tone bar. */
    private static final class PlanBar extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF rect = new android.graphics.RectF();
        private float fraction;
        private boolean over;

        PlanBar(Context c) {
            super(c);
        }

        void set(float value, boolean tooMuch) {
            fraction = value;
            over = tooMuch;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            float radius = Theme.dp(getContext(), 1.5f);
            rect.set(0, 0, getWidth(), getHeight());
            paint.setColor(Theme.lineSoft);
            canvas.drawRoundRect(rect, radius, radius, paint);
            if (fraction <= 0f) {
                return;
            }
            rect.set(0, 0, Math.max(getHeight(), getWidth() * fraction), getHeight());
            paint.setColor(over ? Theme.warn : Theme.accent);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }

    private static TextView addReviewRow(MainActivity a, LinearLayout card, String label,
                                         String value, boolean muted) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 8), 0, 0);
        row.addView(Comp.muted(a, label, 11), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = Comp.text(a, value, Theme.T_CONTROL, muted ? Theme.muted : Theme.text, true);
        v.setGravity(Gravity.END);
        row.addView(v);
        card.addView(row);
        return v;
    }

    private static void fillPoolSuggestion(MainActivity a, String name) {
        for (Row row : rows) {
            if (name.equalsIgnoreCase(row.name.getText().toString().trim())) {
                row.amount.requestFocus();
                return;
            }
        }
        for (Row row : rows) {
            if (row.name.getText().toString().trim().isEmpty()) {
                row.name.setText(name);
                row.name.setSelection(row.name.getText().length());
                row.amount.requestFocus();
                return;
            }
        }
        // Reopening the setup can leave every row named. A chip then adds a
        // new row instead of silently doing nothing.
        capture(a, 2);
        Draft d = draft(a);
        Pool p = new Pool();
        p.name = name;
        d.pools.add(p);
        pendingPoolFocus = name;
        a.startSetup(2);
    }

    // ------------------------------------------------------------- validation

    private static boolean validateIncome(MainActivity a) {
        if (incomeField == null) {
            return true;
        }
        String raw = incomeField.getText().toString().trim();
        if (!raw.isEmpty() && Sheets.parse(incomeField) == null) {
            incomeField.requestFocus();
            a.toast(a.getString(R.string.err_amount_invalid));
            return false;
        }
        return true;
    }

    private static boolean validatePools(MainActivity a) {
        for (Row row : rows) {
            String name = row.name.getText().toString().trim();
            String raw = row.amount.getText().toString().trim();
            Long amount = Sheets.parse(row.amount);
            if (!raw.isEmpty() && amount == null) {
                row.amount.requestFocus();
                a.toast(a.getString(R.string.err_amount_invalid));
                return false;
            }
            if (amount != null && amount > 0 && name.isEmpty()) {
                row.name.requestFocus();
                a.toast(a.getString(R.string.err_name_required));
                return false;
            }
            if (!name.isEmpty() && (amount == null || amount <= 0)) {
                row.amount.requestFocus();
                a.toast(a.getString(R.string.err_budget_required));
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- capture

    static void capture(MainActivity a, int step) {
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
            List<Pool> previous = new ArrayList<Pool>(d.pools);
            d.pools.clear();
            for (int i = 0; i < rows.size(); i++) {
                Row row = rows.get(i);
                Pool pool = i < previous.size() ? previous.get(i) : new Pool();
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

        boolean first = !Prefs.onboarded(a);
        int index = 0;
        for (Pool p : d.pools) {
            if (p.name.isEmpty() || p.budget <= 0) {
                continue;
            }
            if (p.id > 0) {
                Pool old = a.db.pool(p.id);
                if (old == null) {
                    continue;
                }
                // Keep the already spent amount when the budget changes.
                p.balance = old.balance + (p.budget - old.budget);
                p.color = old.color;
                p.rollover = old.rollover;
                p.categoryId = old.categoryId;
                p.goal = old.goal;
                a.db.updatePool(p);
            } else {
                p.balance = p.budget;
                p.rollover = -1;
                p.color = Theme.poolColors(index++);
                p.categoryId = Categories.byKeyword(a.db, p.name);
                a.db.insertPool(p);
            }
        }

        Prefs.setOnboarded(a, true);
        if (first) {
            String month = MonthEngine.currentKey(a);
            Prefs.setLastMonth(a, month);
            // The first month has no transition, so the amount typed here would
            // exist only in memory. Book it once in both modes, so the ledger and
            // the figures on the start screen tell the same story. "Manuell"
            // only means the coming months are not booked automatically.
            if (d.income > 0) {
                a.db.addEntry("income", d.income, 0, 0,
                        a.db.categoryIdByPreset("salary"),
                        a.getString(R.string.auto_income_note), System.currentTimeMillis());
                Prefs.setIncomeBookedMonth(a, month);
            }
        }
        Reminders.schedule(a);
        reset();
    }

    /** First-run "Skip": step 1 only, no income and no pools from the draft. */
    private static void applySettingsOnly(MainActivity a) {
        Draft d = draft(a);
        Prefs.setName(a, d.name);
        Prefs.setIncomeMode(a, "fixed");
        Prefs.setIncomeAmount(a, 0);
        Prefs.setOnboarded(a, true);
        Prefs.setLastMonth(a, MonthEngine.currentKey(a));
        Reminders.schedule(a);
        reset();
    }
}
