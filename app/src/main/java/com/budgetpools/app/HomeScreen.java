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

/** Start screen: monthly envelope overview, pools, fixed costs, cash and recent entries. */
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
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 32));

        col.addView(Ui.heading(a, greeting(a), 24));
        String monthText = a.getString(R.string.financial_month, MonthEngine.label(a))
                + " · " + a.getString(R.string.days_left, MonthEngine.remainingDays(a));
        TextView monthLine = Ui.muted(a, monthText, 12);
        monthLine.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 16));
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
        long fixedIncome = "fixed".equals(Prefs.incomeMode(a)) ? Prefs.incomeAmount(a) : 0;
        long available = income > 0 ? income : fixedIncome;
        long free = available - totalBudget;
        boolean hasPlan = available > 0 || totalBudget > 0;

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
        boolean missingIncome = available <= 0;
        boolean missingFixed = fixed.isEmpty();
        boolean missingPools = pools.isEmpty();
        if (missingIncome || missingFixed || missingPools) {
            LinearLayout card = Ui.card(a);
            card.addView(Ui.sectionLabel(a, a.getString(R.string.setup_card_title)));
            TextView body = Ui.muted(a, a.getString(R.string.setup_card_body), 12);
            body.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
            card.addView(body);
            if (missingIncome) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_income), 1));
            }
            if (missingFixed) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_fixed), 2));
            }
            if (missingPools) {
                card.addView(setupLink(a, a.getString(R.string.setup_missing_pool), 3));
            }
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = Ui.dp(a, 14);
            col.addView(card, cardParams);
        }

        // 1. Month overview
        LinearLayout total = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_total_budget)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.text(a, a.getString(R.string.percent_spent,
                        hasPlan ? Ui.spentPercent(totalBalance, totalBudget) : "0%"), 12,
                hasPlan ? Ui.spentColor(totalBalance, totalBudget) : Ui.pal.muted, true));
        total.addView(head);

        TextView big = Ui.amount(a, Money.format(hasPlan ? available : 0), 30, Ui.pal.text, true);
        big.setPadding(0, Ui.dp(a, 8), 0, 0);
        total.addView(big);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 12);
        total.addView(Ui.progressSpent(a, totalBalance, totalBudget), barParams);

        LinearLayout figures = Ui.row(a);
        figures.setPadding(0, Ui.dp(a, 14), 0, 0);
        TextView freeValue = Ui.amount(a, available > 0 ? Money.format(free) : "-", 17,
                available <= 0 ? Ui.pal.muted : (free < 0 ? Ui.pal.danger : Ui.pal.text), true);
        LinearLayout freeBox = Ui.column(a);
        freeBox.addView(Ui.text(a, a.getString(R.string.home_free), 11, Ui.pal.muted, false));
        freeBox.addView(freeValue);
        figures.addView(freeBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView leftValue = Ui.amount(a, Money.format(totalBalance), 17,
                Ui.spentColor(totalBalance, totalBudget), true);
        LinearLayout leftBox = Ui.column(a);
        leftBox.addView(Ui.text(a, a.getString(R.string.home_remaining), 11, Ui.pal.muted, false));
        leftBox.addView(leftValue);
        figures.addView(leftBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        total.addView(figures);

        if (available <= 0) {
            TextView hint = Ui.muted(a, a.getString(R.string.home_no_income_hint), 11);
            hint.setPadding(0, Ui.dp(a, 8), 0, 0);
            total.addView(hint);
        } else if (free < 0) {
            TextView hint = Ui.muted(a, a.getString(R.string.home_overplanned), 11);
            hint.setPadding(0, Ui.dp(a, 8), 0, 0);
            total.addView(hint);
        }

        TextView addExpense = Ui.buttonPrimary(a, a.getString(R.string.action_add_expense),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "expense");
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Ui.dp(a, 16);
        total.addView(addExpense, addParams);
        col.addView(total);

        // 2. Pools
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

        // 3. Fixed costs, compact
        LinearLayout fixedCard = Ui.card(a);
        LinearLayout.LayoutParams fixedParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fixedParams.topMargin = Ui.dp(a, 22);
        LinearLayout fixedHead = Ui.row(a);
        fixedHead.addView(Ui.sectionLabel(a, a.getString(R.string.fixed_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fixedHead.addView(Ui.link(a, a.getString(R.string.home_manage), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_FIXED);
                    }
                }));
        fixedCard.addView(fixedHead);

        LinearLayout fixedFigures = Ui.row(a);
        fixedFigures.setPadding(0, Ui.dp(a, 8), 0, 0);
        fixedFigures.addView(Ui.amount(a, Money.format(fixedTotal), 18, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!open.isEmpty()) {
            fixedFigures.addView(Ui.pill(a, a.getString(R.string.fixed_open_short) + " "
                    + Money.format(openSum(open)), Ui.pal.warn));
        }
        fixedCard.addView(fixedFigures);

        if (open.isEmpty()) {
            TextView done = Ui.muted(a, a.getString(R.string.home_tasks_empty), 12);
            done.setPadding(0, Ui.dp(a, 8), 0, 0);
            fixedCard.addView(done);
        } else {
            for (final FixedCost f : open) {
                LinearLayout row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 4), 0, 0);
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
                fixedCard.addView(row);
            }
        }
        col.addView(fixedCard, fixedParams);

        // 4. Cash
        LinearLayout cash = Ui.card(a);
        LinearLayout.LayoutParams cashParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cashParams.topMargin = Ui.dp(a, 12);
        LinearLayout cashHead = Ui.row(a);
        cashHead.addView(Ui.sectionLabel(a, a.getString(R.string.cash_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cashHead.addView(Ui.amount(a, Money.format(a.db.cashBalance()), 18, Ui.pal.text, true));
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

        // 5. Recent entries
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

    private static long openSum(List<FixedCost> open) {
        long sum = 0;
        for (FixedCost f : open) {
            sum += f.amount;
        }
        return sum;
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
