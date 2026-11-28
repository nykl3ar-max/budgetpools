package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Guided setup: profile and period, income, fixed costs, budgets. */
public class SetupScreen {

    static final int STEPS = 4;

    /** Values that survive step changes and a theme or language restart. */
    static class Draft {
        String name = "";
        int monthStart = 1;
        String incomeMode = "manual";
        long income;
        List<FixedCost> fixed = new ArrayList<FixedCost>();
        List<Pool> pools = new ArrayList<Pool>();
    }

    private static class FixedRow {
        FixedCost model;
        EditText name;
        EditText amount;
        CheckBox auto;
    }

    private static class PoolRow {
        Pool model;
        EditText name;
        EditText amount;
        EditText spent;
        View dot;
    }

    private static Draft draft;
    private static boolean active;
    private static int lastStep;
    private static EditText nameField;
    private static Spinner monthSpinner;
    private static Spinner incomeSpinner;
    private static EditText incomeField;
    private static List<FixedRow> fixedRows = new ArrayList<FixedRow>();
    private static List<PoolRow> poolRows = new ArrayList<PoolRow>();

    static void reset() {
        draft = null;
        active = false;
        lastStep = 0;
        nameField = null;
        monthSpinner = null;
        incomeSpinner = null;
        incomeField = null;
        fixedRows = new ArrayList<FixedRow>();
        poolRows = new ArrayList<PoolRow>();
    }

    static boolean isActive() {
        return active;
    }

    static int resumeStep() {
        return lastStep;
    }

