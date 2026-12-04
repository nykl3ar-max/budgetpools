package com.budgetpools.app;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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

    static View build(final MainActivity a, final int step) {
        final Draft d = draft(a);
        lastStep = step;

        LinearLayout content = Comp.col(a);
        content.setPadding(Theme.dp(a, 24), Theme.dp(a, 28), Theme.dp(a, 24), Theme.dp(a, 16));

        // A calm three-segment progress bar makes the path visible without
        // turning the header into a dashboard.
        content.addView(Comp.section(a, a.getString(R.string.setup_step_of,
                step + 1, STEPS)));
        LinearLayout progress = Comp.row(a);
        progress.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 20));
        for (int i = 0; i < STEPS; i++) {
            View segment = new View(a);
            segment.setBackgroundColor(i <= step ? Theme.accent : Theme.line);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, Math.max(1, Theme.dp(a, 3)), 1f);
            if (i < STEPS - 1) {
                params.rightMargin = Theme.dp(a, 6);
            }
            progress.addView(segment, params);
        }
        content.addView(progress);

        int titleRes = step == 0 ? R.string.setup_welcome
                : step == 1 ? R.string.setup_step_income
                : R.string.pool_setup_title;
        int descRes = step == 0 ? R.string.setup_profile_desc
                : step == 1 ? R.string.setup_income_desc
                : R.string.setup_pools_desc;
        content.addView(Comp.title(a, a.getString(titleRes)));
        if (step == 0) {
            TextView intro = Comp.text(a, a.getString(R.string.setup_intro), Theme.T_CONTROL,
                    Theme.text, false);
            intro.setLineSpacing(Theme.dp(a, 3), 1f);
            intro.setPadding(0, Theme.dp(a, 8), 0, 0);
            content.addView(intro);
        }
        TextView description = Comp.muted(a, a.getString(descRes), Theme.T_CONTROL);
        description.setLineSpacing(Theme.dp(a, 3), 1f);
        description.setPadding(0, Theme.dp(a, 8), 0, 0);
        content.addView(description);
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
        root.addView(foreground, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }

    // ------------------------------------------------------------------ step 1

    private static void buildProfile(final MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Comp.label(a, a.getString(R.string.settings_language)));
        LinearLayout langs = Comp.row(a);
        // Labels stay native-language on purpose: someone who cannot read the
        // current UI language should still recognize their own language here.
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

        col.addView(Comp.label(a, a.getString(R.string.setup_name)));
        nameField = Comp.field(a, d.name, a.getString(R.string.setup_name_hint),
                InputType.TYPE_CLASS_TEXT);
        nameField.setTextSize(Theme.T_HEADING);
        col.addView(nameField);

        TextView nameNote = Comp.muted(a, a.getString(R.string.setup_name_note), Theme.T_META);
        nameNote.setPadding(0, Theme.dp(a, 7), 0, 0);
        col.addView(nameNote);

        final LinearLayout currencyRow = Comp.settingFlat(a,
                a.getString(R.string.settings_currency),
                Money.code() + "  " + Money.symbol(Money.code()), null);
        currencyRow.addView(Comp.chevron(a));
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

        TextView later = Comp.muted(a, a.getString(R.string.setup_profile_hint), 12);
        later.setPadding(0, Theme.dp(a, 16), 0, 0);
        col.addView(later);
    }

    // ------------------------------------------------------------------ step 2

    private static void buildIncome(final MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Comp.label(a, a.getString(R.string.settings_income_amount)));
        incomeField = Comp.amount(a, d.income > 0 ? Money.plain(d.income) : "");
        incomeField.setTextSize(Theme.T_TITLE);
        col.addView(incomeField);

        TextView optional = Comp.muted(a, a.getString(R.string.setup_income_optional), 12);
        optional.setPadding(0, Theme.dp(a, 6), 0, 0);
        col.addView(optional);

        col.addView(Comp.label(a, a.getString(R.string.setup_income_mode)));
        final TextView hint = Comp.muted(a, a.getString("fixed".equals(d.incomeMode)
                        ? R.string.setup_income_fixed_hint
                        : R.string.setup_income_manual_hint, Prefs.monthStart(a)), 12);
        hint.setPadding(0, Theme.dp(a, 10), 0, 0);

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
        });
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

        TextView intro = Comp.muted(a, a.getString(R.string.setup_pools_hint_short), 12);
        intro.setPadding(0, 0, 0, Theme.dp(a, 4));
        col.addView(intro);

        col.addView(Comp.label(a, a.getString(R.string.setup_pool_suggestions)));
        LinearLayout quick = Comp.row(a);
        String[] suggestions = {
                a.getString(R.string.preset_groceries),
                a.getString(R.string.preset_fuel),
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
                params.rightMargin = Theme.dp(a, 6);
            }
            quick.addView(chip, params);
        }
        col.addView(quick);

        LinearLayout headers = Comp.row(a);
        headers.setPadding(0, Theme.dp(a, 18), 0, 0);
        TextView nameHeader = Comp.muted(a, a.getString(R.string.field_name), 11);
        LinearLayout.LayoutParams nameHeaderParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f);
        nameHeaderParams.rightMargin = Theme.dp(a, 8);
        headers.addView(nameHeader, nameHeaderParams);
        headers.addView(Comp.muted(a, a.getString(R.string.setup_pool_budget_label), Theme.T_LABEL),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(headers);

        final List<Pool> models = d.pools;
        for (int i = 0; i < models.size(); i++) {
            final int rowIndex = i;
            final Pool model = models.get(i);
            Row row = new Row();
            row.name = Comp.field(a, model.name, a.getString(R.string.setup_pool_name_hint),
                    InputType.TYPE_CLASS_TEXT);
            row.amount = Comp.amount(a, model.budget > 0 ? Money.plain(model.budget) : "");
            LinearLayout line = Comp.row(a);
            line.setPadding(0, Theme.dp(a, 6), 0, 0);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.55f);
            nameParams.rightMargin = Theme.dp(a, 8);
            line.addView(row.name, nameParams);
            line.addView(row.amount, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            // Existing pools must not disappear from the editor without a real
            // database deletion; only new, unsaved rows are removable here.
            if (models.size() > 1 && model.id <= 0) {
                TextView remove = Comp.text(a, "\u00D7", 20, Theme.faint, false);
                remove.setGravity(Gravity.CENTER);
                remove.setContentDescription(a.getString(R.string.action_remove));
                remove.setPadding(Theme.dp(a, 10), 0, 0, 0);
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
                        Theme.dp(a, 28), Theme.dp(a, 48)));
            }
            col.addView(line);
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
                } else {
                    sum.setText(a.getString(R.string.setup_pool_total, Money.format(total)));
                }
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
        review.addView(Comp.section(a, a.getString(R.string.setup_review_title)));
        addReviewRow(a, review, a.getString(R.string.setup_review_name),
                d.name.isEmpty() ? a.getString(R.string.setup_review_empty) : d.name,
                d.name.isEmpty());
        addReviewRow(a, review, a.getString(R.string.setup_review_income),
                d.income > 0 ? Money.format(d.income)
                        : a.getString(R.string.setup_review_empty), d.income <= 0);
        poolCountView[0] = addReviewRow(a, review,
                a.getString(R.string.setup_review_pools), "0", true);
        LinearLayout.LayoutParams reviewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        reviewParams.topMargin = Theme.dp(a, 20);
        col.addView(review, reviewParams);
        update.run();
    }

    private static TextView addReviewRow(MainActivity a, LinearLayout card, String label,
                                         String value, boolean muted) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 8), 0, 0);
        row.addView(Comp.muted(a, label, 12), new LinearLayout.LayoutParams(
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
                a.db.insertPool(p);
            }
        }

        Prefs.setOnboarded(a, true);
        if (first) {
            Prefs.setLastMonth(a, MonthEngine.currentKey(a));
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
