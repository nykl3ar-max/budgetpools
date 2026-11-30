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
        params.rightMargin = Theme.dp(row.getContext(), 6);
        row.addView(chip, params);
    }

    private static void addGap(Context c, LinearLayout parent, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, Theme.dp(c, dp)));
        parent.addView(v);
    }

    // ------------------------------------------------------------------- entry

    public static void entry(final MainActivity a, long presetPoolId, String presetType) {
        entry(a, presetPoolId, presetType, null);
    }

    /** Opens the same sheet with an existing booking filled in; its type is fixed. */
    public static void editEntry(final MainActivity a, Tx tx) {
        entry(a, tx.poolId, tx.type, tx);
    }

    static void entry(final MainActivity a, long presetPoolId, String presetType,
                      final Tx editTx) {
        final boolean edit = editTx != null;
        final List<Pool> pools = a.db.pools();
        if (!edit && pools.isEmpty()
                && ("saving".equals(presetType) || "transfer".equals(presetType))) {
            a.toast(a.getString(R.string.pools_empty));
            return;
        }
        final boolean cashOn = Prefs.cashEnabled(a);
        final String[] types;
        if (edit) {
            types = new String[]{editTx.type};
        } else if (pools.isEmpty()) {
            // Without a pool an expense is still everyday life: it comes from the free money.
            types = cashOn
                    ? new String[]{"expense", "income", "cash_in", "cash_out"}
                    : new String[]{"expense", "income"};
        } else if (pools.size() >= 2) {
            types = cashOn
                    ? new String[]{"expense", "income", "saving", "transfer", "cash_in", "cash_out"}
                    : new String[]{"expense", "income", "saving", "transfer"};
        } else {
            types = cashOn
                    ? new String[]{"expense", "income", "saving", "cash_in", "cash_out"}
                    : new String[]{"expense", "income", "saving"};
        }
        final String[] current = {edit ? editTx.type
                : (presetType == null ? types[0] : presetType)};
        boolean known = false;
        for (String t : types) {
            if (t.equals(current[0])) {
                known = true;
            }
        }
        if (!known) {
            current[0] = types[0];
        }

        final LinearLayout content = body(a);
        final View[] typeBlocks = new View[5];
        final Runnable[] refreshPreview0 = new Runnable[1];
        final Runnable[] refreshCats0 = new Runnable[1];

        LinearLayout typeWrap = Comp.col(a);
        LinearLayout typeRow = null;
        final TextView[] typeChips = new TextView[types.length];
        final int perRow = types.length == 4 ? 2 : 3;
        for (int i = 0; i < types.length; i++) {
            final String type = types[i];
            if (i % perRow == 0) {
                typeRow = Comp.row(a);
                if (i > 0) {
                    typeRow.setPadding(0, Theme.dp(a, 6), 0, 0);
                }
                typeWrap.addView(typeRow);
            }
            typeChips[i] = Comp.chip(a, Text.typeLabel(a, type), false,
                    edit ? null : new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            current[0] = type;
                            refreshTypes(a, types, typeChips, current[0]);
                            entrySync(a, current[0], typeBlocks, cashOn, !pools.isEmpty());
                            if (refreshCats0[0] != null) {
                                refreshCats0[0].run();
                            }
                            refreshPreview0[0].run();
                        }
                    });
            addChip(typeRow, typeChips[i]);
        }
        content.addView(typeWrap);

        content.addView(Comp.label(a, a.getString(R.string.field_amount)));
        final EditText amount = Comp.amount(a, edit ? Money.plain(editTx.amount) : "");
        amount.setTextSize(26);
        content.addView(amount);

        long startPool = edit ? editTx.poolId
                : (presetPoolId > 0 ? presetPoolId : (pools.isEmpty() ? 0 : pools.get(0).id));
        final long[] poolId = {pools.isEmpty() ? 0
                : (startPool > 0 ? pools.get(indexOfPool(pools, startPool)).id : 0)};
        long initialDst = 0;
        if (edit) {
            for (Pool p : pools) {
                if (p.id == editTx.dstPoolId) {
                    initialDst = editTx.dstPoolId;
                }
            }
        } else if (pools.size() >= 2) {
            initialDst = pools.get((indexOfPool(pools, startPool) + 1) % pools.size()).id;
        }
        final long[] dstId = {initialDst};
        final long[] categoryId = {edit ? editTx.categoryId : 0};

        final LinearLayout poolChips = Comp.row(a);
        final TextView[] poolChipViews = new TextView[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            poolChipViews[i] = Comp.chip(a, pool.name, pool.id == poolId[0],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            poolId[0] = pool.id;
                            for (int k = 0; k < pools.size(); k++) {
                                stylePoolChip(a, poolChipViews[k], pools.get(k).id == poolId[0]);
                            }
                            refreshPreview0[0].run();
                        }
                    });
            addChip(poolChips, poolChipViews[i]);
        }
        final LinearLayout poolBlock = labelled(a, a.getString(R.string.field_pool),
                chipScroll(a, poolChips));
        content.addView(poolBlock);

        final LinearLayout toChips = Comp.row(a);
        final TextView[] toChipViews = new TextView[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            toChipViews[i] = Comp.chip(a, pool.name, pool.id == dstId[0],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dstId[0] = pool.id;
                            for (int k = 0; k < pools.size(); k++) {
                                stylePoolChip(a, toChipViews[k], pools.get(k).id == dstId[0]);
                            }
                        }
                    });
            addChip(toChips, toChipViews[i]);
        }
        final LinearLayout toBlock = labelled(a, a.getString(R.string.field_to_pool),
                chipScroll(a, toChips));
        content.addView(toBlock);

        final LinearLayout catChips = Comp.row(a);
        final String[] lastCatKind = {""};
        refreshCats0[0] = new Runnable() {
            @Override
            public void run() {
                String kind = "income".equals(current[0]) ? "income" : "expense";
                if (kind.equals(lastCatKind[0])) {
                    return;
                }
                // On the first build the preset category of an edited entry is kept;
                // switching the type on purpose still starts from "none".
                if (!lastCatKind[0].isEmpty()) {
                    categoryId[0] = 0;
                }
                lastCatKind[0] = kind;
                catChips.removeAllViews();
                final List<Category> list = a.db.categories(kind, false);
                final TextView[] catChipViews = new TextView[list.size() + 1];
                catChipViews[0] = Comp.chip(a, a.getString(R.string.field_none), true,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                categoryId[0] = 0;
                                for (int k = 0; k < catChipViews.length; k++) {
                                    stylePoolChip(a, catChipViews[k], k == 0);
                                }
                            }
                        });
                addChip(catChips, catChipViews[0]);
                for (int i = 0; i < list.size(); i++) {
                    final Category cat = list.get(i);
                    final int index = i + 1;
                    catChipViews[index] = Comp.chip(a, cat.displayName(a), false,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    categoryId[0] = cat.id;
                                    for (int k = 0; k < catChipViews.length; k++) {
                                        stylePoolChip(a, catChipViews[k], k == index);
                                    }
                                    if ("expense".equals(current[0])) {
                                        for (int k = 0; k < pools.size(); k++) {
                                            if (pools.get(k).categoryId == cat.id) {
                                                poolId[0] = pools.get(k).id;
                                                for (int j = 0; j < pools.size(); j++) {
                                                    stylePoolChip(a, poolChipViews[j],
                                                            pools.get(j).id == poolId[0]);
                                                }
                                            }
                                        }
                                    }
                                    refreshPreview0[0].run();
                                }
                            });
                    addChip(catChips, catChipViews[index]);
                }
                if (categoryId[0] > 0) {
                    for (int i = 0; i < list.size(); i++) {
                        if (list.get(i).id == categoryId[0]) {
                            stylePoolChip(a, catChipViews[0], false);
                            stylePoolChip(a, catChipViews[i + 1], true);
                            break;
                        }
                    }
                }
            }
        };
        refreshCats0[0].run();
        final LinearLayout catBlock = labelled(a, a.getString(R.string.field_category),
                chipScroll(a, catChips));
        content.addView(catBlock);

        final TextView preview = Comp.muted(a, "", 12);
        preview.setPadding(0, Theme.dp(a, 10), 0, 0);
        content.addView(preview);

        final long[] ts = {edit ? editTx.ts : System.currentTimeMillis()};
        final LinearLayout[] dateHolder = new LinearLayout[1];
        dateHolder[0] = Comp.settingFlat(a, a.getString(R.string.field_date),
                Text.date(a, ts[0]), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(ts[0]);
                        new DatePickerDialog(a, new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int day) {
                                Calendar chosen = Calendar.getInstance();
                                chosen.setTimeInMillis(ts[0]);
                                chosen.set(year, month, day);
                                ts[0] = chosen.getTimeInMillis();
                                ((TextView) dateHolder[0].getChildAt(1))
                                        .setText(Text.date(a, ts[0]));
                            }
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)).show();
                    }
                });
        content.addView(dateHolder[0]);

        content.addView(Comp.label(a, a.getString(R.string.field_note)));
        final EditText note = Comp.field(a, edit ? editTx.note : "", "", InputType.TYPE_CLASS_TEXT);
        content.addView(note);

        final LinearLayout payChips = Comp.row(a);
        final boolean[] useCash = {edit && a.db.cashChildId(editTx.id) > 0};
        final TextView[] payViews = new TextView[2];
        payViews[0] = Comp.chip(a, a.getString(R.string.payment_account), !useCash[0],
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        useCash[0] = false;
                        stylePoolChip(a, payViews[0], true);
                        stylePoolChip(a, payViews[1], false);
                    }
                });
        payViews[1] = Comp.chip(a, a.getString(R.string.payment_cash), useCash[0],
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        useCash[0] = true;
                        stylePoolChip(a, payViews[0], false);
                        stylePoolChip(a, payViews[1], true);
                    }
                });
        addChip(payChips, payViews[0]);
        addChip(payChips, payViews[1]);
        final LinearLayout paymentBlock = labelled(a, a.getString(R.string.field_payment),
                payChips);
        content.addView(paymentBlock);

        typeBlocks[0] = poolBlock;
        typeBlocks[1] = toBlock;
        typeBlocks[2] = catBlock;
        typeBlocks[3] = paymentBlock;
        typeBlocks[4] = preview;
        refreshPreview0[0] = new Runnable() {
            @Override
            public void run() {
                if (!"expense".equals(current[0])) {
                    return;
                }
                Pool pool = null;
                for (Pool p : pools) {
                    if (p.id == poolId[0]) {
                        pool = p;
                    }
                }
                if (pool == null) {
                    return;
                }
                Long value = parse(amount);
                if (value == null || value <= 0) {
                    preview.setText(a.getString(R.string.entry_preview_hint, pool.name,
                            Money.format(pool.balance)));
                    preview.setTextColor(Theme.muted);
                } else {
                    long after = pool.balance - value;
                    preview.setText(a.getString(R.string.entry_preview, pool.name,
                            Money.format(after)));
                    preview.setTextColor(Theme.spentColor(after, pool.budget));
                }
            }
        };

        amount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshPreview0[0].run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        refreshTypes(a, types, typeChips, current[0]);
        entrySync(a, current[0], typeBlocks, cashOn, !pools.isEmpty());
        refreshPreview0[0].run();

        Sheet.show(a, a.getString(edit ? R.string.entry_edit_title : R.string.action_add_entry),
                content, a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long value = parse(amount);
                        if (value == null || value <= 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        boolean cash = "cash_in".equals(current[0]) || "cash_out".equals(current[0]);
                        boolean income = "income".equals(current[0]);
                        boolean transfer = "transfer".equals(current[0]);
                        boolean withCategory = "expense".equals(current[0]) || income;
                        long sourceId = (cash || income) ? 0 : poolId[0];
                        long destId = transfer ? dstId[0] : 0;
                        if (transfer && sourceId == destId) {
                            a.toast(a.getString(R.string.err_same_pool));
                            return false;
                        }
                        long catId = withCategory ? categoryId[0] : 0;
                        String noteText = note.getText().toString().trim();
                        if (edit) {
                            a.db.replaceEntry(editTx.id, current[0], value, sourceId, destId,
                                    catId, noteText, ts[0]);
                            long cashChild = a.db.cashChildId(editTx.id);
                            boolean wantsCash = "expense".equals(current[0]) && useCash[0];
                            if (wantsCash && cashChild > 0) {
                                a.db.replaceEntry(cashChild, "cash_out", value, 0, 0, 0,
                                        noteText, ts[0]);
                            } else if (wantsCash) {
                                a.db.addEntry("cash_out", value, 0, 0, 0, noteText, ts[0],
                                        editTx.id);
                            } else if (cashChild > 0) {
                                a.db.deleteEntry(cashChild);
                            }
                        } else {
                            long id = a.db.addEntry(current[0], value, sourceId, destId, catId,
                                    noteText, ts[0]);
                            if ("expense".equals(current[0]) && useCash[0]) {
                                a.db.addEntry("cash_out", value, 0, 0, 0, noteText, ts[0], id);
                            }
                        }
                        a.render();
                        return true;
                    }
                });
    }

    private static LinearLayout labelled(Context c, String label, View child) {
        LinearLayout block = Comp.col(c);
        block.addView(Comp.label(c, label));
        block.addView(child);
        return block;
    }

    private static void entrySync(Context c, String type, View[] blocks, boolean cashOn,
                                  boolean hasPools) {
        boolean cash = "cash_in".equals(type) || "cash_out".equals(type);
        boolean income = "income".equals(type);
        boolean transfer = "transfer".equals(type);
        boolean withCategory = "expense".equals(type) || income;
        blocks[0].setVisibility((cash || income || !hasPools) ? View.GONE : View.VISIBLE);
        blocks[1].setVisibility(transfer ? View.VISIBLE : View.GONE);
        blocks[2].setVisibility(withCategory ? View.VISIBLE : View.GONE);
        blocks[3].setVisibility("expense".equals(type) && cashOn ? View.VISIBLE : View.GONE);
        blocks[4].setVisibility("expense".equals(type) && hasPools ? View.VISIBLE : View.GONE);
    }

    private static void refreshTypes(Context c, String[] types, TextView[] chips, String active) {
        for (int i = 0; i < types.length; i++) {
            boolean on = types[i].equals(active);
            stylePoolChip(c, chips[i], on);
        }
    }

    private static void stylePoolChip(Context c, TextView chip, boolean active) {
        chip.setTextColor(active ? Theme.onAccent : Theme.text);
        chip.setBackground(Comp.shape(c, active ? Theme.accent : Theme.raised, 20,
                active ? null : Theme.line));
        chip.setTypeface(active ? android.graphics.Typeface.DEFAULT_BOLD
                : android.graphics.Typeface.DEFAULT);
    }

    private static void setVisible(View v, boolean visible) {
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public static void entryDetail(final MainActivity a, final Tx tx) {
        final android.app.Dialog[] holder = new android.app.Dialog[1];
        LinearLayout content = body(a);
        detail(a, content, a.getString(R.string.field_type), Text.typeLabel(a, tx.type));
        detail(a, content, a.getString(R.string.field_amount),
                Text.incoming(tx.type) ? "+" + Money.format(tx.amount)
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
        editParams.topMargin = Theme.dp(a, 18);
        content.addView(editButton, editParams);
        if ("cash_in".equals(tx.type) || "cash_out".equals(tx.type)) {
            TextView hint = Comp.muted(a, a.getString(R.string.tx_cash_note), 12);
            hint.setPadding(0, Theme.dp(a, 12), 0, 0);
            content.addView(hint);
        }
        LinearLayout deleteRow = Comp.row(a);
        deleteRow.setPadding(0, Theme.dp(a, 18), 0, 0);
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
        row.addView(Comp.muted(c, label, 13),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Comp.money(c, value, 14, Theme.text, true));
        parent.addView(row);
    }

    // -------------------------------------------------------------------- pool

    public static void pool(final MainActivity a, final Pool existing) {
        final boolean edit = existing != null;
        final Pool p = edit ? existing : new Pool();
        if (!edit) {
            p.color = Theme.poolColors(a.db.poolCount());
        }
        final List<Category> categories = a.db.categories("expense", false);
        final long[] categoryId = {p.categoryId};
        final int[] color = {p.color};

        LinearLayout content = body(a);

        content.addView(Comp.label(a, a.getString(R.string.field_name)));
        final EditText name = Comp.field(a, p.name, a.getString(R.string.field_name),
                InputType.TYPE_CLASS_TEXT);
        content.addView(name);

        content.addView(Comp.label(a, a.getString(R.string.field_budget)));
        final EditText budget = Comp.amount(a, edit ? Money.plain(p.budget) : "");
        content.addView(budget);

        final EditText spent;
        if (edit) {
            spent = null;
        } else {
            content.addView(Comp.label(a, a.getString(R.string.pool_spent_input)));
            spent = Comp.amount(a, "");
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
        LinearLayout dots = Comp.row(a);
        final View[] dotViews = new View[Theme.POOL_COLORS_DARK.length];
        for (int i = 0; i < dotViews.length; i++) {
            final int index = i;
            final int value = Theme.poolColors(i);
            final View dot = new View(a);
            dotViews[i] = dot;
            dot.setBackground(dotShape(a, value, value == color[0]));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Theme.dp(a, 30), Theme.dp(a, 30));
            params.rightMargin = Theme.dp(a, 12);
            dot.setLayoutParams(params);
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    color[0] = value;
                    for (int k = 0; k < dotViews.length; k++) {
                        dotViews[k].setBackground(dotShape(a,
                                Theme.poolColors(k), k == index));
                    }
                }
            });
            dots.addView(dot);
        }
        content.addView(dots);

        final EditText goal;
        final TextView[] rollChips = new TextView[3];
        final int[] rollover = {p.rollover};
        if (edit) {
            content.addView(Comp.label(a, a.getString(R.string.pool_goal)));
            goal = Comp.amount(a, p.goal > 0 ? Money.plain(p.goal) : "");
            content.addView(goal);
            content.addView(Comp.label(a, a.getString(R.string.field_month_end)));
            LinearLayout roll = Comp.row(a);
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
                addChip(roll, rollChips[i]);
            }
            content.addView(roll);
        } else {
            goal = null;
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
                            balanceValue = budgetValue - Math.max(0, spentValue);
                        }
                        p.name = value;
                        if (edit) {
                            balanceValue = p.balance + (budgetValue - p.budget);
                        }
                        p.budget = budgetValue;
                        p.balance = balanceValue;
                        if (goal != null) {
                            Long goalValue = parse(goal);
                            if (goalValue == null) {
                                if (!goal.getText().toString().trim().isEmpty()) {
                                    a.toast(a.getString(R.string.err_amount_invalid));
                                    return false;
                                }
                                goalValue = 0L;
                            }
                            p.goal = goalValue;
                        }
                        p.color = color[0];
                        p.categoryId = categoryId[0];
                        p.rollover = rollover[0];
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
        TextView value = Comp.money(a, Money.format(pool.balance), 28,
                Theme.spentColor(pool.balance, pool.budget), true);
        content.addView(value);
        content.addView(Comp.muted(a, a.getString(R.string.pool_of_budget,
                Money.format(pool.budget)), 12));
        View bar = Comp.progress(a, pool.balance, pool.budget,
                pool.color == 0 ? Theme.accent : pool.color, 5);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 5));
        barParams.topMargin = Theme.dp(a, 12);
        content.addView(bar, barParams);
        detail(a, content, a.getString(R.string.pool_spent_label),
                Money.format(Theme.spent(pool.balance, pool.budget)));
        detail(a, content, a.getString(R.string.percent_spent_label),
                Theme.percent(pool.balance, pool.budget) + " %");
        if (pool.goal > 0) {
            detail(a, content, a.getString(R.string.pool_goal_label), Money.format(pool.goal));
        }
        if (pool.categoryId > 0) {
            detail(a, content, a.getString(R.string.field_category),
                    Text.categoryName(a, pool.categoryId));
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
        deleteRow.setPadding(0, Theme.dp(a, 14), 0, 0);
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
        final TextView none = Comp.chip(a, a.getString(R.string.field_none), poolId[0] == 0,
                null);
        addChip(poolChips, none);
        final TextView[] poolViews = new TextView[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            poolViews[i] = Comp.chip(a, pool.name, pool.id == poolId[0], null);
            addChip(poolChips, poolViews[i]);
        }
        content.addView(chipScroll(a, poolChips));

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
        content.addView(modeChips);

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
                                || f.poolId != poolId[0] || f.auto != mode[0]);
                        f.name = value;
                        f.amount = cents;
                        f.poolId = poolId[0];
                        f.auto = mode[0];
                        if (edit) {
                            a.db.updateFixed(f);
                            if (bookingChanged && f.paidEntryId > 0) {
                                // The old booking no longer matches: remove it and leave the
                                // item open instead of keeping two different truths.
                                a.db.deleteEntry(f.paidEntryId);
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
        content.addView(Comp.label(a, a.getString(R.string.field_german_name)));
        final EditText de = Comp.field(a, cat.nameDe, "", InputType.TYPE_CLASS_TEXT);
        content.addView(de);
        content.addView(Comp.label(a, a.getString(R.string.field_english_name)));
        final EditText en = Comp.field(a, cat.nameEn, "", InputType.TYPE_CLASS_TEXT);
        content.addView(en);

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

        content.addView(Comp.label(a, a.getString(R.string.field_automatic)));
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

    public static void language(final MainActivity a) {
        final String[] codes = {"de", "en", "pl"};
        String[] items = {"Deutsch", "English", "Polski"};
        int selected = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(Prefs.lang(a))) {
                selected = i;
            }
        }
        Dlg.choose(a, a.getString(R.string.settings_language), items, selected,
                new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        Prefs.setLang(a, codes[index]);
                        a.applyLanguage();
                    }
                });
    }

    public static void currency(final MainActivity a) {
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
                        a.applyLookAndFeel();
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
                        Prefs.setMonthStart(a, index + 1);
                        Prefs.setLastMonth(a, MonthEngine.currentKey(a));
                        a.render();
                    }
                });
    }

    public static void accent(final MainActivity a) {
        String[] items = {
                a.getString(R.string.settings_accent) + " 1",
                a.getString(R.string.settings_accent) + " 2",
                a.getString(R.string.settings_accent) + " 3",
                a.getString(R.string.settings_accent) + " 4"
        };
        Dlg.choose(a, a.getString(R.string.settings_accent), items, Prefs.accent(a),
                new Dlg.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        Prefs.setAccent(a, index);
                        a.applyLookAndFeel();
                    }
                });
    }
}
