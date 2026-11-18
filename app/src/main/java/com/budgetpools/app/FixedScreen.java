package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** Fixed costs with a checkbox per manual item and the global deduction rule. */
public class FixedScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 96));

        col.addView(Ui.heading(a, a.getString(R.string.fixed_title), 24));
        TextView subtitle = Ui.muted(a, a.getString(R.string.fixed_subtitle), 13);
        subtitle.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 14));
        col.addView(subtitle);

        List<FixedCost> fixed = a.db.fixedCosts();
        long total = 0;
        int automaticCount = 0;
        int openCount = 0;
        long openSum = 0;
        boolean globalAuto = Prefs.autoFixed(a);
        String monthKey = MonthEngine.currentKey(a);
        for (FixedCost f : fixed) {
            total += f.amount;
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (automatic) {
                automaticCount++;
            } else if (!monthKey.equals(f.paidMonth)) {
                openCount++;
                openSum += f.amount;
            }
        }

        LinearLayout summary = Ui.card(a);
        LinearLayout stats = Ui.row(a);
        stats.addView(Ui.stat(a, a.getString(R.string.fixed_title), Money.format(total),
                        Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.stat_auto),
                        Integer.toString(automaticCount), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.fixed_open_short),
                        Money.format(openSum), openCount > 0 ? Ui.pal.warn : Ui.pal.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        col.addView(summary);

        LinearLayout buttons = Ui.row(a);
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        newParams.topMargin = Ui.dp(a, 12);
        newParams.rightMargin = Ui.dp(a, 8);
        buttons.addView(Ui.buttonPrimary(a, a.getString(R.string.fixed_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.fixed(a, null);
                    }
                }), newParams);
        LinearLayout.LayoutParams allParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        allParams.topMargin = Ui.dp(a, 12);
        buttons.addView(Ui.buttonSecondary(a, a.getString(R.string.action_pay_all),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        payAllOpen(a);
                    }
                }), allParams);
        col.addView(buttons);

        // Global rule
        LinearLayout globalCard = Ui.card(a);
        LinearLayout.LayoutParams globalParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        globalParams.topMargin = Ui.dp(a, 16);
        LinearLayout globalHead = Ui.row(a);
        globalHead.addView(Ui.text(a, a.getString(R.string.fixed_global_auto), 15,
                        Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch globalSwitch = new Switch(a);
        globalSwitch.setChecked(globalAuto);
        globalSwitch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setAutoFixed(a, globalSwitch.isChecked());
                a.render();
            }
        });
        globalHead.addView(globalSwitch);
        globalCard.addView(globalHead);
        TextView globalDesc = Ui.muted(a, a.getString(R.string.fixed_global_auto_desc), 12);
        globalDesc.setPadding(0, Ui.dp(a, 8), 0, 0);
        globalCard.addView(globalDesc);
        col.addView(globalCard, globalParams);

        // Income lives in the settings now
        LinearLayout incomeCard = Ui.card(a);
        LinearLayout.LayoutParams incomeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        incomeParams.topMargin = Ui.dp(a, 12);
        LinearLayout incomeHead = Ui.row(a);
        incomeHead.addView(Ui.text(a, a.getString(R.string.settings_income), 13,
                        Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        incomeHead.addView(Ui.link(a, a.getString(R.string.fixed_income_link), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_SETTINGS);
                    }
                }));
        incomeCard.addView(incomeHead);
        String incomeText = "fixed".equals(Prefs.incomeMode(a))
                ? a.getString(R.string.settings_income_fixed) + " - "
                + Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual);
        TextView incomeValue = Ui.text(a, incomeText, 15, Ui.pal.text, true);
        incomeValue.setPadding(0, Ui.dp(a, 6), 0, 0);
        incomeCard.addView(incomeValue);
        col.addView(incomeCard, incomeParams);

        LinearLayout listHead = Ui.row(a);
        listHead.setPadding(0, Ui.dp(a, 24), 0, Ui.dp(a, 2));
        listHead.addView(Ui.sectionLabel(a, a.getString(R.string.fixed_list)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(listHead);

        if (fixed.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.fixed_empty), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 6));
            for (int i = 0; i < fixed.size(); i++) {
                if (i > 0) {
                    list.addView(Ui.hline(a));
                }
                list.addView(fixedRow(a, fixed.get(i), monthKey));
            }
            LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            listParams.topMargin = Ui.dp(a, 8);
            col.addView(list, listParams);
        }

        TextView hint = Ui.muted(a, a.getString(R.string.fixed_manual_hint), 12);
        hint.setPadding(0, Ui.dp(a, 14), 0, 0);
        col.addView(hint);

        scroll.addView(col);
        return scroll;
    }

    /** Books a manual fixed cost and remembers the created entry for undo. */
    static void markPaid(final MainActivity a, final FixedCost f) {
        if (f.amount <= 0) {
            a.toast(a.getString(R.string.err_amount_invalid));
            a.render();
            return;
        }
        long poolId = f.poolId;
        if (poolId <= 0) {
            List<Pool> pools = a.db.pools();
            if (pools.isEmpty()) {
                a.toast(a.getString(R.string.err_pool_required));
                a.render();
                return;
            }
            poolId = pools.get(0).id;
        }
        long entryId = a.db.addEntry("expense", f.amount, poolId, 0, 0,
                a.getString(R.string.auto_fixed_note, f.name), System.currentTimeMillis());
        a.db.markFixedPaid(f.id, MonthEngine.currentKey(a), entryId);
        a.render();
    }

    /** Removes the booking again and clears the tick. */
    static void unmarkPaid(final MainActivity a, final FixedCost f) {
        if (f.paidEntryId > 0) {
            a.db.deleteEntry(f.paidEntryId);
        }
        a.db.clearFixedPaid(f.id);
        a.render();
    }

    static void payAllOpen(final MainActivity a) {
        List<Pool> pools = a.db.pools();
        if (pools.isEmpty()) {
            a.toast(a.getString(R.string.err_pool_required));
            return;
        }
        String monthKey = MonthEngine.currentKey(a);
        boolean globalAuto = Prefs.autoFixed(a);
        long now = System.currentTimeMillis();
        int paid = 0;
        for (FixedCost f : a.db.fixedCosts()) {
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (automatic || monthKey.equals(f.paidMonth)) {
                continue;
            }
            long poolId = f.poolId > 0 ? f.poolId : pools.get(0).id;
            long entryId = a.db.addEntry("expense", f.amount, poolId, 0, 0,
                    a.getString(R.string.auto_fixed_note, f.name), now);
            a.db.markFixedPaid(f.id, monthKey, entryId);
            paid++;
        }
        if (paid == 0) {
            a.toast(a.getString(R.string.fixed_all_paid));
        }
        a.render();
    }

    private static View fixedRow(final MainActivity a, final FixedCost f, final String monthKey) {
        LinearLayout col = Ui.column(a);
        col.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));

        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));
        boolean paid = monthKey.equals(f.paidMonth) && !automatic;

        LinearLayout head = Ui.row(a);
        if (automatic) {
            head.addView(Ui.pill(a, a.getString(R.string.stat_auto), Ui.pal.muted),
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView gap = Ui.muted(a, "", 10);
            gap.setPadding(Ui.dp(a, 8), 0, 0, 0);
            head.addView(gap);
        } else {
            CheckBox check = new CheckBox(a);
            check.setChecked(paid);
            check.setPadding(0, 0, Ui.dp(a, 4), 0);
            check.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (isChecked && !monthKey.equals(f.paidMonth)) {
                        markPaid(a, f);
                    } else if (!isChecked && monthKey.equals(f.paidMonth)) {
                        unmarkPaid(a, f);
                    }
                }
            });
            head.addView(check);
        }
        TextView name = Ui.text(a, f.name, 15, Ui.pal.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.amount(a, Money.format(f.amount), 15,
                paid ? Ui.pal.muted : Ui.pal.text, true));
        col.addView(head);

        LinearLayout actions = Ui.row(a);
        actions.setPadding(Ui.dp(a, 4), Ui.dp(a, 4), 0, 0);
        if (paid) {
            actions.addView(Ui.link(a, a.getString(R.string.fixed_undo), Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            unmarkPaid(a, f);
                        }
                    }));
        }
        if (f.poolId > 0) {
            actions.addView(Ui.text(a, Text.poolName(a, f.poolId), 12, Ui.pal.muted, false));
        }
        actions.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.fixed(a, f);
                    }
                }));
        col.addView(actions);

        return col;
    }
}
