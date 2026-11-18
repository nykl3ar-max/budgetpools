package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Start screen: month state, open tasks, budgets, cash and recent activity. */
public class HomeScreen {

    static String greeting(MainActivity a) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int res;
        if (hour < 12) {
            res = R.string.greet_morning;
        } else if (hour < 18) {
            res = R.string.greet_afternoon;
        } else {
            res = R.string.greet_evening;
        }
        String base = a.getString(res);
        String name = Prefs.name(a).trim();
        if (name.isEmpty()) {
            return base;
        }
        return a.getString(R.string.greeting_with_name, base, name);
    }

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 96));

        col.addView(Ui.heading(a, greeting(a), 24));
        String monthText = a.getString(R.string.financial_month, MonthEngine.label(a))
                + " · " + a.getString(R.string.days_left, MonthEngine.remainingDays(a));
        TextView monthLine = Ui.muted(a, monthText, 12);
        monthLine.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 18));
        col.addView(monthLine);

        final List<Pool> pools = a.db.pools();
        long totalBudget = 0;
        long totalBalance = 0;
        for (Pool p : pools) {
            totalBudget += p.budget;
            totalBalance += p.balance;
        }
        final String monthKey = MonthEngine.currentKey(a);
        long income = a.db.sumFor("income", monthKey);
        long expense = a.db.sumFor("expense", monthKey);
        long perDay = totalBalance > 0 ? totalBalance / MonthEngine.remainingDays(a) : 0;

        List<FixedCost> fixed = a.db.fixedCosts();
        boolean globalAuto = Prefs.autoFixed(a);
        long fixedTotal = 0;
        List<FixedCost> open = new ArrayList<FixedCost>();
        for (FixedCost f : fixed) {
            fixedTotal += f.amount;
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (!automatic && !monthKey.equals(f.paidMonth)) {
                open.add(f);
            }
        }

        // Remaining setup steps
        boolean missingIncome = Prefs.incomeAmount(a) <= 0 && income <= 0;
        boolean missingFixed = fixed.isEmpty();
        boolean missingPools = pools.isEmpty();
        if (missingIncome || missingFixed || missingPools) {
            final boolean incomeMissing = missingIncome;
            final boolean fixedMissing = missingFixed;
            final boolean poolsMissing = missingPools;
            LinearLayout card = Ui.card(a);
            card.addView(Ui.sectionLabel(a, a.getString(R.string.setup_card_title)));
            TextView body = Ui.muted(a, a.getString(R.string.setup_card_body), 12);
            body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
            card.addView(body);
            if (incomeMissing) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_income), 1));
            }
            if (fixedMissing) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_fixed), 2));
            }
            if (poolsMissing) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_pool), 3));
            }
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = Ui.dp(a, 14);
            col.addView(card, cardParams);
        }

        // 1. Total budget and daily budget
        LinearLayout total = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_total)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.dot(a, Prefs.totalColor(a), 12));
        total.addView(head);

        LinearLayout amountRow = Ui.row(a);
        amountRow.setPadding(0, Ui.dp(a, 10), 0, 0);
        amountRow.addView(Ui.amount(a, Money.format(totalBalance), 32, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        amountRow.addView(Ui.text(a, a.getString(R.string.percent_spent,
                        Ui.spentPercent(totalBalance, totalBudget)), 13,
                Ui.spentColor(totalBalance, totalBudget), true));
        total.addView(amountRow);

        long totalSpent = Math.max(0, totalBudget - totalBalance);
        TextView spentLine = Ui.muted(a, a.getString(R.string.pool_spent_line,
                Money.format(totalSpent), Money.format(totalBudget)), 12);
        spentLine.setPadding(0, Ui.dp(a, 5), 0, 0);
        total.addView(spentLine);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 12);
        total.addView(Ui.progressSpent(a, totalBalance, totalBudget), barParams);

        LinearLayout stats = Ui.row(a);
        stats.setPadding(0, Ui.dp(a, 14), 0, 0);
        stats.addView(Ui.stat(a, a.getString(R.string.home_daily_budget),
                        Money.format(perDay), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(income), Ui.pal.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_expenses),
                        Money.format(expense), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        total.addView(stats);
        col.addView(total);

        // 2. Open tasks of this month
        LinearLayout tasks = Ui.card(a);
        LinearLayout.LayoutParams tasksParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tasksParams.topMargin = Ui.dp(a, 12);
        LinearLayout taskHead = Ui.row(a);
        taskHead.addView(Ui.sectionLabel(a, a.getString(R.string.home_tasks)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (open.size() > 1) {
            taskHead.addView(Ui.link(a, a.getString(R.string.action_pay_all), Ui.pal.text,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            FixedScreen.payAllOpen(a);
                        }
                    }));
        }
        tasks.addView(taskHead);

        if (open.isEmpty()) {
            TextView done = Ui.muted(a, a.getString(R.string.home_tasks_empty), 12);
            done.setPadding(0, Ui.dp(a, 8), 0, 0);
            tasks.addView(done);
        } else {
            for (final FixedCost f : open) {
                LinearLayout row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 6), 0, 0);
                CheckBox check = new CheckBox(a);
                check.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        if (isChecked) {
                            FixedScreen.markPaid(a, f);
                        }
                    }
                });
                row.addView(check);
                row.addView(Ui.text(a, f.name, 14, Ui.pal.text, false),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(Ui.amount(a, Money.format(f.amount), 14, Ui.pal.text, true));
                tasks.addView(row);
            }
        }
        TextView tasksFoot = Ui.muted(a, a.getString(R.string.home_tasks_hint, Money.format(fixedTotal)), 11);
        tasksFoot.setPadding(0, Ui.dp(a, 8), 0, 0);
        tasks.addView(tasksFoot);
        col.addView(tasks, tasksParams);

        // 3. Budgets / categories
        LinearLayout poolHead = Ui.row(a);
        poolHead.setPadding(0, Ui.dp(a, 24), 0, Ui.dp(a, 2));
        poolHead.addView(Ui.sectionLabel(a, a.getString(R.string.home_categories)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        poolHead.addView(Ui.link(a, a.getString(R.string.home_new_pool), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.pool(a, null);
                    }
                }));
        col.addView(poolHead);

        if (pools.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_pools), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(empty);
        } else {
            for (Pool p : pools) {
                LinearLayout.LayoutParams poolParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                poolParams.topMargin = Ui.dp(a, 8);
                col.addView(PoolCard.build(a, p), poolParams);
            }
        }

        // 4. Cash
        LinearLayout cash = Ui.card(a);
        LinearLayout.LayoutParams cashParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cashParams.topMargin = Ui.dp(a, 18);
        LinearLayout cashHead = Ui.row(a);
        cashHead.addView(Ui.sectionLabel(a, a.getString(R.string.cash_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cashHead.addView(Ui.amount(a, Money.format(a.db.cashBalance()), 20, Ui.pal.text, true));
        cash.addView(cashHead);

        LinearLayout cashActions = Ui.row(a);
        cashActions.setPadding(0, Ui.dp(a, 12), 0, 0);
        LinearLayout.LayoutParams inParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inParams.rightMargin = Ui.dp(a, 8);
        cashActions.addView(Ui.buttonSecondary(a, a.getString(R.string.home_cash_in),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_in");
                    }
                }), inParams);
        cashActions.addView(Ui.buttonSecondary(a, a.getString(R.string.home_cash_out),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_out");
                    }
                }), new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cash.addView(cashActions);
        col.addView(cash, cashParams);

        // 5. Recent activity
        LinearLayout recentHead = Ui.row(a);
        recentHead.setPadding(0, Ui.dp(a, 24), 0, Ui.dp(a, 2));
        recentHead.addView(Ui.sectionLabel(a, a.getString(R.string.home_recent)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        recentHead.addView(Ui.link(a, a.getString(R.string.home_all), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsFilter = 0;
                        a.recordsAllTime = false;
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));
        col.addView(recentHead);

        List<Tx> recent = a.db.entries("all", 0, null, 5);
        if (recent.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_activity), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 2));
            for (int i = 0; i < recent.size(); i++) {
                if (i > 0) {
                    list.addView(Ui.hline(a));
                }
                list.addView(RecordsScreen.txRow(a, recent.get(i)));
            }
            LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            listParams.topMargin = Ui.dp(a, 8);
            col.addView(list, listParams);
        }

        scroll.addView(col);
        return scroll;
    }

    private static View setupLink(final MainActivity a, String label, final int step) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 8), 0, 0);
        row.addView(Ui.text(a, label, 14, Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.link(a, a.getString(R.string.setup_start_step), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startSetup(step);
                    }
                }));
        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.startSetup(step);
            }
        });
        return row;
    }
}
