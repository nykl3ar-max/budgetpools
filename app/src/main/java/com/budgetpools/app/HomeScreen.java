package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** Start screen: state of the current month, income, pools, cash and activity. */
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

        // Total budget
        LinearLayout total = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_total)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final View dot = Ui.dot(a, Prefs.totalColor(a), 12);
        dot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Forms.totalColor(a);
            }
        });
        head.addView(dot);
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

        View divider = Ui.hline(a);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 1));
        dividerParams.topMargin = Ui.dp(a, 16);
        total.addView(divider, dividerParams);

        long income = a.db.sumFor("income", monthKey);
        long expense = a.db.sumFor("expense", monthKey);
        long perDay = totalBalance > 0 ? totalBalance / MonthEngine.remainingDays(a) : 0;
        LinearLayout stats = Ui.row(a);
        stats.setPadding(0, Ui.dp(a, 12), 0, 0);
        stats.addView(Ui.stat(a, a.getString(R.string.stat_per_day),
                Money.format(perDay), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_income),
                Money.format(income), Ui.pal.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_expenses),
                Money.format(expense), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        total.addView(stats);

        LinearLayout actions = Ui.row(a);
        LinearLayout.LayoutParams primaryParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f);
        primaryParams.topMargin = Ui.dp(a, 16);
        LinearLayout.LayoutParams secondaryParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        secondaryParams.topMargin = Ui.dp(a, 16);
        secondaryParams.leftMargin = Ui.dp(a, 8);
        actions.addView(Ui.buttonPrimary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, null);
                    }
                }), primaryParams);
        actions.addView(Ui.buttonSecondary(a, a.getString(R.string.action_move_short),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "transfer");
                    }
                }), secondaryParams);
        total.addView(actions);
        col.addView(total);

        // Income and fixed costs for this month
        List<FixedCost> fixed = a.db.fixedCosts();
        long fixedTotal = 0;
        int openCount = 0;
        long openSum = 0;
        boolean globalAuto = Prefs.autoFixed(a);
        for (FixedCost f : fixed) {
            fixedTotal += f.amount;
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (!automatic && !monthKey.equals(f.paidMonth)) {
                openCount++;
                openSum += f.amount;
            }
        }
        boolean fixedIncome = "fixed".equals(Prefs.incomeMode(a));

        LinearLayout monthCard = Ui.card(a);
        LinearLayout.LayoutParams monthParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        monthParams.topMargin = Ui.dp(a, 12);
        monthCard.addView(Ui.sectionLabel(a, a.getString(R.string.open_items)));

        LinearLayout incomeRow = Ui.row(a);
        incomeRow.setPadding(0, Ui.dp(a, 11), 0, 0);
        incomeRow.addView(Ui.text(a, a.getString(R.string.settings_income), 13,
                        Ui.pal.muted, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (fixedIncome) {
            incomeRow.addView(Ui.amount(a, Money.format(Prefs.incomeAmount(a)), 15,
                    Ui.pal.text, true));
            TextView automatic = Ui.muted(a, a.getString(R.string.income_auto), 11);
            automatic.setPadding(Ui.dp(a, 6), 0, Ui.dp(a, 8), 0);
            incomeRow.addView(automatic);
            incomeRow.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Forms.income(a);
                        }
                    }));
        } else {
            if (income > 0) {
                incomeRow.addView(Ui.amount(a, Money.format(income), 15, Ui.pal.text, true));
            } else {
                incomeRow.addView(Ui.muted(a, a.getString(R.string.income_missing), 12));
            }
            incomeRow.addView(Ui.link(a, a.getString(R.string.action_enter), Ui.pal.text,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Forms.entry(a, 0, "income");
                        }
                    }));
        }
        monthCard.addView(incomeRow);

        LinearLayout fixedRow = Ui.row(a);
        fixedRow.setPadding(0, Ui.dp(a, 11), 0, 0);
        fixedRow.addView(Ui.text(a, a.getString(R.string.fixed_title), 13,
                        Ui.pal.muted, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fixedRow.addView(Ui.amount(a, Money.format(fixedTotal), 15, Ui.pal.text, true));
        fixedRow.addView(Ui.link(a, a.getString(R.string.home_manage), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_FIXED);
                    }
                }));
        monthCard.addView(fixedRow);

        LinearLayout openRow = Ui.row(a);
        openRow.setPadding(0, Ui.dp(a, 9), 0, 0);
        if (openCount > 0) {
            openRow.addView(Ui.muted(a, a.getString(R.string.fixed_open_line, openCount,
                    Money.format(openSum)), 12),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            openRow.addView(Ui.link(a, a.getString(R.string.action_pay_all), Ui.pal.text,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            FixedScreen.payAllOpen(a);
                        }
                    }));
        } else {
            openRow.addView(Ui.muted(a, a.getString(R.string.fixed_all_paid), 12));
        }
        monthCard.addView(openRow);
        col.addView(monthCard, monthParams);

        // Pools
        LinearLayout poolHead = Ui.row(a);
        poolHead.setPadding(0, Ui.dp(a, 26), 0, Ui.dp(a, 2));
        poolHead.addView(Ui.sectionLabel(a, a.getString(R.string.pools_count, pools.size())),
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

        // Cash
        LinearLayout cash = Ui.card(a);
        cash.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 8));
        LinearLayout.LayoutParams cashParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cashParams.topMargin = Ui.dp(a, 20);
        LinearLayout cashHead = Ui.row(a);
        cashHead.addView(Ui.text(a, a.getString(R.string.cash_title), 13, Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cashHead.addView(Ui.amount(a, Money.format(a.db.cashBalance()), 18, Ui.pal.text, true));
        cashHead.setClickable(true);
        cashHead.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.recordsFilter = 4;
                a.recordsAllTime = true;
                a.setTab(MainActivity.TAB_RECORDS);
            }
        });
        cash.addView(cashHead);

        LinearLayout cashActions = Ui.row(a);
        cashActions.addView(Ui.link(a, a.getString(R.string.home_cash_in), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_in");
                    }
                }));
        cashActions.addView(Ui.link(a, a.getString(R.string.home_cash_out), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_out");
                    }
                }));
        cash.addView(cashActions);
        col.addView(cash, cashParams);

        // Recent activity
        LinearLayout recentHead = Ui.row(a);
        recentHead.setPadding(0, Ui.dp(a, 26), 0, Ui.dp(a, 2));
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
}
