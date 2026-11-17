package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** Fixed costs and the monthly income rule. */
public class FixedScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 28));

        col.addView(Ui.heading(a, a.getString(R.string.fixed_title), 24));
        TextView subtitle = Ui.muted(a, a.getString(R.string.fixed_subtitle), 13);
        subtitle.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 14));
        col.addView(subtitle);

        List<FixedCost> fixed = a.db.fixedCosts();
        long total = 0;
        int automaticCount = 0;
        boolean globalAuto = Prefs.autoFixed(a);
        for (FixedCost f : fixed) {
            total += f.amount;
            if (f.auto == 1 || (f.auto == -1 && globalAuto)) {
                automaticCount++;
            }
        }

        // Key figures
        LinearLayout summary = Ui.card(a);
        LinearLayout stats = Ui.row(a);
        stats.addView(Ui.stat(a, a.getString(R.string.fixed_title), Money.format(total),
                        Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.stat_auto),
                        Integer.toString(automaticCount), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.stat_manual),
                        Integer.toString(fixed.size() - automaticCount), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        col.addView(summary);

        TextView newFixed = Ui.buttonPrimary(a, a.getString(R.string.fixed_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.fixed(a, null);
                    }
                });
        LinearLayout.LayoutParams newFixedParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        newFixedParams.topMargin = Ui.dp(a, 12);
        col.addView(newFixed, newFixedParams);

        // Global automatic deduction
        LinearLayout globalCard = Ui.card(a);
        LinearLayout.LayoutParams globalParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        globalParams.topMargin = Ui.dp(a, 18);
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

        // Income
        LinearLayout incomeCard = Ui.card(a);
        LinearLayout.LayoutParams incomeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        incomeParams.topMargin = Ui.dp(a, 12);
        LinearLayout incomeHead = Ui.row(a);
        incomeHead.addView(Ui.text(a, a.getString(R.string.settings_income), 13,
                        Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        incomeHead.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.income(a);
                    }
                }));
        incomeCard.addView(incomeHead);
        boolean fixedIncome = "fixed".equals(Prefs.incomeMode(a));
        String incomeText = fixedIncome
                ? a.getString(R.string.settings_income_fixed) + " - "
                + Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual);
        TextView incomeValue = Ui.text(a, incomeText, 15, Ui.pal.text, true);
        incomeValue.setPadding(0, Ui.dp(a, 6), 0, 0);
        incomeCard.addView(incomeValue);
        col.addView(incomeCard, incomeParams);

        // List
        LinearLayout listHead = Ui.row(a);
        listHead.setPadding(0, Ui.dp(a, 24), 0, Ui.dp(a, 2));
        listHead.addView(Ui.sectionLabel(a, a.getString(R.string.fixed_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(listHead);

        if (fixed.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.fixed_empty), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 8));
            final String monthKey = MonthEngine.currentKey(a);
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

    /** Books every open manual fixed cost of the current month at once. */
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
            a.db.addEntry("expense", f.amount, poolId, 0, 0,
                    a.getString(R.string.auto_fixed_note, f.name), now);
            a.db.markFixedPaid(f.id, monthKey);
            paid++;
        }
        if (paid == 0) {
            a.toast(a.getString(R.string.fixed_all_paid));
        }
        a.render();
    }

    private static View fixedRow(final MainActivity a, final FixedCost f, final String monthKey) {
        final boolean paid = monthKey.equals(f.paidMonth);
        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));

        LinearLayout row = Ui.column(a);
        row.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));

        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, f.name, 15, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.amount(a, Money.format(f.amount), 15, Ui.pal.text, true));
        row.addView(head);

        LinearLayout tags = Ui.row(a);
        tags.setPadding(0, Ui.dp(a, 6), 0, 0);
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagParams.rightMargin = Ui.dp(a, 6);
        tags.addView(Ui.pill(a, a.getString(automatic
                ? R.string.stat_auto : R.string.stat_manual), Ui.pal.muted), tagParams);
        if (paid) {
            LinearLayout.LayoutParams paidParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            paidParams.rightMargin = Ui.dp(a, 6);
            tags.addView(Ui.pill(a, a.getString(R.string.paid_short), Ui.pal.good), paidParams);
        }
        if (f.poolId > 0) {
            tags.addView(Ui.text(a, Text.poolName(a, f.poolId), 12, Ui.pal.muted, false));
        }
        row.addView(tags);

        LinearLayout actions = Ui.row(a);
        actions.setPadding(0, Ui.dp(a, 2), 0, 0);
        if (!automatic && !paid) {
            actions.addView(Ui.link(a, a.getString(R.string.fixed_mark_paid), Ui.pal.text,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            long poolId = f.poolId;
                            if (poolId <= 0) {
                                List<Pool> pools = a.db.pools();
                                poolId = pools.isEmpty() ? 0 : pools.get(0).id;
                            }
                            if (poolId <= 0) {
                                a.toast(a.getString(R.string.err_pool_required));
                                return;
                            }
                            a.db.addEntry("expense", f.amount, poolId, 0, 0,
                                    a.getString(R.string.auto_fixed_note, f.name),
                                    System.currentTimeMillis());
                            a.db.markFixedPaid(f.id, monthKey);
                            a.render();
                        }
                    }));
        }
        actions.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.fixed(a, f);
                    }
                }));
        row.addView(actions);

        return row;
    }
}
