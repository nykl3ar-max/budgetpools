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

/** Start screen: month overview, open tasks, pools, cash and recent entries. */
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
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 24), Ui.dp(a, 20), Ui.dp(a, 32));

        col.addView(Ui.heading(a, greeting(a), 25));
        String monthText = a.getString(R.string.financial_month, MonthEngine.label(a))
                + " · " + a.getString(R.string.days_left, MonthEngine.remainingDays(a));
        TextView monthLine = Ui.muted(a, monthText, 12);
        monthLine.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 18));
        col.addView(monthLine);

        if (!Prefs.hintHome(a)) {
            LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            helpParams.bottomMargin = Ui.dp(a, 14);
            col.addView(helpCard(a), helpParams);
        }

        final List<Pool> pools = a.db.pools();
        long totalBudget = 0;
        long totalBalance = 0;
        for (Pool p : pools) {
            totalBudget += p.budget;
            totalBalance += p.balance;
        }
        final String monthKey = MonthEngine.currentKey(a);
        long bookedIncome = a.db.sumFor("income", monthKey);
        long plannedIncome = Prefs.incomeAmount(a);
        // Manual income is planned in the wizard and only booked when the month starts.
        long available = bookedIncome > 0 ? bookedIncome : plannedIncome;

        List<FixedCost> fixed = a.db.fixedCosts();
        boolean globalAuto = Prefs.autoFixed(a);
        long fixedTotal = 0;
        List<FixedCost> open = new ArrayList<FixedCost>();
        long reservedFixed = 0;
        for (FixedCost f : fixed) {
            fixedTotal += f.amount;
            // Only fixed costs without a pool come out of the free buffer; the
            // rest is already covered by that pool's budget.
            if (f.poolId <= 0) {
                reservedFixed += f.amount;
            }
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (!automatic && f.amount > 0 && !monthKey.equals(f.paidMonth)) {
                open.add(f);
            }
        }
        long free = available - reservedFixed - totalBudget;

        // Manual income is entered during the month, so the wizard card must not
        // keep claiming that it is missing.
        boolean missingIncome = available <= 0 && !"manual".equals(Prefs.incomeMode(a));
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

        // 1. Overview
        long totalAvailable = totalBalance + free;
        int days = Math.max(1, MonthEngine.remainingDays(a));
        long perDay = Math.max(0, totalAvailable) / days;

        LinearLayout total = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_total_available)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout perDayBox = Ui.column(a);
        perDayBox.setGravity(android.view.Gravity.END);
        perDayBox.addView(Ui.text(a, a.getString(R.string.home_per_day), 10, Ui.pal.muted, false));
        TextView perDayValue = Ui.amount(a, Money.format(perDay), 14, Ui.pal.text, true);
        perDayBox.addView(perDayValue);
        head.addView(perDayBox);
        total.addView(head);

        TextView big = Ui.amount(a, Money.format(totalAvailable), 30, Ui.pal.text, true);
        big.setPadding(0, Ui.dp(a, 8), 0, 0);
        total.addView(big);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 14);
        total.addView(Ui.progressSpent(a, totalBalance, totalBudget), barParams);

        LinearLayout figures = Ui.row(a);
        figures.setPadding(0, Ui.dp(a, 14), 0, 0);
        figures.addView(Ui.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(available), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        figures.addView(Ui.stat(a, a.getString(R.string.fixed_title),
                        Money.format(fixedTotal), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        figures.addView(Ui.stat(a, a.getString(R.string.home_free),
                        Money.format(free),
                        free < 0 ? Ui.pal.danger : Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        total.addView(figures);

        if (free < 0) {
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

        // 2. Open tasks only when something is left
        if (!open.isEmpty()) {
            LinearLayout tasks = Ui.card(a);
            LinearLayout.LayoutParams tasksParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tasksParams.topMargin = Ui.dp(a, 12);
            LinearLayout taskHead = Ui.row(a);
            taskHead.addView(Ui.sectionLabel(a, a.getString(R.string.open_items)),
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
                tasks.addView(row);
            }
            col.addView(tasks, tasksParams);
        }

        // 3. Pools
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

        Pool tightest = null;
        for (Pool p : pools) {
            if (p.budget <= 0) {
                continue;
            }
            if (tightest == null
                    || p.balance * 100.0d / p.budget < tightest.balance * 100.0d / tightest.budget) {
                tightest = p;
            }
        }
        if (tightest != null && tightest.balance > 0
                && tightest.balance * 100.0d / tightest.budget <= 30.0d) {
            TextView tip = Ui.text(a, a.getString(R.string.home_tip_low, tightest.name,
                    Money.format(tightest.balance)), 12, Ui.pal.warn, false);
            tip.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(tip);
        }

        if (pools.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_pools), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            col.addView(empty);
        } else {
            for (Pool p : pools) {
                LinearLayout.LayoutParams poolParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                poolParams.topMargin = Ui.dp(a, 10);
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

        // 5. Recent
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
            list.setBackground(Ui.shape(a, Ui.pal.surface, 16, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 16), Ui.dp(a, 2), Ui.dp(a, 16), Ui.dp(a, 2));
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

    /** Short explanation shown until the user dismisses it. */
    private static View helpCard(final MainActivity a) {
        LinearLayout card = Ui.card(a);
        card.addView(Ui.sectionLabel(a, a.getString(R.string.home_help_title)));
        String[] lines = {
                a.getString(R.string.home_help_1),
                a.getString(R.string.home_help_2),
                a.getString(R.string.home_help_3)
        };
        for (String line : lines) {
            TextView text = Ui.text(a, line, 13, Ui.pal.text, false);
            text.setPadding(0, Ui.dp(a, 7), 0, 0);
            card.addView(text);
        }
        TextView ok = Ui.link(a, a.getString(R.string.home_help_ok), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setHintHome(a, true);
                        a.render();
                    }
                });
        LinearLayout.LayoutParams okParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        okParams.topMargin = Ui.dp(a, 10);
        card.addView(ok, okParams);
        return card;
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
