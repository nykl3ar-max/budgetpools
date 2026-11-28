package com.budgetpools.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** Every input dialog of the app. */
public class Forms {

    // ------------------------------------------------------------- primitives

    static LinearLayout body(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(c, 20), Ui.dp(c, 12), Ui.dp(c, 20), Ui.dp(c, 4));
        return l;
    }

    static TextView label(Context c, String text) {
        TextView t = Ui.text(c, text, 12, Ui.pal.muted, true);
        t.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 2));
        return t;
    }

    static EditText input(Context c, String value, int type) {
        EditText e = new EditText(c);
        e.setText(value == null ? "" : value);
        e.setInputType(type);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setTextColor(Ui.pal.text);
        e.setHintTextColor(Ui.pal.muted);
        e.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 6));
        return e;
    }

    static EditText amountInput(Context c, String value) {
        return input(c, value, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    }

    static Spinner spinner(Context c, String[] items, int selected) {
        Spinner sp = new Spinner(c);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(c,
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(adapter);
        if (selected >= 0 && selected < items.length) {
            sp.setSelection(selected);
        }
        return sp;
    }

    static void styleChip(TextView t, boolean active) {
        t.setTextColor(active ? Ui.pal.onAccent : Ui.pal.text);
        t.setBackground(Ui.shape(t.getContext(), active ? Ui.pal.accent : Ui.pal.surfaceAlt, 16, null));
        t.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    static Long parseAmount(EditText field) {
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

    private static String[] poolNames(List<Pool> pools) {
        String[] names = new String[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            names[i] = pools.get(i).name;
        }
        return names;
    }

    private static int poolIndex(List<Pool> pools, long id) {
        for (int i = 0; i < pools.size(); i++) {
            if (pools.get(i).id == id) {
                return i;
            }
        }
        return 0;
    }

    // ----------------------------------------------------------------- colour

    public static void color(final MainActivity a, int current, final Dlg.ColorResult cb) {
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(Ui.dp(a, 20), Ui.dp(a, 16), Ui.dp(a, 20), Ui.dp(a, 16));

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(a.getString(R.string.color_dialog_title));
        b.setNegativeButton(a.getString(R.string.action_cancel), null);
        final AlertDialog[] holder = new AlertDialog[1];

        LinearLayout row = null;
        for (int i = 0; i < Ui.POOL_COLORS.length; i++) {
            if (i % 6 == 0) {
                row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
                wrap.addView(row);
            }
            final int color = Ui.POOL_COLORS[i];
            View swatch = new View(a);
            if (color == current) {
                swatch.setBackground(Ui.shape(a, color, 22, Ui.pal.text));
            } else {
                swatch.setBackground(Ui.circle(color));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Ui.dp(a, 40), Ui.dp(a, 40));
            params.rightMargin = Ui.dp(a, 12);
            swatch.setLayoutParams(params);
            swatch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (holder[0] != null) {
                        holder[0].dismiss();
                    }
                    cb.onColor(color);
                }
            });
            if (row != null) {
                row.addView(swatch);
            }
        }

        b.setView(wrap);
        AlertDialog dialog = b.create();
        holder[0] = dialog;
        dialog.show();
    }

    // ------------------------------------------------------------------- pool

    public static void pool(final MainActivity a, final Pool existing) {
        final boolean edit = existing != null;
        final Pool p = edit ? existing : new Pool();
        if (!edit) {
            p.color = Ui.POOL_COLORS[0];
            p.rollover = -1;
        }
        final List<Category> poolCategories = a.db.categories(false);
        final long[] categoryId = {p.categoryId};
        final int[] color = {p.color};
        final View[] dotRef = new View[1];

        LinearLayout content = body(a);

        content.addView(label(a, a.getString(R.string.pool_purpose)));
        HorizontalScrollView purposeScroll = new HorizontalScrollView(a);
        purposeScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout purposeRow = Ui.row(a);
        purposeRow.setPadding(0, Ui.dp(a, 6), 0, 0);
        purposeScroll.addView(purposeRow);
        content.addView(purposeScroll);

        content.addView(label(a, a.getString(R.string.field_name)));
        final EditText name = input(a, p.name, InputType.TYPE_CLASS_TEXT);
        content.addView(name);

        content.addView(label(a, a.getString(R.string.field_budget)));
        final EditText budget = amountInput(a, edit ? Money.plain(p.budget) : "");
        content.addView(budget);

        final EditText spent;
        if (!edit) {
            content.addView(label(a, a.getString(R.string.pool_spent_input)));
            spent = amountInput(a, "");
            content.addView(spent);
            TextView spentHint = Ui.muted(a, a.getString(R.string.pool_spent_hint), 11);
            spentHint.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 4));
            content.addView(spentHint);
        } else {
            spent = null;
        }

        content.addView(label(a, a.getString(R.string.field_color)));
        final View dot = Ui.dot(a, color[0], 20);
        dotRef[0] = dot;
        LinearLayout colorRow = Ui.row(a);
        colorRow.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Ui.dp(a, 20), Ui.dp(a, 20));
        dotParams.rightMargin = Ui.dp(a, 12);
        colorRow.addView(dot, dotParams);
        colorRow.addView(Ui.text(a, "", 14, Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        colorRow.addView(Ui.link(a, a.getString(R.string.action_choose), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.color(a, color[0], new Dlg.ColorResult() {
                            @Override
                            public void onColor(int value) {
                                color[0] = value;
                                dot.setBackground(Ui.circle(value));
                            }
                        });
                    }
                }));
        content.addView(colorRow);

        final LinearLayout advanced = Ui.column(a);
        advanced.setVisibility(View.GONE);
        final EditText balance;
        if (edit) {
            advanced.addView(label(a, a.getString(R.string.field_balance)));
            balance = amountInput(a, Money.plain(p.balance));
            advanced.addView(balance);
        } else {
            balance = null;
        }
        advanced.addView(label(a, a.getString(R.string.pool_goal)));
        final EditText goal = amountInput(a, edit && p.goal > 0 ? Money.plain(p.goal) : "");
        advanced.addView(goal);
        advanced.addView(label(a, a.getString(R.string.field_month_end)));
        String[] rolloverItems = {
                a.getString(R.string.rollover_global),
                a.getString(R.string.rollover_carry),
                a.getString(R.string.rollover_reset)
        };
        final Spinner rollover = spinner(a, rolloverItems, p.rollover + 1);
        advanced.addView(rollover);
        content.addView(advanced);
        content.addView(Ui.link(a, a.getString(R.string.advanced), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        advanced.setVisibility(advanced.getVisibility() == View.VISIBLE
                                ? View.GONE : View.VISIBLE);
                    }
                }));

        final TextView[] purposeChips = new TextView[poolCategories.size()];
        final Runnable[] refreshChips = new Runnable[1];
        refreshChips[0] = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < purposeChips.length; i++) {
                    styleChip(purposeChips[i], poolCategories.get(i).id == categoryId[0]);
                }
            }
        };
        for (int i = 0; i < poolCategories.size(); i++) {
            final Category preset = poolCategories.get(i);
            final int colorIndex = i;
            TextView chip = Ui.chip(a, preset.displayName(a), false, null);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    categoryId[0] = preset.id;
                    if (name.getText().toString().trim().isEmpty()) {
                        name.setText(preset.displayName(a));
                    }
                    color[0] = Ui.POOL_COLORS[colorIndex % Ui.POOL_COLORS.length];
                    if (dotRef[0] != null) {
                        dotRef[0].setBackground(Ui.circle(color[0]));
                    }
                    refreshChips[0].run();
                }
            });
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Ui.dp(a, 6);
            purposeRow.addView(chip, chipParams);
            purposeChips[i] = chip;
        }
        refreshChips[0].run();

        Dlg.form(a, edit ? a.getString(R.string.pool_edit_title) : a.getString(R.string.pool_new_title),
                content, a.getString(R.string.action_save),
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
                        Long budgetValue = parseAmount(budget);
                        if (budgetValue == null) {
                            if (!budget.getText().toString().trim().isEmpty()) {
                                a.toast(a.getString(R.string.err_amount_invalid));
                                return false;
                            }
                            budgetValue = 0L;
                        }
                        Long balanceValue;
                        if (edit) {
                            balanceValue = parseAmount(balance);
                            if (balanceValue == null) {
                                if (!balance.getText().toString().trim().isEmpty()) {
                                    a.toast(a.getString(R.string.err_amount_invalid));
                                    return false;
                                }
                                balanceValue = p.balance;
                            }
                        } else {
                            Long spentValue = parseAmount(spent);
                            if (spentValue == null) {
                                if (!spent.getText().toString().trim().isEmpty()) {
                                    a.toast(a.getString(R.string.err_amount_invalid));
                                    return false;
                                }
                                spentValue = 0L;
                            }
                            balanceValue = budgetValue - spentValue;
                        }
                        p.name = value;
                        p.budget = budgetValue;
                        p.balance = balanceValue;
                        Long goalValue = parseAmount(goal);
                        if (goalValue == null) {
                            if (!goal.getText().toString().trim().isEmpty()) {
                                a.toast(a.getString(R.string.err_amount_invalid));
                                return false;
                            }
                            goalValue = 0L;
                        }
                        p.goal = goalValue;
                        p.color = color[0];
                        p.rollover = rollover.getSelectedItemPosition() - 1;
                        p.categoryId = categoryId[0];
                        if (edit) {
                            a.db.updatePool(p);
                        } else {
                            a.db.insertPool(p);
                        }
                        a.render();
                        return true;
                    }
                });
    }

    // ------------------------------------------------------------------ entry

    /**
     * Single entry form for all booking types. The type chips switch the visible
     * fields, so one dialog replaces the former type chooser plus form.
     */
    public static void entry(final MainActivity a, long presetPoolId, String presetType) {
        final List<Pool> pools = a.db.pools();
        if (pools.isEmpty()) {
            a.toast(a.getString(R.string.pools_empty));
            return;
        }

        final boolean cashOn = Prefs.cashEnabled(a);
        final String[] types;
        if (cashOn) {
            types = pools.size() >= 2
                    ? new String[]{"expense", "income", "saving", "transfer", "cash_in", "cash_out"}
                    : new String[]{"expense", "income", "saving", "cash_in", "cash_out"};
        } else {
            types = pools.size() >= 2
                    ? new String[]{"expense", "income", "saving", "transfer"}
                    : new String[]{"expense", "income", "saving"};
        }

        final String[] current = {presetType == null ? "expense" : presetType};
        boolean known = false;
        for (String t : types) {
            if (t.equals(current[0])) {
                known = true;
            }
        }
        if (!known) {
            current[0] = "expense";
        }

        LinearLayout content = body(a);
        content.addView(label(a, a.getString(R.string.field_type)));

        HorizontalScrollView chipScroll = new HorizontalScrollView(a);
        chipScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout chipRow = Ui.row(a);
        chipRow.setPadding(0, Ui.dp(a, 4), 0, 0);
        chipScroll.addView(chipRow);
        content.addView(chipScroll);

        content.addView(label(a, a.getString(R.string.field_amount)));
        final EditText amount = amountInput(a, "");
        content.addView(amount);

        final LinearLayout poolGroup = Ui.column(a);
        final TextView poolLabel = label(a, a.getString(R.string.field_pool));
        poolGroup.addView(poolLabel);
        final Spinner pool = spinner(a, poolNames(pools), poolIndex(pools, presetPoolId));
        poolGroup.addView(pool);
        content.addView(poolGroup);

        final TextView preview = Ui.text(a, "", 12, Ui.pal.muted, false);
        preview.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 2));
        content.addView(preview);
        final Runnable[] refreshPreview = new Runnable[1];
        refreshPreview[0] = new Runnable() {
            @Override
            public void run() {
                if (!"expense".equals(current[0])) {
                    preview.setVisibility(View.GONE);
                    return;
                }
                preview.setVisibility(View.VISIBLE);
                Pool poolModel = pools.get(pool.getSelectedItemPosition());
                Long value = parseAmount(amount);
                if (value == null || value <= 0) {
                    preview.setText(a.getString(R.string.entry_preview_hint,
                            poolModel.name, Money.format(poolModel.balance)));
                    preview.setTextColor(Ui.pal.muted);
                    return;
                }
                long after = poolModel.balance - value;
                preview.setText(a.getString(R.string.entry_preview,
                        poolModel.name, Money.format(after)));
                preview.setTextColor(Ui.spentColor(after, poolModel.budget));
            }
        };

        final LinearLayout toGroup = Ui.column(a);
        toGroup.addView(label(a, a.getString(R.string.field_to_pool)));
        final Spinner to = spinner(a, poolNames(pools),
                (poolIndex(pools, presetPoolId) + 1) % pools.size());
        toGroup.addView(to);
        content.addView(toGroup);

        final List<Category> categories = a.db.categories(false);
        final LinearLayout categoryGroup = Ui.column(a);
        categoryGroup.addView(label(a, a.getString(R.string.field_category)));
        String[] catNames = new String[categories.size() + 1];
        catNames[0] = a.getString(R.string.field_none);
        for (int i = 0; i < categories.size(); i++) {
            catNames[i + 1] = categories.get(i).displayName(a);
        }
        final Spinner category = spinner(a, catNames, 0);
        categoryGroup.addView(category);
        content.addView(categoryGroup);

        // A category with a linked pool preselects that pool.
        category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position <= 0) {
                    return;
                }
                long categoryId = categories.get(position - 1).id;
                for (int i = 0; i < pools.size(); i++) {
                    if (pools.get(i).categoryId == categoryId) {
                        pool.setSelection(i);
                        break;
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Nothing to do.
            }
        });

        final long[] ts = {System.currentTimeMillis()};
        content.addView(label(a, a.getString(R.string.field_date)));
        final TextView dateValue = Ui.text(a, Text.date(a, ts[0]), 16, Ui.pal.text, false);
        dateValue.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        content.addView(dateValue);
        dateValue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(ts[0]);
                DatePickerDialog picker = new DatePickerDialog(a,
                        new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int day) {
                                Calendar chosen = Calendar.getInstance();
                                chosen.setTimeInMillis(ts[0]);
                                chosen.set(Calendar.YEAR, year);
                                chosen.set(Calendar.MONTH, month);
                                chosen.set(Calendar.DAY_OF_MONTH, day);
                                ts[0] = chosen.getTimeInMillis();
                                dateValue.setText(Text.date(a, ts[0]));
                            }
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH));
                picker.show();
            }
        });

        content.addView(label(a, a.getString(R.string.field_note)));
        final EditText note = input(a, "", InputType.TYPE_CLASS_TEXT);
        content.addView(note);

        final LinearLayout payGroup = Ui.column(a);
        payGroup.addView(label(a, a.getString(R.string.field_payment)));
        final String[] payment = {"account", "cash"};
        final TextView[] payChips = new TextView[2];
        final Runnable[] syncPayment = new Runnable[1];
        syncPayment[0] = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < payChips.length; i++) {
                    styleChip(payChips[i], payment[i].equals(payment[0])
                            ? payment[i].equals("account") : false);
                }
            }
        };
        LinearLayout payRow = Ui.row(a);
        String[] payLabels = cashOn
                ? new String[]{a.getString(R.string.payment_account),
                        a.getString(R.string.payment_cash)}
                : new String[]{a.getString(R.string.payment_account)};
        for (int i = 0; i < payLabels.length; i++) {
            final int index = i;
            TextView chip = Ui.chip(a, payLabels[i], false, null);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean cash = index == 1;
                    payment[0] = cash ? "cash" : "account";
                    for (int k = 0; k < payChips.length; k++) {
                        styleChip(payChips[k], (k == 1) == cash);
                    }
                }
            });
            LinearLayout.LayoutParams payParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            payParams.rightMargin = Ui.dp(a, 6);
            payRow.addView(chip, payParams);
            payChips[i] = chip;
        }
        styleChip(payChips[0], true);
        payGroup.addView(payRow);
        content.addView(payGroup);

        final TextView[] chips = new TextView[types.length];
        final Runnable[] sync = new Runnable[1];
        sync[0] = new Runnable() {
            @Override
            public void run() {
                boolean cash = "cash_in".equals(current[0]) || "cash_out".equals(current[0]);
                boolean transfer = "transfer".equals(current[0]);
                boolean withCategory = "expense".equals(current[0]) || "income".equals(current[0]);
                poolGroup.setVisibility(cash ? View.GONE : View.VISIBLE);
                toGroup.setVisibility(transfer ? View.VISIBLE : View.GONE);
                categoryGroup.setVisibility(withCategory ? View.VISIBLE : View.GONE);
                payGroup.setVisibility("expense".equals(current[0]) ? View.VISIBLE : View.GONE);
                poolLabel.setText(a.getString(transfer
                        ? R.string.field_from_pool : R.string.field_pool));
                for (int i = 0; i < types.length; i++) {
                    styleChip(chips[i], types[i].equals(current[0]));
                }
                refreshPreview[0].run();
            }
        };

        for (int i = 0; i < types.length; i++) {
            final String type = types[i];
            TextView chip = Ui.chip(a, Text.typeLabel(a, type), false, null);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    current[0] = type;
                    sync[0].run();
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Ui.dp(a, 6);
            chipRow.addView(chip, params);
            chips[i] = chip;
        }
        sync[0].run();

        amount.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshPreview[0].run();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        pool.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshPreview[0].run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        Dlg.form(a, a.getString(R.string.action_add_entry), content,
                a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long value = parseAmount(amount);
                        if (value == null || value <= 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        boolean cash = "cash_in".equals(current[0]) || "cash_out".equals(current[0]);
                        boolean transfer = "transfer".equals(current[0]);
                        boolean withCategory = "expense".equals(current[0])
                                || "income".equals(current[0]);
                        long poolId = cash ? 0 : pools.get(pool.getSelectedItemPosition()).id;
                        long dstId = transfer ? pools.get(to.getSelectedItemPosition()).id : 0;
                        if (transfer && poolId == dstId) {
                            a.toast(a.getString(R.string.err_same_pool));
                            return false;
                        }
                        long categoryId = withCategory && category.getSelectedItemPosition() > 0
                                ? categories.get(category.getSelectedItemPosition() - 1).id : 0;
                        String noteText = note.getText().toString().trim();
                        a.db.addEntry(current[0], value, poolId, dstId, categoryId,
                                noteText, ts[0]);
                        if ("expense".equals(current[0]) && "cash".equals(payment[0])) {
                            a.db.addEntry("cash_out", value, 0, 0, 0, noteText, ts[0]);
                        }
                        a.render();
                        return true;
                    }
                });
    }

    public static void entryDetail(final MainActivity a, final Tx tx) {
        LinearLayout content = body(a);
        detailRow(a, content, a.getString(R.string.field_type), Text.typeLabel(a, tx.type));
        detailRow(a, content, a.getString(R.string.field_amount),
                Text.incoming(tx.type) ? Money.format(tx.amount) : "-" + Money.format(tx.amount));
        if (tx.poolId > 0) {
            detailRow(a, content, a.getString(R.string.field_pool), Text.poolName(a, tx.poolId));
        }
        if (tx.dstPoolId > 0) {
            detailRow(a, content, a.getString(R.string.field_to_pool), Text.poolName(a, tx.dstPoolId));
        }
        if (tx.categoryId > 0) {
            detailRow(a, content, a.getString(R.string.field_category),
                    Text.categoryName(a, tx.categoryId));
        }
        detailRow(a, content, a.getString(R.string.field_date), Text.date(a, tx.ts));
        if (!tx.note.isEmpty()) {
            detailRow(a, content, a.getString(R.string.field_note), tx.note);
        }
        if ("cash_in".equals(tx.type) || "cash_out".equals(tx.type)) {
            TextView hint = Ui.muted(a, a.getString(R.string.tx_cash_note), 12);
            hint.setPadding(0, Ui.dp(a, 12), 0, 0);
            content.addView(hint);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(a.getString(R.string.tx_detail_title));
        ScrollView scroll = new ScrollView(a);
        scroll.addView(content);
        b.setView(scroll);
        b.setPositiveButton(a.getString(R.string.action_close), null);
        b.setNegativeButton(a.getString(R.string.action_delete),
                new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        Dlg.confirm(a, a.getString(R.string.action_delete),
                                a.getString(R.string.tx_delete_confirm),
                                a.getString(R.string.action_delete), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        a.db.deleteEntry(tx.id);
                                        a.render();
                                    }
                                });
                    }
                });
        b.show();
    }

    private static void detailRow(Context c, LinearLayout parent, String key, String value) {
        LinearLayout row = Ui.row(c);
        row.setPadding(0, Ui.dp(c, 8), 0, 0);
        row.addView(Ui.muted(c, key, 13), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(c, value, 14, Ui.pal.text, true));
        parent.addView(row);
    }

    // ------------------------------------------------------------- fixed cost

    public static void fixed(final MainActivity a, final FixedCost existing) {
        final boolean edit = existing != null;
        final FixedCost f = edit ? existing : new FixedCost();
        final List<Pool> pools = a.db.pools();

        LinearLayout content = body(a);
        content.addView(label(a, a.getString(R.string.field_name)));
        final EditText name = input(a, f.name, InputType.TYPE_CLASS_TEXT);
        content.addView(name);

        content.addView(label(a, a.getString(R.string.field_amount)));
        final EditText amount = amountInput(a, edit ? Money.plain(f.amount) : "");
        content.addView(amount);

        Spinner poolSpinner = null;
        if (!pools.isEmpty()) {
            content.addView(label(a, a.getString(R.string.field_pool)));
            poolSpinner = spinner(a, poolNames(pools), poolIndex(pools, f.poolId));
            content.addView(poolSpinner);
        }

        content.addView(label(a, a.getString(R.string.field_automatic)));
        String[] handling = {
                a.getString(R.string.rollover_global),
                a.getString(R.string.fixed_auto),
                a.getString(R.string.fixed_manual)
        };
        final Spinner auto = spinner(a, handling, f.auto + 1);
        content.addView(auto);

        final Spinner pool = poolSpinner;
        Dlg.form(a, a.getString(R.string.fixed_title), content,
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
                        Long cents = parseAmount(amount);
                        if (cents == null || cents < 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        f.name = value;
                        f.amount = cents;
                        f.poolId = pool == null || pools.isEmpty()
                                ? 0 : pools.get(pool.getSelectedItemPosition()).id;
                        f.auto = auto.getSelectedItemPosition() - 1;
                        if (edit) {
                            a.db.updateFixed(f);
                        } else {
                            a.db.insertFixed(f);
                        }
                        a.render();
                        return true;
                    }
                });
    }

    // ------------------------------------------------------------- categories

    public static void category(final MainActivity a, final Category existing) {
        final boolean edit = existing != null;
        final Category cat = edit ? existing : new Category();

        LinearLayout content = body(a);
        content.addView(label(a, a.getString(R.string.field_german_name)));
        final EditText de = input(a, cat.nameDe, InputType.TYPE_CLASS_TEXT);
        content.addView(de);

        content.addView(label(a, a.getString(R.string.field_english_name)));
        final EditText en = input(a, cat.nameEn, InputType.TYPE_CLASS_TEXT);
        content.addView(en);

        Dlg.form(a, edit ? a.getString(R.string.categories_edit_title)
                        : a.getString(R.string.categories_new),
                content, a.getString(R.string.action_save),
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
                        String english = en.getText().toString().trim();
                        if (german.isEmpty() && english.isEmpty()) {
                            a.toast(a.getString(R.string.err_name_required));
                            return false;
                        }
                        if (german.isEmpty()) {
                            german = english;
                        }
                        if (english.isEmpty()) {
                            english = german;
                        }
                        cat.nameDe = german;
                        cat.nameEn = english;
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

    // ------------------------------------------------------------ preferences

    public static void name(final MainActivity a) {
        LinearLayout content = body(a);
        content.addView(label(a, a.getString(R.string.field_name)));
        final EditText field = input(a, Prefs.name(a), InputType.TYPE_CLASS_TEXT);
        content.addView(field);
        Dlg.form(a, a.getString(R.string.name_dialog_title), content,
                a.getString(R.string.action_save),
                a.getString(R.string.settings_name_remove),
                new Dlg.Action() {
                    @Override
                    public void run() {
                        Prefs.setName(a, "");
                        a.render();
                    }
                },
                new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Prefs.setName(a, field.getText().toString());
                        a.render();
                        return true;
                    }
                });
    }

    public static void currency(final MainActivity a, final Runnable after) {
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
                        Prefs.setCurrency(a, codes[index]);
                        Money.configure(a);
                        if (after != null) {
                            after.run();
                        }
                        a.render();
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
                        Prefs.setMonthStart(a, index + 1);
                        Prefs.setLastMonth(a, MonthEngine.currentKey(a));
                        a.render();
                    }
                });
    }

    public static void language(final MainActivity a) {
        String[] items = {"Deutsch", "English", "Polski"};
        String lang = Prefs.lang(a);
        int selected = "en".equals(lang) ? 1 : ("pl".equals(lang) ? 2 : 0);
        Dlg.choose(a, a.getString(R.string.settings_language), items, selected,
                new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        Prefs.setLang(a, index == 0 ? "de" : (index == 1 ? "en" : "pl"));
                        a.applyLookAndFeel();
                    }
                });
    }

    public static void theme(final MainActivity a) {
        String[] items = {
                a.getString(R.string.settings_theme_light),
                a.getString(R.string.settings_theme_dark),
                a.getString(R.string.settings_theme_system)
        };
        final String[] values = {"light", "dark", "system"};
        String current = Prefs.theme(a);
        int selected = "light".equals(current) ? 0 : ("dark".equals(current) ? 1 : 2);
        Dlg.choose(a, a.getString(R.string.settings_theme), items, selected,
                new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        Prefs.setTheme(a, values[index]);
                        a.applyLookAndFeel();
                    }
                });
    }

    public static void income(final MainActivity a) {
        LinearLayout content = body(a);
        content.addView(label(a, a.getString(R.string.settings_income)));
        String[] modes = {
                a.getString(R.string.settings_income_fixed),
                a.getString(R.string.settings_income_manual)
        };
        final Spinner mode = spinner(a, modes, "fixed".equals(Prefs.incomeMode(a)) ? 0 : 1);
        content.addView(mode);

        content.addView(label(a, a.getString(R.string.settings_income_amount)));
        final EditText amount = amountInput(a,
                Prefs.incomeAmount(a) > 0 ? Money.plain(Prefs.incomeAmount(a)) : "");
        content.addView(amount);

        Dlg.form(a, a.getString(R.string.settings_income), content,
                a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long cents = parseAmount(amount);
                        if (cents == null && !amount.getText().toString().trim().isEmpty()) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        Prefs.setIncomeMode(a, mode.getSelectedItemPosition() == 0 ? "fixed" : "manual");
                        Prefs.setIncomeAmount(a, cents == null ? 0 : cents);
                        a.render();
                        return true;
                    }
                });
    }

    public static void totalColor(final MainActivity a) {
        color(a, Prefs.totalColor(a), new Dlg.ColorResult() {
            @Override
            public void onColor(int value) {
                Prefs.setTotalColor(a, value);
                a.render();
            }
        });
    }
}
