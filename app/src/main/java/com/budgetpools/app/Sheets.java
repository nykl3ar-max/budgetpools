package com.budgetpools.app;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** Every editing sheet: entries, pools, fixed costs, categories and settings values. */
public class Sheets {

    // ------------------------------------------------------------------ helpers

    static Long parse(EditText field) {
        String raw = field.getText().toString().trim();
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return Money.parse(raw);
        } catch (Exception e) {
            return null;
        }
    }

    static LinearLayout body(Context c) {
        LinearLayout l = Comp.col(c);
        l.setPadding(0, Theme.dp(c, 4), 0, 0);
        return l;
    }

    static int indexOfPool(List<Pool> pools, long id) {
        for (int i = 0; i < pools.size(); i++) {
            if (pools.get(i).id == id) {
                return i;
            }
        }
        return 0;
    }

    private static LinearLayout chipScroll(Context c, LinearLayout chips) {
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(chips);
        return wrap(scroll);
    }

    private static LinearLayout wrap(View inner) {
        LinearLayout holder = new LinearLayout(inner.getContext());
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.addView(inner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return holder;
    }

    private static void addChip(LinearLayout row, TextView chip) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.rightMargin = Theme.dp(row.getContext(), 8);
        row.addView(chip, params);
    }

    // ------------------------------------------------------------------- entry

    public static void entry(final MainActivity a, long presetPoolId, String presetType) {
        if ("cash_in".equals(presetType) || "cash_out".equals(presetType)) {
            cash(a, presetType);
            return;
        }
        EntrySheet.show(a, presetPoolId, presetType, null);
    }

    /** Compact cash deposit/withdrawal sheet, opened from the cash card. */
    public static void cash(final MainActivity a, String type) {
        EntrySheet.cash(a, type);
    }

    /** Opens the same sheet with an existing booking filled in; its type is fixed. */
    public static void editEntry(final MainActivity a, Tx tx) {
        entry(a, tx.poolId, tx.type, tx);
    }

    static void entry(final MainActivity a, long presetPoolId, String presetType,
                      final Tx editTx) {
        EntrySheet.show(a, presetPoolId, presetType, editTx);
    }

    private static void stylePoolChip(Context c, TextView chip, boolean active) {
        chip.setSelected(active);
        chip.setTextColor(active ? Theme.onAccent : Theme.text);
        chip.setBackground(Comp.shape(c, active ? Theme.accent : Theme.raised,
                Theme.RADIUS_CHIP, null));
        chip.setTypeface(active
                ? android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL)
                : android.graphics.Typeface.create("sans-serif",
                        android.graphics.Typeface.NORMAL));
    }

    public static void entryDetail(final MainActivity a, final Tx tx) {
        if (tx.parentId > 0) {
            Tx parent = a.db.entry(tx.parentId);
            if (parent != null) {
                entryDetail(a, parent);
                return;
            }
        }
        final android.app.Dialog[] holder = new android.app.Dialog[1];
        LinearLayout content = body(a);
        detail(a, content, a.getString(R.string.field_type), Text.typeLabel(a, tx.type));
        detail(a, content, a.getString(R.string.field_amount),
                "transfer".equals(tx.type) ? Money.format(tx.amount)
                        : Text.incoming(tx.type) ? "+" + Money.format(tx.amount)
                        : "-" + Money.format(tx.amount));
        if (tx.poolId > 0) {
            detail(a, content, a.getString(R.string.field_pool), Text.poolName(a, tx.poolId));
        }
        if (tx.dstPoolId > 0) {
            detail(a, content, a.getString(R.string.field_to_pool),
                    Text.poolName(a, tx.dstPoolId));
        }
        if (tx.categoryId > 0) {
            detail(a, content, a.getString(R.string.field_category),
                    Text.categoryName(a, tx.categoryId));
        }
        detail(a, content, a.getString(R.string.field_date), Text.date(a, tx.ts));
        if (!tx.note.isEmpty()) {
            detail(a, content, a.getString(R.string.field_note), tx.note);
        }
        boolean generated = a.db.fixedForEntry(tx.id) != null;
        if (!generated) {
            TextView editButton = Comp.secondary(a, a.getString(R.string.action_edit),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (holder[0] != null) {
                                holder[0].dismiss();
                            }
                            editEntry(a, tx);
                        }
                    });
            LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            editParams.topMargin = Theme.dp(a, 16);
            content.addView(editButton, editParams);
        } else {
            TextView hint = Comp.muted(a, a.getString(R.string.fixed_generated_readonly), 12);
            hint.setPadding(0, Theme.dp(a, 16), 0, 0);
            content.addView(hint);
        }
        if ("cash_in".equals(tx.type) || "cash_out".equals(tx.type)) {
            TextView hint = Comp.muted(a, a.getString(R.string.tx_cash_note), 12);
            hint.setPadding(0, Theme.dp(a, 12), 0, 0);
            content.addView(hint);
        }
        LinearLayout deleteRow = Comp.row(a);
        deleteRow.setPadding(0, Theme.dp(a, 16), 0, 0);
        deleteRow.addView(Comp.link(a, a.getString(R.string.action_delete), Theme.danger,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String text = tx.poolId > 0 || tx.dstPoolId > 0
                                ? a.getString(R.string.tx_delete_confirm)
                                : a.getString(R.string.tx_delete_confirm_nopool);
                        Dlg.confirm(a, a.getString(R.string.action_delete), text,
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        if (holder[0] != null) {
                                            holder[0].dismiss();
                                        }
                                        a.db.deleteEntry(tx.id);
                                        a.render();
                                    }
                                });
                    }
                }));
        content.addView(deleteRow);
        holder[0] = Sheet.show(a, a.getString(R.string.tx_detail_title), content,
                a.getString(R.string.action_close), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        return true;
                    }
                });
    }

    private static void detail(Context c, LinearLayout parent, String label, String value) {
        LinearLayout row = Comp.row(c);
        row.setPadding(0, Theme.dp(c, 8), 0, 0);
        row.addView(Comp.muted(c, label, Theme.T_CONTROL),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Comp.money(c, value, Theme.T_BODY, Theme.text, true));
        parent.addView(row);
    }

    // -------------------------------------------------------------------- pool

    public static void pool(final MainActivity a, final Pool existing) {
        final boolean edit = existing != null;
        final Pool p = edit ? existing : new Pool();
        if (!edit) {
            p.color = 0; // 0 is the neutral default, followed by the six palette dots.
        }
        final List<Category> categories = a.db.categories("expense", false);
        if (p.categoryId > 0) {
            Category linked = a.db.category(p.categoryId);
            if (linked != null && linked.hidden) {
                boolean present = false;
                for (Category category : categories) {
                    if (category.id == linked.id) {
                        present = true;
                        break;
                    }
                }
                if (!present) {
                    categories.add(linked);
                }
            }
        }
        final long[] categoryId = {p.categoryId};
        // The stored ARGB may belong to the other theme; map it to the active
        // palette so the matching swatch is ringed in this editor too.
        final int[] color = {p.color == 0 ? 0 : Marks.displayColor(p.color)};

        LinearLayout content = body(a);

        content.addView(Comp.label(a, a.getString(R.string.field_name)));
        final EditText name = Comp.field(a, p.name, a.getString(R.string.field_name),
                InputType.TYPE_CLASS_TEXT);
        name.setContentDescription(a.getString(R.string.field_name));
        content.addView(name);

        content.addView(Comp.label(a, a.getString(R.string.field_budget)));
        final EditText budget = Comp.amount(a, edit ? Money.plain(p.budget) : "");
        budget.setContentDescription(a.getString(R.string.field_budget));
        content.addView(budget);

        final EditText spent;
        if (edit) {
            spent = null;
        } else {
            content.addView(Comp.label(a, a.getString(R.string.pool_spent_input)));
            spent = Comp.amount(a, "");
            spent.setContentDescription(a.getString(R.string.pool_spent_input));
            content.addView(spent);
        }

        content.addView(Comp.label(a, a.getString(R.string.field_category)));
        LinearLayout catChips = Comp.row(a);
        final TextView[] catViews = new TextView[categories.size() + 1];
        catViews[0] = Comp.chip(a, a.getString(R.string.field_none), categoryId[0] == 0,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        categoryId[0] = 0;
                        for (int i = 0; i < catViews.length; i++) {
                            stylePoolChip(a, catViews[i], i == 0);
                        }
                    }
                });
        addChip(catChips, catViews[0]);
        for (int i = 0; i < categories.size(); i++) {
            final Category cat = categories.get(i);
            final int index = i + 1;
            catViews[index] = Comp.chip(a, cat.displayName(a), categoryId[0] == cat.id,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            categoryId[0] = cat.id;
                            if (name.getText().toString().trim().isEmpty()) {
                                name.setText(cat.displayName(a));
                            }
                            for (int k = 0; k < catViews.length; k++) {
                                stylePoolChip(a, catViews[k], k == index);
                            }
                        }
                    });
            addChip(catChips, catViews[index]);
        }
        content.addView(chipScroll(a, catChips));

        content.addView(Comp.label(a, a.getString(R.string.field_color)));
        LinearLayout dots = Comp.col(a);
        final int[] colorValues = new int[Theme.POOL_COLORS_DARK.length + 1];
        colorValues[0] = 0;
        for (int i = 1; i < colorValues.length; i++) {
            colorValues[i] = Theme.poolColors(i - 1);
        }
        final View[] dotViews = new View[colorValues.length];
        LinearLayout dotRow = null;
        for (int i = 0; i < dotViews.length; i++) {
            if (i % 4 == 0) {
                dotRow = Comp.row(a);
                if (i > 0) {
                    dotRow.setPadding(0, Theme.dp(a, 8), 0, 0);
                }
                dots.addView(dotRow);
            }
            final int index = i;
            final int value = colorValues[i];
            final int shown = value == 0 ? Theme.action : value;
            final View dot = new View(a);
            dotViews[i] = dot;
            dot.setBackground(dotShape(a, shown, value == color[0]));
            dot.setContentDescription(i == 0
                    ? a.getString(R.string.a11y_color_accent)
                    : a.getString(R.string.a11y_color_n, i));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Theme.dp(a, 48), Theme.dp(a, 48));
            params.rightMargin = i % 4 == 3 ? 0 : Theme.dp(a, 8);
            dot.setLayoutParams(params);
            dot.setClickable(true);
            dot.setFocusable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    color[0] = value;
                    for (int k = 0; k < dotViews.length; k++) {
                        int shownColor = colorValues[k] == 0
                                ? Theme.action : colorValues[k];
                        dotViews[k].setBackground(dotShape(a, shownColor, k == index));
                    }
                }
            });
            dotRow.addView(dot);
        }
        content.addView(dots);

        content.addView(Comp.label(a, a.getString(R.string.pool_goal)));
        final EditText goal = Comp.amount(a,
                edit && p.goal > 0 ? Money.plain(p.goal) : "");
        content.addView(goal);

        final TextView[] rollChips = new TextView[3];
        final int[] rollover = {p.rollover};
        if (edit) {
            content.addView(Comp.label(a, a.getString(R.string.field_month_end)));
            LinearLayout roll = Comp.col(a);
            String[] labels = {
                    a.getString(R.string.rollover_global),
                    a.getString(R.string.rollover_carry),
                    a.getString(R.string.rollover_reset)
            };
            final int[] rollValues = {-1, 1, 0};
            for (int i = 0; i < labels.length; i++) {
                final int index = i;
                rollChips[i] = Comp.chip(a, labels[i], rollover[0] == rollValues[i],
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                rollover[0] = rollValues[index];
                                for (int k = 0; k < rollChips.length; k++) {
                                    stylePoolChip(a, rollChips[k], k == index);
                                }
                            }
                        });
                LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                chipParams.topMargin = i == 0 ? 0 : Theme.dp(a, 8);
                roll.addView(rollChips[i], chipParams);
            }
            content.addView(roll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        Sheet.show(a, edit ? a.getString(R.string.pool_edit_title)
                        : a.getString(R.string.pool_new_title), content,
                a.getString(R.string.action_save),
                edit ? a.getString(R.string.action_delete) : null,
                new Dlg.Action() {
                    @Override
                    public void run() {
                        Dlg.confirm(a, a.getString(R.string.action_delete),
                                a.getString(R.string.confirm_delete_pool),
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        a.db.deletePool(p.id);
                                        a.render();
                                    }
                                });
                    }
                },
                new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        String value = name.getText().toString().trim();
                        if (value.isEmpty() && categoryId[0] > 0) {
                            Category chosen = a.db.category(categoryId[0]);
                            if (chosen != null) {
                                value = chosen.displayName(a);
                            }
                        }
                        if (value.isEmpty()) {
                            a.toast(a.getString(R.string.err_name_required));
                            return false;
                        }
                        Long budgetValue = parse(budget);
                        if (budgetValue == null) {
                            if (!budget.getText().toString().trim().isEmpty()) {
                                a.toast(a.getString(R.string.err_amount_invalid));
                                return false;
                            }
                            budgetValue = 0L;
                        }
                        long balanceValue;
                        long openingSpent = 0;
                        if (edit) {
                            balanceValue = p.balance;
                        } else {
                            Long spentValue = parse(spent);
                            if (spentValue == null) {
                                if (!spent.getText().toString().trim().isEmpty()) {
                                    a.toast(a.getString(R.string.err_amount_invalid));
                                    return false;
                                }
                                spentValue = 0L;
                            }
                            openingSpent = Math.max(0L, spentValue);
                            // The opening entry below subtracts the money from
                            // the fresh pool, so start it at the full budget.
                            balanceValue = budgetValue;
                        }
                        p.name = value;
                        if (edit) {
                            balanceValue = p.balance + (budgetValue - p.budget);
                        }
                        p.budget = Math.max(0L, budgetValue);
                        p.balance = balanceValue;
                        Long goalValue = parse(goal);
                        if (goalValue == null) {
                            if (!goal.getText().toString().trim().isEmpty()) {
                                a.toast(a.getString(R.string.err_amount_invalid));
                                return false;
                            }
                            goalValue = 0L;
                        }
                        p.goal = Math.max(0L, goalValue);
                        p.color = color[0];
                        p.categoryId = categoryId[0];
                        p.rollover = rollover[0];
                        if (edit) {
                            a.db.updatePool(p);
                        } else {
                            long newId = a.db.insertPool(p);
                            if (openingSpent > 0) {
                                // Book it once, so later spending adds to it
                                // instead of replacing it.
                                long catId = p.categoryId > 0 ? p.categoryId
                                        : Categories.byKeyword(a.db, p.name);
                                a.db.addEntry("expense", openingSpent, newId, 0, catId,
                                        a.getString(R.string.opening_balance_note),
                                        System.currentTimeMillis());
                            }
                        }
                        a.render();
                        return true;
                    }
                });
    }

    private static android.graphics.drawable.GradientDrawable dotShape(Context c, int color,
                                                                       boolean active) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColor(color);
        if (active) {
            d.setStroke(Theme.dp(c, 2), Theme.text);
        }
        return d;
    }

    public static void poolDetail(final MainActivity a, final Pool pool) {
        final android.app.Dialog[] holder = new android.app.Dialog[1];
        LinearLayout content = body(a);
        String month = MonthEngine.currentKey(a);
        long spentValue = a.db.spentForPool(pool.id, month);
        TextView value = Comp.display(a, Money.format(pool.balance), Theme.T_TITLE,
                Theme.spentColor(pool.balance, pool.budget));
        content.addView(value);
        content.addView(Comp.muted(a, a.getString(R.string.pool_of_budget,
                Money.format(pool.budget)), 12));
        View bar = Comp.progress(a, pool.budget - spentValue, pool.budget,
                Marks.poolColor(pool), 5);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 5));
        barParams.topMargin = Theme.dp(a, 12);
        content.addView(bar, barParams);
        detail(a, content, a.getString(R.string.pool_spent_label),
                Money.format(spentValue));
        detail(a, content, a.getString(R.string.percent_spent_label),
                Theme.percentOf(spentValue, pool.budget) + " %");
        if (pool.goal > 0) {
            detail(a, content, a.getString(R.string.pool_goal_label),
                    Text.savedLine(a, a.db.savedForPool(pool.id), pool.goal));
        }
        if (pool.categoryId > 0
                && !Text.categoryName(a, pool.categoryId).equalsIgnoreCase(pool.name)) {
            detail(a, content, a.getString(R.string.field_category),
                    Text.categoryName(a, pool.categoryId));
        }

        List<Tx> recent = a.db.recentForPool(pool.id, 4);
        if (!recent.isEmpty()) {
            content.addView(Comp.sectionHeader(a, a.getString(R.string.pool_recent),
                    null, null));
            for (int i = 0; i < recent.size(); i++) {
                if (i > 0) {
                    content.addView(Comp.divider(a));
                }
                content.addView(TxPage.row(a, recent.get(i), false));
            }
        }
        LinearLayout actions = Comp.row(a);
        actions.setPadding(0, Theme.dp(a, 16), 0, 0);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.rightMargin = Theme.dp(a, 8);
        actions.addView(Comp.secondary(a, a.getString(R.string.action_move),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (holder[0] != null) {
                            holder[0].dismiss();
                        }
                        entry(a, pool.id, "transfer");
                    }
                }), half);
        actions.addView(Comp.secondary(a, a.getString(R.string.action_edit),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (holder[0] != null) {
                            holder[0].dismiss();
                        }
                        pool(a, pool);
                    }
                }), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(actions);

        LinearLayout deleteRow = Comp.row(a);
        deleteRow.setPadding(0, Theme.dp(a, 16), 0, 0);
        deleteRow.addView(Comp.link(a, a.getString(R.string.pool_delete), Theme.danger,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Dlg.confirm(a, a.getString(R.string.action_delete),
                                a.getString(R.string.confirm_delete_pool),
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        if (holder[0] != null) {
                                            holder[0].dismiss();
                                        }
                                        a.db.deletePool(pool.id);
                                        a.render();
                                    }
                                });
                    }
                }));
        content.addView(deleteRow);

        holder[0] = Sheet.show(a, pool.name, content,
                a.getString(R.string.action_add_expense),
                new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        entry(a, pool.id, "expense");
                        return true;
                    }
                });
    }

    // ------------------------------------------------------------------- fixed

    public static void fixed(final MainActivity a, final FixedCost existing) {
        final boolean edit = existing != null;
        final FixedCost f = edit ? existing : new FixedCost();
        final List<Pool> pools = a.db.pools();
        final long[] poolId = {f.poolId};

        LinearLayout content = body(a);
        content.addView(Comp.label(a, a.getString(R.string.field_name)));
        final EditText name = Comp.field(a, f.name, a.getString(R.string.field_name),
                InputType.TYPE_CLASS_TEXT);
        content.addView(name);

        content.addView(Comp.label(a, a.getString(R.string.field_amount)));
        final EditText amount = Comp.amount(a, edit ? Money.plain(f.amount) : "");
        content.addView(amount);

        content.addView(Comp.label(a, a.getString(R.string.field_pool)));
        LinearLayout poolChips = Comp.row(a);
        final TextView none = Comp.chip(a, a.getString(R.string.no_pool), poolId[0] == 0,
                null);
        addChip(poolChips, none);
        final TextView[] poolViews = new TextView[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            poolViews[i] = Comp.chip(a, pool.name, pool.id == poolId[0], null);
            addChip(poolChips, poolViews[i]);
        }
        content.addView(chipScroll(a, poolChips));

        content.addView(Comp.label(a, a.getString(R.string.field_category)));
        final List<Category> fixedCats = a.db.categories("expense", false);
        final long[] fixedCategory = {f.categoryId > 0 ? f.categoryId
                : Categories.byKeyword(a.db, f.name)};
        LinearLayout fixedCatRow = Comp.row(a);
        final TextView[] fixedCatViews = new TextView[fixedCats.size() + 1];
        final boolean[] catTouched = {false};
        fixedCatViews[0] = Comp.chip(a, a.getString(R.string.field_none),
                fixedCategory[0] == 0, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        catTouched[0] = true;
                        fixedCategory[0] = 0;
                        stylePoolChip(a, fixedCatViews[0], true);
                        for (int k = 1; k < fixedCatViews.length; k++) {
                            stylePoolChip(a, fixedCatViews[k], false);
                        }
                    }
                });
        addChip(fixedCatRow, fixedCatViews[0]);
        for (int i = 0; i < fixedCats.size(); i++) {
            final Category cat = fixedCats.get(i);
            final int index = i + 1;
            fixedCatViews[index] = Comp.chip(a, cat.displayName(a),
                    fixedCategory[0] == cat.id, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            catTouched[0] = true;
                            fixedCategory[0] = cat.id;
                            for (int k = 0; k < fixedCatViews.length; k++) {
                                stylePoolChip(a, fixedCatViews[k], k == index);
                            }
                        }
                    });
            addChip(fixedCatRow, fixedCatViews[index]);
        }
        content.addView(chipScroll(a, fixedCatRow));

        // "Miete" typed into the name should light up the rent chip, the same
        // way the entry sheet reads the note. A manual pick still wins.
        name.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (catTouched[0]) {
                    return;
                }
                long guess = Categories.byKeyword(a.db, s.toString());
                fixedCategory[0] = guess;
                stylePoolChip(a, fixedCatViews[0], guess == 0);
                for (int i = 0; i < fixedCats.size(); i++) {
                    stylePoolChip(a, fixedCatViews[i + 1], fixedCats.get(i).id == guess);
                }
            }
        });

        content.addView(Comp.label(a, a.getString(R.string.field_automatic)));
        LinearLayout modeChips = Comp.row(a);
        final int[] mode = {f.auto};
        final int[] modeValues = {-1, 1, 0};
        String[] modes = {
                a.getString(R.string.rollover_global),
                a.getString(R.string.fixed_auto),
                a.getString(R.string.fixed_manual)
        };
        final TextView[] modeViews = new TextView[modes.length];
        for (int i = 0; i < modes.length; i++) {
            final int index = i;
            modeViews[i] = Comp.chip(a, modes[i], mode[0] == modeValues[i],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            mode[0] = modeValues[index];
                            for (int k = 0; k < modeViews.length; k++) {
                                stylePoolChip(a, modeViews[k], k == index);
                            }
                        }
                    });
            addChip(modeChips, modeViews[i]);
        }
        // Three options do not always fit on one line once the user enlarges text.
        content.addView(chipScroll(a, modeChips));

        none.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                poolId[0] = 0;
                stylePoolChip(a, none, true);
                for (int k = 0; k < poolViews.length; k++) {
                    stylePoolChip(a, poolViews[k], false);
                }
            }
        });
        for (int i = 0; i < pools.size(); i++) {
            final int index = i;
            poolViews[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    poolId[0] = pools.get(index).id;
                    stylePoolChip(a, none, false);
                    for (int k = 0; k < poolViews.length; k++) {
                        stylePoolChip(a, poolViews[k], k == index);
                    }
                }
            });
        }

        Sheet.show(a, a.getString(R.string.fixed_title), content,
                a.getString(R.string.action_save),
                edit ? a.getString(R.string.action_delete) : null,
                new Dlg.Action() {
                    @Override
                    public void run() {
                        Dlg.confirm(a, a.getString(R.string.action_delete),
                                a.getString(R.string.confirm_delete_fixed),
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        a.db.deleteFixed(f.id);
                                        a.render();
                                    }
                                });
                    }
                },
                new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        String value = name.getText().toString().trim();
                        if (value.isEmpty()) {
                            a.toast(a.getString(R.string.err_name_required));
                            return false;
                        }
                        Long cents = parse(amount);
                        if (cents == null || cents < 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        boolean bookingChanged = edit && (f.amount != cents
                                || f.poolId != poolId[0]);
                        f.name = value;
                        f.amount = cents;
                        f.poolId = poolId[0];
                        f.auto = mode[0];
                        f.categoryId = fixedCategory[0];
                        if (edit) {
                            a.db.updateFixed(f);
                            if (bookingChanged) {
                                // The old booking no longer matches: remove it and leave the
                                // item open instead of keeping two different truths. Changing
                                // only automatic/manual keeps the paid state (2.2.0).
                                if (f.paidEntryId > 0) {
                                    a.db.deleteEntry(f.paidEntryId);
                                }
                                a.db.clearFixedPaid(f.id);
                            }
                        } else {
                            a.db.insertFixed(f);
                        }
                        a.render();
                        return true;
                    }
                });
    }

    // -------------------------------------------------------------- categories

    public static void category(final MainActivity a, final Category existing) {
        category(a, existing, a.categoriesKind);
    }

    public static void category(final MainActivity a, final Category existing, String defaultKind) {
        final boolean edit = existing != null;
        final Category cat = edit ? existing : new Category();
        if (!edit && defaultKind != null) {
            cat.kind = defaultKind;
        }
        final String[] kind = {cat.kind == null ? "expense" : cat.kind};

        LinearLayout content = body(a);
        if (!edit) {
            content.addView(Comp.label(a, a.getString(R.string.field_type)));
            LinearLayout kindChips = Comp.row(a);
            final TextView expChip = Comp.chip(a, a.getString(R.string.type_expense),
                    "expense".equals(kind[0]), null);
            final TextView incChip = Comp.chip(a, a.getString(R.string.type_income),
                    "income".equals(kind[0]), null);
            expChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    kind[0] = "expense";
                    stylePoolChip(a, expChip, true);
                    stylePoolChip(a, incChip, false);
                }
            });
            incChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    kind[0] = "income";
                    stylePoolChip(a, expChip, false);
                    stylePoolChip(a, incChip, true);
                }
            });
            addChip(kindChips, expChip);
            addChip(kindChips, incChip);
            content.addView(kindChips);
        }
        content.addView(Comp.label(a, a.getString(R.string.field_name)));
        final EditText de = Comp.field(a, cat.nameDe, "", InputType.TYPE_CLASS_TEXT);
        content.addView(de);

        Sheet.show(a, edit ? a.getString(R.string.categories_edit_title)
                        : a.getString(R.string.categories_new), content,
                a.getString(R.string.action_save),
                edit ? a.getString(R.string.action_delete) : null,
                new Dlg.Action() {
                    @Override
                    public void run() {
                        Dlg.confirm(a, a.getString(R.string.action_delete),
                                a.getString(R.string.confirm_delete_category),
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        a.db.deleteCategory(cat.id);
                                        a.render();
                                    }
                                });
                    }
                },
                new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        String german = de.getText().toString().trim();
                        if (german.isEmpty()) {
                            a.toast(a.getString(R.string.err_name_required));
                            return false;
                        }
                        cat.nameDe = german;
                        cat.nameEn = german;
                        cat.kind = kind[0];
                        if (edit) {
                            a.db.updateCategory(cat);
                        } else {
                            a.db.insertCategory(cat);
                        }
                        a.render();
                        return true;
                    }
                });
    }

    // -------------------------------------------------------------- preferences

    public static void income(final MainActivity a) {
        LinearLayout content = body(a);
        content.addView(Comp.label(a, a.getString(R.string.settings_income_amount)));
        final EditText amount = Comp.amount(a,
                Prefs.incomeAmount(a) > 0 ? Money.plain(Prefs.incomeAmount(a)) : "");
        content.addView(amount);

        content.addView(Comp.label(a, a.getString(R.string.setup_income_mode)));
        LinearLayout chips = Comp.row(a);
        final boolean[] fixed = {"fixed".equals(Prefs.incomeMode(a))};
        final TextView auto = Comp.chip(a, a.getString(R.string.settings_income_fixed), fixed[0],
                null);
        final TextView manual = Comp.chip(a, a.getString(R.string.settings_income_manual),
                !fixed[0], null);
        addChip(chips, auto);
        addChip(chips, manual);
        content.addView(chips);
        auto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fixed[0] = true;
                stylePoolChip(a, auto, true);
                stylePoolChip(a, manual, false);
            }
        });
        manual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fixed[0] = false;
                stylePoolChip(a, auto, false);
                stylePoolChip(a, manual, true);
            }
        });

        Sheet.show(a, a.getString(R.string.settings_income), content,
                a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long cents = parse(amount);
                        if (cents == null && !amount.getText().toString().trim().isEmpty()) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        Prefs.setIncomeMode(a, fixed[0] ? "fixed" : "manual");
                        Prefs.setIncomeAmount(a, cents == null ? 0 : cents);
                        a.render();
                        return true;
                    }
                });
    }

    public static void name(final MainActivity a) {
        LinearLayout content = body(a);
        content.addView(Comp.label(a, a.getString(R.string.field_name)));
        final EditText field = Comp.field(a, Prefs.name(a), "", InputType.TYPE_CLASS_TEXT);
        content.addView(field);
        Sheet.show(a, a.getString(R.string.name_dialog_title), content,
                a.getString(R.string.action_save),
                a.getString(R.string.settings_name_remove), new Dlg.Action() {
                    @Override
                    public void run() {
                        Prefs.setName(a, "");
                        a.render();
                    }
                }, new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Prefs.setName(a, field.getText().toString());
                        a.render();
                        return true;
                    }
                });
    }

    public static void theme(final MainActivity a) {
        final String[] values = {"dark", "light", "system"};
        String[] items = {
                a.getString(R.string.settings_theme_dark),
                a.getString(R.string.settings_theme_light),
                a.getString(R.string.settings_theme_system)
        };
        String current = Prefs.theme(a);
        int selected = "light".equals(current) ? 1 : ("system".equals(current) ? 2 : 0);
        Dlg.choose(a, a.getString(R.string.settings_theme), items, selected,
                new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        Prefs.setTheme(a, values[index]);
                        a.applyLookAndFeel();
                    }
                });
    }

    public static void monthStart(final MainActivity a) {
        String[] items = new String[31];
        for (int i = 1; i <= 31; i++) {
            items[i - 1] = a.getString(R.string.settings_month_start_value, i);
        }
        Dlg.choose(a, a.getString(R.string.month_day_title), items,
                Prefs.monthStart(a) - 1, new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        final int day = index + 1;
                        if (day == Prefs.monthStart(a)) {
                            return;
                        }
                        // A different start day can re-key the month in either
                        // direction. Say so before the app switches month.
                        String last = Prefs.lastMonth(a);
                        String next = MonthEngine.key(System.currentTimeMillis(), day);
                        if (last == null || last.isEmpty() || next.equals(last)) {
                            applyMonthStart(a, day);
                            return;
                        }
                        boolean forward = next.compareTo(last) > 0;
                        Dlg.confirm(a, a.getString(R.string.month_day_title),
                                a.getString(forward
                                        ? R.string.month_day_new_month
                                        : R.string.month_day_back),
                                a.getString(R.string.action_ok), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        applyMonthStart(a, day);
                                    }
                                });
                    }
                });
    }

    private static void applyMonthStart(MainActivity a, int day) {
        Prefs.setMonthStart(a, day);
        // The same transition a real month change runs, so the new key gets its
        // income and its pool reset instead of sitting there empty.
        MonthEngine.ensure(a);
        a.render();
    }
}
