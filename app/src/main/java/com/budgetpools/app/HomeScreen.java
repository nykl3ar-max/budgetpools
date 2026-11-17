package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** Start screen. */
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
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 28));

        col.addView(Ui.heading(a, greeting(a), 26));
        TextView monthLine = Ui.muted(a, a.getString(R.string.financial_month,
                MonthEngine.label(a)), 12);
        monthLine.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 20));
        col.addView(monthLine);

        final List<Pool> pools = a.db.pools();
        long totalBudget = 0;
        long totalBalance = 0;
        for (Pool p : pools) {
            totalBudget += p.budget;
            totalBalance += p.balance;
        }

        // Total budget
        LinearLayout total = Ui.card(a);
        LinearLayout totalHead = Ui.row(a);
        totalHead.addView(Ui.text(a, a.getString(R.string.home_total), 13, Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final View totalDot = Ui.dot(a, Prefs.totalColor(a), 12);
        totalDot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Forms.totalColor(a);
            }
        });
        totalHead.addView(totalDot);
        total.addView(totalHead);

        LinearLayout amountRow = Ui.row(a);
        amountRow.setPadding(0, Ui.dp(a, 10), 0, 0);
        TextView totalAmount = Ui.text(a, Money.format(totalBalance), 30,
                Ui.statusColor(totalBalance, totalBudget, Ui.pal.text), true);
        amountRow.addView(totalAmount, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        amountRow.addView(Ui.text(a,
                a.getString(R.string.percent_remaining,
                        Ui.percent(totalBalance, totalBudget)),
                13, Ui.statusColor(totalBalance, totalBudget, Ui.pal.muted), true));
        total.addView(amountRow);

        TextView ofLine = Ui.muted(a, a.getString(R.string.home_of, Money.format(totalBudget)), 12);
        ofLine.setPadding(0, Ui.dp(a, 2), 0, 0);
        total.addView(ofLine);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 7));
        barParams.topMargin = Ui.dp(a, 14);
        total.addView(Ui.progress(a, totalBalance, totalBudget, Prefs.totalColor(a)), barParams);
        col.addView(total);

        // Primary actions
        LinearLayout actions = Ui.row(a);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        actionParams.topMargin = Ui.dp(a, 12);
        LinearLayout.LayoutParams secondParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        secondParams.topMargin = Ui.dp(a, 12);
        secondParams.leftMargin = Ui.dp(a, 8);
        actions.addView(Ui.buttonPrimary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entryTypeChooser(a, 0);
                    }
                }), actionParams);
        actions.addView(Ui.buttonSecondary(a, a.getString(R.string.action_move),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.move(a);
                    }
                }), secondParams);
        col.addView(actions);

        // Cash
        LinearLayout cash = Ui.card(a);
        LinearLayout.LayoutParams cashParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cashParams.topMargin = Ui.dp(a, 12);
        LinearLayout cashHead = Ui.row(a);
        cashHead.addView(Ui.text(a, a.getString(R.string.home_cash), 13, Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cashHead.addView(Ui.text(a, Money.format(a.db.cashBalance()), 18,
                Ui.pal.text, true));
        cash.addView(cashHead);

        LinearLayout cashActions = Ui.row(a);
        cashActions.setPadding(0, Ui.dp(a, 8), 0, 0);
        cashActions.addView(Ui.link(a, a.getString(R.string.home_cash_in), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, "cash_in", 0);
                    }
                }));
        cashActions.addView(Ui.link(a, a.getString(R.string.home_cash_out), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, "cash_out", 0);
                    }
                }));
        cashActions.addView(Ui.link(a, a.getString(R.string.home_cash_all), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsFilter = 4;
                        a.recordsAllTime = true;
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));
        cash.addView(cashActions);
        col.addView(cash, cashParams);

        // Pools
        LinearLayout poolHead = Ui.row(a);
        poolHead.setPadding(0, Ui.dp(a, 26), 0, Ui.dp(a, 4));
        poolHead.addView(Ui.sectionLabel(a, a.getString(R.string.home_pools)),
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
            empty.setPadding(0, Ui.dp(a, 10), 0, 0);
            col.addView(empty);
        } else {
            for (Pool p : pools) {
                LinearLayout.LayoutParams poolParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                poolParams.topMargin = Ui.dp(a, 10);
                col.addView(PoolCard.build(a, p, false), poolParams);
            }
        }

        // Fixed costs summary
        List<FixedCost> fixed = a.db.fixedCosts();
        long fixedTotal = 0;
        for (FixedCost f : fixed) {
            fixedTotal += f.amount;
        }
        LinearLayout fixedCard = Ui.card(a);
        LinearLayout.LayoutParams fixedParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fixedParams.topMargin = Ui.dp(a, 20);
        LinearLayout fixedHead = Ui.row(a);
        fixedHead.addView(Ui.text(a, a.getString(R.string.home_fixed), 13, Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fixedHead.addView(Ui.link(a, a.getString(R.string.home_manage), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_FIXED);
                    }
                }));
        fixedCard.addView(fixedHead);
        TextView fixedAmount = Ui.text(a,
                a.getString(R.string.home_fixed_month, Money.format(fixedTotal)), 16,
                Ui.pal.text, true);
        fixedAmount.setPadding(0, Ui.dp(a, 6), 0, 0);
        fixedCard.addView(fixedAmount);
        col.addView(fixedCard, fixedParams);

        // Recent activity
        LinearLayout recentHead = Ui.row(a);
        recentHead.setPadding(0, Ui.dp(a, 26), 0, Ui.dp(a, 4));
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

        List<Tx> recent = a.db.entries("all", 0, null, 6);
        if (recent.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_activity), 13);
            empty.setPadding(0, Ui.dp(a, 10), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 4));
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
