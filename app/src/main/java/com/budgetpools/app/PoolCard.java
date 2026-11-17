package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Pool surface with colour dot, remaining amount, percentage and progress bar. */
public class PoolCard {

    static View build(final MainActivity a, final Pool pool, final boolean detailed) {
        LinearLayout card = Ui.card(a);
        card.setClickable(true);

        LinearLayout head = Ui.row(a);
        View dot = Ui.dot(a, pool.color, 10);
        head.addView(dot);
        TextView name = Ui.text(a, pool.name, 16, Ui.pal.text, true);
        name.setPadding(Ui.dp(a, 10), 0, 0, 0);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView percent = Ui.text(a, Ui.percent(pool.balance, pool.budget), 13,
                Ui.statusColor(pool.balance, pool.budget, Ui.pal.muted), true);
        head.addView(percent);
        card.addView(head);

        TextView amount = Ui.text(a, Money.format(pool.balance), 24,
                Ui.statusColor(pool.balance, pool.budget, Ui.pal.text), true);
        amount.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 2));
        card.addView(amount);

        TextView of = Ui.muted(a, a.getString(R.string.home_of, Money.format(pool.budget)), 12);
        card.addView(of);

        View bar = Ui.progress(a, pool.balance, pool.budget, pool.color);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 7));
        barParams.topMargin = Ui.dp(a, 12);
        card.addView(bar, barParams);

        if (detailed) {
            TextView budgetLine = Ui.muted(a, a.getString(R.string.pool_budget_line,
                    Money.format(pool.budget)), 12);
            budgetLine.setPadding(0, Ui.dp(a, 10), 0, 0);
            card.addView(budgetLine);

            String rollover;
            if (pool.rollover == 1) {
                rollover = a.getString(R.string.rollover_carry);
            } else if (pool.rollover == 0) {
                rollover = a.getString(R.string.rollover_reset);
            } else {
                rollover = a.getString(R.string.rollover_global);
            }
            card.addView(Ui.muted(a, a.getString(R.string.pool_rollover_line, rollover), 12));
        }

        long saved = savedFor(a, pool.id);
        if (saved > 0) {
            TextView savedLine = Ui.muted(a, a.getString(R.string.home_saved_month,
                    Money.format(saved)), 12);
            savedLine.setPadding(0, Ui.dp(a, 6), 0, 0);
            card.addView(savedLine);
        }

        LinearLayout actions = Ui.row(a);
        actions.setPadding(0, Ui.dp(a, 6), 0, 0);
        actions.addView(Ui.link(a, a.getString(R.string.action_expense), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, "expense", pool.id);
                    }
                }));
        actions.addView(Ui.link(a, a.getString(R.string.action_income), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, "income", pool.id);
                    }
                }));
        actions.addView(Ui.link(a, a.getString(R.string.action_saving), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, "saving", pool.id);
                    }
                }));
        actions.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.pool(a, pool);
                    }
                }));
        card.addView(actions);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.recordsFilter = 0;
                a.recordsAllTime = false;
                a.setTab(MainActivity.TAB_RECORDS);
            }
        });

        return card;
    }

    static long savedFor(MainActivity a, long poolId) {
        long sum = 0;
        for (Tx t : a.db.entries("saving", poolId, MonthEngine.currentKey(a), 0)) {
            sum += t.amount;
        }
        return sum;
    }
}
