package com.budgetpools.app;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** New/edit booking and the compact cash deposit/withdrawal sheet. */
public class EntrySheet {

    static void show(final MainActivity a, long presetPoolId, String presetType,
                     final Tx editTx) {
        final boolean edit = editTx != null;
        if (edit) {
            FixedCost generated = a.db.fixedForEntry(editTx.id);
            if (generated != null) {
                a.toast(a.getString(R.string.fixed_generated_readonly));
                return;
            }
        }
        final List<Pool> pools = a.db.pools();
        final boolean cashOn = Prefs.cashEnabled(a);

        final String[] types;
        if (edit) {
            types = new String[]{editTx.type};
        } else if (pools.isEmpty()) {
            types = new String[]{"expense", "income"};
        } else if (pools.size() >= 2) {
            types = new String[]{"expense", "income", "saving", "transfer"};
        } else {
            types = new String[]{"expense", "income", "saving"};
        }
        final String[] current = {edit ? editTx.type
                : (presetType == null ? "expense" : presetType)};
        boolean known = false;
        for (String type : types) {
            if (type.equals(current[0])) {
                known = true;
            }
        }
        if (!known) {
            current[0] = types[0];
        }

        // UNSET is the normal new-entry state. A pool detail or an existing entry
        // starts with a concrete pool; an edited direct expense starts with NONE.
        final boolean[] poolChosen = {edit || presetPoolId > 0};
        long startPool = edit ? editTx.poolId : presetPoolId;
        final long[] poolId = {0};
        if (startPool > 0) {
            int startIndex = Sheets.indexOfPool(pools, startPool);
            if (startIndex >= 0 && startIndex < pools.size()) {
                poolId[0] = pools.get(startIndex).id;
            }
        }
        long initialDst = 0;
        if (edit) {
            for (Pool p : pools) {
                if (p.id == editTx.dstPoolId) {
                    initialDst = editTx.dstPoolId;
                }
            }
        }
        final long[] dstId = {initialDst};
        final long[] categoryId = {edit ? editTx.categoryId : 0};
        // A guessed category may fill an empty field; a tap on a chip wins.
        final boolean[] categoryTouched = {edit};
        final Runnable[] defaultCategory = new Runnable[1];
        final EditText[] noteField = new EditText[1];
        final boolean[] useCash = {edit && a.db.cashChildId(editTx.id) > 0};
        final long[] ts = {edit ? editTx.ts : System.currentTimeMillis()};

        final LinearLayout content = Sheets.body(a);
        final Runnable[] fillCats = new Runnable[1];
        final Runnable[] preview = new Runnable[1];
        final Runnable[] resetPoolUi = new Runnable[1];

        // ------------------------------------------------------------- type
        if (edit) {
            LinearLayout badgeRow = Comp.row(a);
            badgeRow.addView(Comp.badge(a, Text.typeLabel(a, current[0]),
                    Marks.typeColor(current[0])));
            content.addView(badgeRow);
        } else {
            String[] labels = new String[types.length];
            int selected = 0;
            for (int i = 0; i < types.length; i++) {
                labels[i] = Text.typeLabel(a, types[i]);
                if (types[i].equals(current[0])) {
                    selected = i;
                }
            }
            LinearLayout.LayoutParams segmentParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            segmentParams.topMargin = Theme.dp(a, 8);
            final Comp.Segment segment = new Comp.Segment(a, labels, selected,
                    new Comp.Segment.OnSelect() {
                        @Override
                        public void onSelect(int index) {
                            current[0] = types[index];
                            // A type change starts the pool choice over. The only
                            // exception is the new type's implicit "no pool" for
                            // income/cash, which does not use the grid at all.
                            poolChosen[0] = false;
                            poolId[0] = 0;
                            dstId[0] = 0;
                            categoryTouched[0] = false;
                            categoryId[0] = 0;
                            if (resetPoolUi[0] != null) {
                                resetPoolUi[0].run();
                            }
                            fillCats[0].run();
                            preview[0].run();
                        }
                    });
            content.addView(segment, segmentParams);
        }

        // ----------------------------------------------------------- amount
        content.addView(Comp.requiredLabel(a, a.getString(R.string.field_amount)));
        final EditText amount = Comp.amountCenter(a,
                edit ? Money.plain(editTx.amount) : "");
        amount.setContentDescription(a.getString(R.string.field_amount));
        content.addView(amountBox(a, amount));

        // ------------------------------------------------------------ pools
        final LinearLayout poolChips = Comp.col(a);
        final TextView[] poolViews = new TextView[pools.size() + 1];
        poolViews[0] = Comp.chip(a, a.getString(R.string.no_pool),
                poolChosen[0] && poolId[0] == 0, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        poolChosen[0] = true;
                        poolId[0] = 0;
                        for (int k = 0; k < poolViews.length; k++) {
                            styleChoice(a, poolViews[k], k == 0);
                        }
                        if (defaultCategory[0] != null) {
                            defaultCategory[0].run();
                        }
                        preview[0].run();
                    }
                });
        addGridChip(poolChips, poolViews[0], 0);
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            final int viewIndex = i + 1;
            poolViews[viewIndex] = Comp.chip(a, pool.name, pool.id == poolId[0],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            poolChosen[0] = true;
                            poolId[0] = pool.id;
                            for (int k = 0; k < poolViews.length; k++) {
                                styleChoice(a, poolViews[k], k == viewIndex);
                            }
                            if (defaultCategory[0] != null) {
                                defaultCategory[0].run();
                            }
                            preview[0].run();
                        }
                    });
            addGridChip(poolChips, poolViews[viewIndex], viewIndex);
        }
        padGrid(poolChips);
        resetPoolUi[0] = new Runnable() {
            @Override
            public void run() {
                for (TextView view : poolViews) {
                    styleChoice(a, view, false);
                }
                poolViews[0].setVisibility("expense".equals(current[0])
                        ? View.VISIBLE : View.GONE);
            }
        };
        poolViews[0].setVisibility("expense".equals(current[0])
                ? View.VISIBLE : View.GONE);
        final LinearLayout poolBlock = requiredLabelled(a, a.getString(R.string.field_pool),
                poolChips);
        content.addView(poolBlock);
        final TextView poolHint = Comp.muted(a, "", 12);
        poolHint.setPadding(0, Theme.dp(a, 6), 0, 0);
        content.addView(poolHint);

        final LinearLayout toChips = Comp.col(a);
        final TextView[] toViews = new TextView[pools.size()];
        for (int i = 0; i < pools.size(); i++) {
            final Pool pool = pools.get(i);
            toViews[i] = Comp.chip(a, pool.name, pool.id == dstId[0],
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dstId[0] = pool.id;
                            for (int k = 0; k < pools.size(); k++) {
                                styleChoice(a, toViews[k], pools.get(k).id == dstId[0]);
                            }
                        }
                    });
            addGridChip(toChips, toViews[i], i);
        }
        padGrid(toChips);
        final LinearLayout toBlock = requiredLabelled(a, a.getString(R.string.field_to_pool),
                toChips);
        content.addView(toBlock);

        // -------------------------------------------------------- categories
        final LinearLayout catChips = Comp.col(a);
        final String[] lastKind = {"init"};
        final Runnable[] paintCats = new Runnable[1];
        fillCats[0] = new Runnable() {
            @Override
            public void run() {
                String kind = "income".equals(current[0]) ? "income" : "expense";
                if (kind.equals(lastKind[0]) && catChips.getChildCount() > 0) {
                    return;
                }
                if (!"init".equals(lastKind[0]) && !kind.equals(lastKind[0])) {
                    categoryId[0] = 0;
                }
                lastKind[0] = kind;
                catChips.removeAllViews();
                final List<Category> list = new ArrayList<Category>(a.db.categories(kind, false));
                if (categoryId[0] > 0) {
                    Category linked = a.db.category(categoryId[0]);
                    if (linked != null) {
                        boolean present = false;
                        for (Category category : list) {
                            if (category.id == linked.id) {
                                present = true;
                                break;
                            }
                        }
                        if (!present
                                && ("income".equals(linked.kind) ? "income" : "expense").equals(kind)) {
                            list.add(linked);
                        }
                    }
                }
                final TextView[] views = new TextView[list.size() + 1];
                final int[] cell = {0};
                views[0] = Comp.chip(a, a.getString(R.string.field_none), categoryId[0] == 0,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                categoryTouched[0] = true;
                                categoryId[0] = 0;
                                for (int k = 0; k < views.length; k++) {
                                    styleChoice(a, views[k], k == 0);
                                }
                            }
                        });
                addGridChip(catChips, views[0], cell[0]++);
                for (int i = 0; i < list.size(); i++) {
                    final Category cat = list.get(i);
                    final int index = i + 1;
                    String label = cat.displayName(a);
                    views[index] = Comp.chip(a, label, categoryId[0] == cat.id,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    categoryTouched[0] = true;
                                    categoryId[0] = cat.id;
                                    for (int k = 0; k < views.length; k++) {
                                        styleChoice(a, views[k], k == index);
                                    }
                                    // A category describes the purchase; it must never silently
                                    // choose the budget pool. Rent and leisure can share a
                                    // category history, but they are separate money decisions.
                                    preview[0].run();
                                }
                            });
                    addGridChip(catChips, views[index], cell[0]++);
                }
                paintCats[0] = new Runnable() {
                    @Override
                    public void run() {
                        styleChoice(a, views[0], categoryId[0] == 0);
                        for (int i = 0; i < list.size(); i++) {
                            styleChoice(a, views[i + 1],
                                    categoryId[0] == list.get(i).id);
                        }
                    }
                };
                if (cell[0] % 2 == 1) {
                    // Keep the last category at half width instead of letting it
                    // stretch across the whole grid.
                    LinearLayout lastRow = (LinearLayout) catChips.getChildAt(
                            catChips.getChildCount() - 1);
                    View filler = new View(a);
                    filler.setVisibility(View.INVISIBLE);
                    LinearLayout.LayoutParams fillerParams = new LinearLayout.LayoutParams(
                            0, Theme.dp(a, 44), 1f);
                    fillerParams.leftMargin = Theme.dp(a, 4);
                    lastRow.addView(filler, fillerParams);
                }
            }
        };
        final LinearLayout catBlock = labelled(a, a.getString(R.string.field_category),
                catChips);
        content.addView(catBlock);

        // ----------------------------------------------------------- payment
        final Comp.Segment paySegment = cashOn
                ? new Comp.Segment(a,
                        new String[]{a.getString(R.string.payment_account),
                                a.getString(R.string.payment_cash)},
                        useCash[0] ? 1 : 0, new Comp.Segment.OnSelect() {
                            @Override
                            public void onSelect(int index) {
                                useCash[0] = index == 1;
                            }
                        })
                : null;
        final LinearLayout paymentBlock = paySegment == null ? null
                : labelled(a, a.getString(R.string.field_payment), paySegment);
        if (paymentBlock != null) {
            content.addView(paymentBlock);
        }

        // ------------------------------------------------------ date and note
        content.addView(Comp.sectionHeader(a, a.getString(R.string.entry_details),
                null, null));
        final LinearLayout[] dateRow = new LinearLayout[1];
        dateRow[0] = Comp.settingFlat(a, a.getString(R.string.field_date),
                Text.date(a, ts[0]), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(ts[0]);
                        DatePickerDialog picker = new DatePickerDialog(a, new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int day) {
                                Calendar chosen = Calendar.getInstance();
                                chosen.setTimeInMillis(ts[0]);
                                chosen.set(year, month, day);
                                ts[0] = chosen.getTimeInMillis();
                                ((TextView) dateRow[0].getChildAt(1))
                                        .setText(Text.date(a, ts[0]));
                            }
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH));
                        Sheet.secureWindow(picker, a);
                        picker.show();
                    }
                });
        content.addView(dateRow[0]);

        content.addView(Comp.label(a, a.getString(R.string.field_note)));
        noteField[0] = Comp.field(a, edit ? editTx.note : "", "",
                InputType.TYPE_CLASS_TEXT);
        final EditText note = noteField[0];
        content.addView(note);

        // Fill an empty category from the pool or from what was typed. This is
        // how "Miete" stops being filed under "Freizeit".
        defaultCategory[0] = new Runnable() {
            @Override
            public void run() {
                if (categoryTouched[0] || !"expense".equals(current[0])) {
                    return;
                }
                Pool chosen = null;
                for (Pool p : pools) {
                    if (p.id == poolId[0]) {
                        chosen = p;
                    }
                }
                // What was typed is the strongest signal, then the pool name,
                // then the pool's stored default.
                long guess = noteField[0] == null ? 0
                        : Categories.byKeyword(a.db, noteField[0].getText().toString());
                if (guess == 0) {
                    guess = Categories.forPool(a.db, chosen);
                }
                if (guess != categoryId[0]) {
                    categoryId[0] = guess;
                    if (paintCats[0] != null) {
                        paintCats[0].run();
                    }
                }
            }
        };
        note.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (defaultCategory[0] != null) {
                    defaultCategory[0].run();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // ----------------------------------------------------------- preview
        final TextView previewView = Comp.muted(a, "", 12);
        previewView.setPadding(0, Theme.dp(a, 10), 0, 0);
        content.addView(previewView);

        preview[0] = new Runnable() {
            @Override
            public void run() {
                poolHint.setVisibility("expense".equals(current[0]) && !pools.isEmpty()
                        ? View.VISIBLE : View.GONE);
                if (!"expense".equals(current[0]) || !poolChosen[0]) {
                    poolHint.setText("");
                }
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
                    poolHint.setText("");
                    previewView.setText("");
                    return;
                }
                poolHint.setText(a.getString(R.string.entry_pool_balance,
                        pool.name, Money.format(pool.balance)));
                Long value = Sheets.parse(amount);
                if (value == null || value <= 0) {
                    previewView.setText(a.getString(R.string.entry_preview_hint, pool.name,
                            Money.format(pool.balance)));
                    previewView.setTextColor(Theme.muted);
                } else {
                    long after = pool.balance - value;
                    previewView.setText(a.getString(R.string.entry_preview, pool.name,
                            Money.format(after)));
                    previewView.setTextColor(Theme.spentColor(after, pool.budget));
                }
            }
        };

        fillCats[0].run();
        syncBlocks(current[0], poolBlock, toBlock, catBlock, paymentBlock, previewView,
                cashOn, !pools.isEmpty());
        preview[0].run();
        defaultCategory[0].run();

        amount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                preview[0].run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        Sheet.show(a, a.getString(edit ? R.string.entry_edit_title : R.string.action_add_entry),
                content, a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long value = Sheets.parse(amount);
                        if (value == null || value <= 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        boolean cash = "cash_in".equals(current[0])
                                || "cash_out".equals(current[0]);
                        boolean income = "income".equals(current[0]);
                        boolean transfer = "transfer".equals(current[0]);
                        boolean withCategory = "expense".equals(current[0]) || income;
                        if ("expense".equals(current[0]) && !pools.isEmpty() && !poolChosen[0]) {
                            a.toast(a.getString(R.string.err_pool_choice));
                            return false;
                        }
                        if ("saving".equals(current[0])
                                && (pools.isEmpty() || !poolChosen[0] || poolId[0] <= 0)) {
                            a.toast(a.getString(R.string.err_pool_required));
                            return false;
                        }
                        long sourceId = (cash || income) ? 0 : poolId[0];
                        long destId = transfer ? dstId[0] : 0;
                        if (transfer && (sourceId <= 0 || destId <= 0
                                || sourceId == destId)) {
                            a.toast(a.getString(sourceId == destId && sourceId > 0
                                    ? R.string.err_same_pool : R.string.err_pool_required));
                            return false;
                        }
                        if (!cash && !income && pools.isEmpty()) {
                            sourceId = 0;
                        }
                        long catId = withCategory ? categoryId[0] : 0;
                        String noteText = note.getText().toString().trim();
                        Comp.haptic(amount);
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

    // --------------------------------------------------------------- cash

    static void cash(final MainActivity a, String type) {
        final boolean incoming = "cash_in".equals(type);
        final long[] ts = {System.currentTimeMillis()};
        final LinearLayout content = Sheets.body(a);

        LinearLayout balance = Comp.row(a);
        balance.addView(Comp.muted(a, a.getString(R.string.cash_balance), 12),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        balance.addView(Comp.money(a, Money.format(a.db.cashBalance()), Theme.T_BODY, Theme.text, true));
        content.addView(balance);

        TextView requiredHint = Comp.muted(a, a.getString(R.string.entry_required_hint), 11);
        requiredHint.setPadding(0, Theme.dp(a, 10), 0, 0);
        content.addView(requiredHint);
        content.addView(Comp.requiredLabel(a, a.getString(R.string.field_amount)));
        final EditText amount = Comp.amountCenter(a, "");
        content.addView(amountBox(a, amount));

        final LinearLayout[] dateRow = new LinearLayout[1];
        dateRow[0] = Comp.settingFlat(a, a.getString(R.string.field_date),
                Text.date(a, ts[0]), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(ts[0]);
                        DatePickerDialog picker = new DatePickerDialog(a, new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int day) {
                                Calendar chosen = Calendar.getInstance();
                                chosen.setTimeInMillis(ts[0]);
                                chosen.set(year, month, day);
                                ts[0] = chosen.getTimeInMillis();
                                ((TextView) dateRow[0].getChildAt(1))
                                        .setText(Text.date(a, ts[0]));
                            }
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH));
                        Sheet.secureWindow(picker, a);
                        picker.show();
                    }
                });
        content.addView(Comp.sectionHeader(a, a.getString(R.string.entry_details),
                null, null));
        content.addView(dateRow[0]);

        content.addView(Comp.label(a, a.getString(R.string.field_note)));
        final EditText note = Comp.field(a, "", "", InputType.TYPE_CLASS_TEXT);
        content.addView(note);

        Sheet.show(a, a.getString(incoming
                        ? R.string.cash_in_title : R.string.cash_out_title),
                content, a.getString(R.string.action_save), new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Long value = Sheets.parse(amount);
                        if (value == null || value <= 0) {
                            a.toast(a.getString(R.string.err_amount_invalid));
                            return false;
                        }
                        Comp.haptic(amount);
                        a.db.addEntry(incoming ? "cash_in" : "cash_out", value, 0, 0, 0,
                                note.getText().toString().trim(), ts[0]);
                        a.render();
                        return true;
                    }
                });
    }

    // ------------------------------------------------------------- helpers

    private static LinearLayout amountBox(Context c, final EditText amount) {
        LinearLayout box = Comp.col(c);
        box.setBackground(Comp.shape(c, Theme.raised, Theme.RADIUS_CONTROL, Theme.line));
        box.setPadding(Theme.dp(c, 18), Theme.dp(c, 14), Theme.dp(c, 18), Theme.dp(c, 14));
        box.setClickable(true);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                amount.requestFocus();
            }
        });

        LinearLayout row = Comp.row(c);
        row.setGravity(Gravity.CENTER);
        row.addView(amount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView symbol = Comp.text(c, Money.symbol(Money.code()), Theme.T_HEADING, Theme.muted, true);
        symbol.setPadding(Theme.dp(c, 10), 0, 0, 0);
        row.addView(symbol);
        box.addView(row);
        return box;
    }

    private static LinearLayout labelled(Context c, String label, View child) {
        LinearLayout block = Comp.col(c);
        block.addView(Comp.label(c, label));
        block.addView(child);
        return block;
    }

    private static LinearLayout requiredLabelled(Context c, String label, View child) {
        LinearLayout block = Comp.col(c);
        block.addView(Comp.requiredLabel(c, label));
        block.addView(child);
        return block;
    }

    private static void addGridChip(LinearLayout grid, TextView chip, int index) {
        Context c = grid.getContext();
        LinearLayout row;
        if (index % 2 == 0) {
            row = Comp.row(c);
            if (index > 0) {
                row.setPadding(0, Theme.dp(c, 8), 0, 0);
            }
            grid.addView(row);
        } else {
            row = (LinearLayout) grid.getChildAt(grid.getChildCount() - 1);
        }
        chip.setSingleLine(true);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setGravity(Gravity.CENTER);
        chip.setMinHeight(Theme.dp(c, 48));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.leftMargin = index % 2 == 0 ? 0 : Theme.dp(c, 4);
        params.rightMargin = index % 2 == 0 ? Theme.dp(c, 4) : 0;
        row.addView(chip, params);
    }

    /** An odd last chip keeps half width instead of stretching across the row. */
    private static void padGrid(LinearLayout grid) {
        if (grid.getChildCount() == 0) {
            return;
        }
        LinearLayout last = (LinearLayout) grid.getChildAt(grid.getChildCount() - 1);
        if (last.getChildCount() % 2 == 1) {
            View spacer = new View(grid.getContext());
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            p.leftMargin = Theme.dp(grid.getContext(), 4);
            last.addView(spacer, p);
        }
    }

    private static void styleChoice(Context c, TextView chip, boolean active) {
        chip.setSelected(active);
        chip.setTextColor(active ? Theme.onAccent : Theme.text);
        chip.setTypeface(active
                ? android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL)
                : android.graphics.Typeface.create("sans-serif",
                        android.graphics.Typeface.NORMAL));
        chip.setBackground(Comp.shape(c, active ? Theme.accent : Theme.raised,
                Theme.RADIUS_CHIP, active ? null : Theme.line));
    }

    private static void syncBlocks(String type, View pool, View to, View cat, View payment,
                                   View preview, boolean cashOn, boolean hasPools) {
        boolean cash = "cash_in".equals(type) || "cash_out".equals(type);
        boolean income = "income".equals(type);
        boolean transfer = "transfer".equals(type);
        boolean withCategory = "expense".equals(type) || income;
        pool.setVisibility(!cash && !income && hasPools ? View.VISIBLE : View.GONE);
        to.setVisibility(transfer ? View.VISIBLE : View.GONE);
        cat.setVisibility(withCategory ? View.VISIBLE : View.GONE);
        if (payment != null) {
            payment.setVisibility("expense".equals(type) && cashOn
                    ? View.VISIBLE : View.GONE);
        }
        preview.setVisibility("expense".equals(type) && hasPools
                ? View.VISIBLE : View.GONE);
    }
}