    private static Draft draft(MainActivity a) {
        if (draft != null) {
            return draft;
        }
        draft = new Draft();
        draft.name = Prefs.name(a);
        draft.monthStart = Prefs.monthStart(a);
        draft.incomeMode = Prefs.incomeMode(a);
        draft.income = Prefs.incomeAmount(a);
        for (FixedCost f : a.db.fixedCosts()) {
            FixedCost copy = new FixedCost();
            copy.id = f.id;
            copy.name = f.name;
            copy.amount = f.amount;
            copy.poolId = f.poolId;
            copy.auto = f.auto == 1 ? 1 : 0;
            copy.paidMonth = f.paidMonth;
            copy.paidEntryId = f.paidEntryId;
            draft.fixed.add(copy);
        }
        List<Category> categories = a.db.categories(false);
        List<Pool> existing = a.db.pools();
        for (Pool p : existing) {
            draft.pools.add(copyOf(p));
        }
        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            boolean linked = false;
            for (Pool p : draft.pools) {
                if (p.categoryId == cat.id) {
                    linked = true;
                    break;
                }
            }
            if (linked) {
                continue;
            }
            Pool p = new Pool();
            p.name = cat.displayName(a);
            p.categoryId = cat.id;
            p.color = Ui.POOL_COLORS[i % Ui.POOL_COLORS.length];
            p.budget = 0;
            p.balance = 0;
            draft.pools.add(p);
        }
        return draft;
    }

    private static Pool copyOf(Pool source) {
        Pool p = new Pool();
        p.id = source.id;
        p.name = source.name;
        p.budget = source.budget;
        p.balance = source.balance;
        p.color = source.color;
        p.rollover = source.rollover;
        p.categoryId = source.categoryId;
        p.goal = source.goal;
        p.pos = source.pos;
        return p;
    }

    static View build(final MainActivity a, final int step) {
        active = true;
        int previous = lastStep;
        lastStep = step;
        final Draft d = draft(a);
        fixedRows = new ArrayList<FixedRow>();
        poolRows = new ArrayList<PoolRow>();

        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 24), Ui.dp(a, 32), Ui.dp(a, 24), Ui.dp(a, 28));

        col.addView(Ui.heading(a, a.getString(R.string.setup_title), 26));
        if (!d.name.trim().isEmpty()) {
            TextView hello = Ui.muted(a,
                    a.getString(R.string.setup_intro_name, d.name.trim()), 13);
            hello.setPadding(0, Ui.dp(a, 6), 0, 0);
            col.addView(hello);
        }
        TextView counter = Ui.muted(a, a.getString(R.string.setup_step_of, step + 1, STEPS), 12);
        counter.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 10));
        col.addView(counter);
        col.addView(Ui.stepBarAnimated(a, step, STEPS));
        col.addView(Ui.spacer(a, 18));

        if (step == 0) {
            buildProfile(a, col, d);
        } else if (step == 1) {
            buildIncome(a, col, d);
        } else if (step == 2) {
            buildFixed(a, col, d);
        } else {
            buildPools(a, col, d);
        }

        col.addView(Ui.spacer(a, 24));

        LinearLayout actions = Ui.row(a);
        if (step > 0) {
            LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            backParams.rightMargin = Ui.dp(a, 8);
            actions.addView(Ui.buttonSecondary(a, a.getString(R.string.setup_back),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, step);
                            a.startSetup(step - 1);
                        }
                    }), backParams);
        }
        actions.addView(Ui.buttonPrimary(a,
                a.getString(step == STEPS - 1 ? R.string.setup_finish : R.string.setup_next),
                new View.OnClickListener() {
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
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, step > 0 ? 1.4f : 1f));
        col.addView(actions);

        LinearLayout links = Ui.row(a);
        links.setGravity(Gravity.CENTER);
        links.setPadding(0, Ui.dp(a, 14), 0, 0);
        if (Prefs.onboarded(a)) {
            links.addView(Ui.link(a, a.getString(R.string.action_cancel), Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.finishSetup();
                        }
                    }));
        } else {
            links.addView(Ui.link(a, a.getString(R.string.setup_skip), Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            capture(a, step);
                            apply(a);
                            a.finishSetup();
                        }
                    }));
        }
        col.addView(links);

        scroll.addView(col);
        if (previous != step) {
            Motion.slideIn(scroll, step > previous ? 1 : -1);
        }
        return scroll;
    }

    // ------------------------------------------------------------------ step 1

    private static void buildProfile(MainActivity a, LinearLayout col, Draft d) {
        LinearLayout langRow = Ui.row(a);
        langRow.setGravity(Gravity.END);
        String[] names = {"Deutsch", "English", "Polski"};
        String[] codes = {"de", "en", "pl"};
        final String activeLang = Prefs.lang(a);
        for (int i = 0; i < names.length; i++) {
            final String code = codes[i];
            TextView langChip = Ui.chip(a, names[i], code.equals(activeLang),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Prefs.setLang((MainActivity) v.getContext(), code);
                            ((MainActivity) v.getContext()).applyLookAndFeel();
                        }
                    });
            LinearLayout.LayoutParams langParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            langParams.leftMargin = Ui.dp(a, 6);
            langRow.addView(langChip, langParams);
        }
        col.addView(langRow);
        col.addView(Ui.spacer(a, 8));

        LinearLayout how = Ui.card(a);
        how.addView(Ui.sectionLabel(a, a.getString(R.string.setup_how_title)));
        String[] steps = {
                a.getString(R.string.setup_how_1),
                a.getString(R.string.setup_how_2),
                a.getString(R.string.setup_how_3)
        };
        for (int i = 0; i < steps.length; i++) {
            LinearLayout line = Ui.row(a);
            line.setPadding(0, Ui.dp(a, 7), 0, 0);
            TextView number = Ui.text(a, Integer.toString(i + 1), 12, Ui.pal.accent, true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(Ui.shape(a, Ui.pal.surfaceAlt, 12, null));
            line.addView(number, new LinearLayout.LayoutParams(
                    Ui.dp(a, 22), Ui.dp(a, 22)));
            TextView label = Ui.text(a, steps[i], 13, Ui.pal.text, false);
            label.setPadding(Ui.dp(a, 10), 0, 0, 0);
            line.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            how.addView(line);
        }
        LinearLayout.LayoutParams howParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        howParams.bottomMargin = Ui.dp(a, 18);
        col.addView(how, howParams);

        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_step_profile)));
        TextView body = Ui.muted(a, a.getString(R.string.setup_step_profile_body), 12);
        body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        col.addView(body);

        col.addView(Forms.label(a, a.getString(R.string.setup_name)));
        nameField = Forms.input(a, d.name, android.text.InputType.TYPE_CLASS_TEXT);
        nameField.setHint(a.getString(R.string.setup_name_hint));
        col.addView(nameField);

        col.addView(Forms.label(a, a.getString(R.string.setup_currency)));
        LinearLayout currencyButton = Ui.card(a);
        currencyButton.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        currencyButton.setClickable(true);
        LinearLayout currencyRow = Ui.row(a);
        currencyRow.addView(Ui.text(a, Money.code() + "  " + Money.symbol(Money.code()),
                        16, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        currencyRow.addView(Ui.link(a, a.getString(R.string.action_choose), Ui.pal.muted, null));
        currencyButton.addView(currencyRow);
        currencyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Keep what was typed before the dialog rebuilds the step.
                capture((MainActivity) v.getContext(), 0);
                Forms.currency((MainActivity) v.getContext(), null);
            }
        });
        col.addView(currencyButton);

        col.addView(Forms.label(a, a.getString(R.string.settings_month_start)));
        String[] days = new String[31];
        for (int i = 0; i < days.length; i++) {
            days[i] = a.getString(R.string.settings_month_start_value, i + 1);
        }
        monthSpinner = Forms.spinner(a, days, Math.max(0, Math.min(30, d.monthStart - 1)));
        col.addView(monthSpinner);
    }

    // ------------------------------------------------------------------ step 2

    private static void buildIncome(MainActivity a, LinearLayout col, Draft d) {
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_step_income)));
        TextView body = Ui.muted(a, a.getString(R.string.setup_step_income_body), 12);
        body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        col.addView(body);

        String[] modes = {
                a.getString(R.string.settings_income_fixed),
                a.getString(R.string.settings_income_manual)
        };
        incomeSpinner = Forms.spinner(a, modes, "fixed".equals(d.incomeMode) ? 0 : 1);
        col.addView(incomeSpinner);

        col.addView(Forms.label(a, a.getString(R.string.settings_income_amount)));
        incomeField = Forms.amountInput(a, d.income > 0 ? Money.plain(d.income) : "");
        col.addView(incomeField);

        TextView hint = Ui.muted(a, a.getString(R.string.setup_income_hint), 12);
        hint.setPadding(0, Ui.dp(a, 8), 0, 0);
        col.addView(hint);
    }

    // ------------------------------------------------------------------ step 3

    private static void buildFixed(MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_step_fixed)));
        TextView body = Ui.muted(a, a.getString(R.string.setup_step_fixed_body), 12);
        body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        col.addView(body);

        if (d.fixed.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.setup_fixed_empty), 13);
            empty.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
            col.addView(empty);
        }
        for (FixedCost f : new ArrayList<FixedCost>(d.fixed)) {
            addFixedRow(a, col, d, f);
        }

        TextView presets = Ui.sectionLabel(a, a.getString(R.string.setup_fixed_add));
        presets.setPadding(0, Ui.dp(a, 20), 0, Ui.dp(a, 8));
        col.addView(presets);

        LinearLayout chips = Ui.row(a);
        final String[] names = {
                a.getString(R.string.setup_preset_rent),
                a.getString(R.string.setup_preset_energy),
                a.getString(R.string.setup_preset_internet),
                a.getString(R.string.setup_preset_subscription)
        };
        android.widget.HorizontalScrollView chipScroll = new android.widget.HorizontalScrollView(a);
        chipScroll.setHorizontalScrollBarEnabled(false);
        for (final String presetName : names) {
            TextView chip = Ui.chip(a, presetName, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    capture(a, 2);
                    for (FixedCost existing : d.fixed) {
                        if (existing.name.trim().equalsIgnoreCase(presetName.trim())) {
                            a.toast(a.getString(R.string.setup_fixed_exists, presetName));
                            return;
                        }
                    }
                    FixedCost f = new FixedCost();
                    f.name = presetName;
                    f.auto = 0;
                    d.fixed.add(f);
                    a.startSetup(2);
                }
            });
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Ui.dp(a, 6);
            chips.addView(chip, chipParams);
        }
        chipScroll.addView(chips);
        col.addView(chipScroll);

        final TextView live = Ui.text(a, "", 12, Ui.pal.text, true);
        live.setPadding(0, Ui.dp(a, 18), 0, 0);
        col.addView(live);
        final Runnable update = new Runnable() {
            @Override
            public void run() {
                long sum = 0;
                for (FixedRow row : fixedRows) {
                    Long value = Forms.parseAmount(row.amount);
                    sum += value == null ? 0 : value;
                }
                long rest = d.income - sum;
                live.setText(a.getString(R.string.setup_fixed_live,
                        Money.format(d.income), Money.format(sum), Money.format(rest)));
                live.setTextColor(rest < 0 ? Ui.pal.danger : Ui.pal.text);
            }
        };
        for (FixedRow row : fixedRows) {
            row.amount.addTextChangedListener(watcher(update));
        }
        update.run();
    }

    private static android.text.TextWatcher watcher(final Runnable update) {
        return new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                update.run();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        };
    }

    private static void addFixedRow(final MainActivity a, LinearLayout col, final Draft d,
                                    final FixedCost f) {
        LinearLayout box = Ui.card(a);
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxParams.topMargin = Ui.dp(a, 8);

        LinearLayout top = Ui.row(a);
        EditText name = Forms.input(a, f.name, android.text.InputType.TYPE_CLASS_TEXT);
        name.setTextSize(15);
        top.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        EditText amount = Forms.amountInput(a, f.amount > 0 ? Money.plain(f.amount) : "");
        amount.setHint(a.getString(R.string.field_amount));
        top.addView(amount, new LinearLayout.LayoutParams(
                Ui.dp(a, 120), ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(top);

        LinearLayout bottom = Ui.row(a);
        bottom.setPadding(0, Ui.dp(a, 8), 0, 0);
        CheckBox auto = new CheckBox(a);
        auto.setChecked(f.auto == 1);
        auto.setText(a.getString(R.string.setup_step3_auto));
        auto.setTextSize(12);
        auto.setTextColor(Ui.pal.muted);
        bottom.addView(auto, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bottom.addView(Ui.link(a, a.getString(R.string.action_remove), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (f.id > 0) {
                            a.db.deleteFixed(f.id);
                        }
                        d.fixed.remove(f);
                        a.startSetup(2);
                    }
                }));
        box.addView(bottom);

        FixedRow row = new FixedRow();
        row.model = f;
        row.name = name;
        row.amount = amount;
        row.auto = auto;
        fixedRows.add(row);
        col.addView(box, boxParams);
    }

    // ------------------------------------------------------------------ step 4

    private static void buildPools(MainActivity a, LinearLayout col, final Draft d) {
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_step_pools)));
        TextView body = Ui.muted(a, a.getString(R.string.setup_step_pools_body), 12);
        body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        col.addView(body);

        final TextView live = Ui.text(a, "", 12, Ui.pal.text, true);
        live.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        col.addView(live);

        for (final Pool p : d.pools) {
            LinearLayout box = Ui.card(a);
            box.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            boxParams.topMargin = Ui.dp(a, 8);

            LinearLayout top = Ui.row(a);
            final View dot = Ui.dot(a, p.color, 12);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                    Ui.dp(a, 12), Ui.dp(a, 12));
            dotParams.rightMargin = Ui.dp(a, 10);
            top.addView(dot, dotParams);
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int next = 0;
                    for (int i = 0; i < Ui.POOL_COLORS.length; i++) {
                        if (Ui.POOL_COLORS[i] == p.color) {
                            next = (i + 1) % Ui.POOL_COLORS.length;
                            break;
                        }
                    }
                    p.color = Ui.POOL_COLORS[next];
                    dot.setBackground(Ui.circle(p.color));
                }
            });
            EditText name = Forms.input(a, p.name, android.text.InputType.TYPE_CLASS_TEXT);
            name.setTextSize(15);
            top.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            EditText amount = Forms.amountInput(a, p.budget > 0 ? Money.plain(p.budget) : "");
            amount.setHint(a.getString(R.string.field_budget));
            top.addView(amount, new LinearLayout.LayoutParams(
                    Ui.dp(a, 120), ViewGroup.LayoutParams.WRAP_CONTENT));
            box.addView(top);

            EditText spent = null;
            if (p.id == 0) {
                LinearLayout spentRow = Ui.row(a);
                spentRow.setPadding(0, Ui.dp(a, 8), 0, 0);
                spentRow.addView(Ui.muted(a, a.getString(R.string.pool_spent_input), 11),
                        new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                spent = Forms.amountInput(a,
                        p.alreadySpent > 0 ? Money.plain(p.alreadySpent) : "");
                spent.setHint("0");
                spentRow.addView(spent, new LinearLayout.LayoutParams(
                        Ui.dp(a, 110), ViewGroup.LayoutParams.WRAP_CONTENT));
                box.addView(spentRow);
            }
            if (p.goal > 0) {
                TextView goal = Ui.muted(a, a.getString(R.string.pool_goal_value,
                        Money.format(p.goal)), 11);
                goal.setPadding(0, Ui.dp(a, 6), 0, 0);
                box.addView(goal);
            }

            PoolRow row = new PoolRow();
            row.model = p;
            row.name = name;
            row.amount = amount;
            row.spent = spent;
            row.dot = dot;
            poolRows.add(row);
            col.addView(box, boxParams);
        }

        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_step4_custom)));
        LinearLayout custom = Ui.row(a);
        final EditText customName = Forms.input(a, "", android.text.InputType.TYPE_CLASS_TEXT);
        customName.setHint(a.getString(R.string.field_name));
        custom.addView(customName, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final EditText customAmount = Forms.amountInput(a, "");
        customAmount.setHint(a.getString(R.string.field_budget));
        custom.addView(customAmount, new LinearLayout.LayoutParams(
                Ui.dp(a, 110), ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(custom);
        TextView add = Ui.buttonSecondary(a, a.getString(R.string.setup_add),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String value = customName.getText().toString().trim();
                        if (value.isEmpty()) {
                            a.toast(a.getString(R.string.err_name_required));
                            return;
                        }
                        capture(a, 3);
                        Pool p = new Pool();
                        p.name = value;
                        p.color = Ui.POOL_COLORS[d.pools.size() % Ui.POOL_COLORS.length];
                        Long cents = Forms.parseAmount(customAmount);
                        p.budget = cents == null ? 0 : cents;
                        p.balance = p.budget;
                        d.pools.add(p);
                        a.startSetup(3);
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Ui.dp(a, 8);
        col.addView(add, addParams);

        final Runnable update = new Runnable() {
            @Override
            public void run() {
                long planned = 0;
                for (PoolRow row : poolRows) {
                    Long value = Forms.parseAmount(row.amount);
                    planned += value == null ? 0 : value;
                }
                long fixedSum = 0;
                for (FixedCost f : d.fixed) {
                    fixedSum += f.amount;
                }
                long avail = d.income - fixedSum;
                long buffer = avail - planned;
                live.setText(a.getString(R.string.setup_pool_live,
                        Money.format(avail), Money.format(planned), Money.format(buffer)));
                live.setTextColor(buffer < 0 ? Ui.pal.danger : Ui.pal.text);
            }
        };
        for (PoolRow row : poolRows) {
            row.amount.addTextChangedListener(watcher(update));
        }
        update.run();

        TextView hint = Ui.muted(a, a.getString(R.string.setup_pools_hint), 12);
        hint.setPadding(0, Ui.dp(a, 12), 0, 0);
        col.addView(hint);
    }

    // ----------------------------------------------------------------- capture

    private static void capture(MainActivity a, int step) {
        Draft d = draft(a);
        if (step == 0) {
            if (nameField != null) {
                d.name = nameField.getText().toString().trim();
            }
            if (monthSpinner != null) {
                d.monthStart = monthSpinner.getSelectedItemPosition() + 1;
            }
        } else if (step == 1) {
            if (incomeSpinner != null) {
                d.incomeMode = incomeSpinner.getSelectedItemPosition() == 0 ? "fixed" : "manual";
            }
            if (incomeField != null) {
                Long cents = Forms.parseAmount(incomeField);
                d.income = cents == null ? 0 : cents;
            }
        } else if (step == 2) {
            for (FixedRow row : fixedRows) {
                String value = row.name.getText().toString().trim();
                row.model.name = value.isEmpty() ? row.model.name : value;
                Long cents = Forms.parseAmount(row.amount);
                row.model.amount = cents == null ? 0 : cents;
                row.model.auto = row.auto.isChecked() ? 1 : 0;
            }
        } else {
            for (PoolRow row : poolRows) {
                String value = row.name.getText().toString().trim();
                if (!value.isEmpty()) {
                    row.model.name = value;
                }
                Long cents = Forms.parseAmount(row.amount);
                row.model.budget = cents == null ? 0 : cents;
                if (row.spent != null) {
                    Long used = Forms.parseAmount(row.spent);
                    row.model.alreadySpent = Math.max(0, used == null ? 0 : used);
                }
            }
        }
    }

    // ------------------------------------------------------------------- apply

    private static void apply(MainActivity a) {
        Draft d = draft(a);
        capture(a, lastStep);
        Prefs.setName(a, d.name);
        Prefs.setMonthStart(a, d.monthStart);
        Prefs.setIncomeMode(a, d.incomeMode);
        Prefs.setIncomeAmount(a, d.income);

        for (FixedCost f : d.fixed) {
            if (f.amount <= 0 || f.name.trim().isEmpty()) {
                continue;
            }
            if (f.id > 0) {
                a.db.updateFixed(f);
            } else {
                a.db.insertFixed(f);
            }
        }

        boolean first = a.db.poolCount() == 0;
        for (Pool p : d.pools) {
            if (p.budget <= 0 || p.name.trim().isEmpty()) {
                continue;
            }
            if (p.id > 0) {
                a.db.updatePool(p);
            } else {
                p.balance = p.budget - Math.max(0, p.alreadySpent);
                p.rollover = -1;
                a.db.insertPool(p);
            }
        }

        Prefs.setOnboarded(a, true);
        if (first) {
            Prefs.setLastMonth(a, MonthEngine.currentKey(a));
        }
        Reminders.schedule(a);
    }
}
