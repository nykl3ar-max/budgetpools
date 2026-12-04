package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** All pools in one place: what is left, what is spent, what is saved. */
public class PoolsPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.header(a, a.getString(R.string.home_pools),
                a.getString(R.string.home_new_pool), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                }));

        final List<Pool> pools = a.db.pools();
        final String monthKey = MonthEngine.currentKey(a);
        if (pools.isEmpty()) {
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyParams.topMargin = Theme.dp(a, 20);
            col.addView(Comp.empty(a, a.getString(R.string.home_no_pools_title),
                    a.getString(R.string.home_no_pools_hint),
                    a.getString(R.string.pool_new_title), new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.pool(a, null);
                        }
                    }), emptyParams);
            return Comp.page(a, col);
        }

        long budget = 0;
        long balance = 0;
        long spent = 0;
        for (Pool pool : pools) {
            budget += pool.budget;
            balance += pool.balance;
            spent += a.db.spentForPool(pool.id, monthKey);
        }

        LinearLayout summary = Comp.card(a);
        summary.addView(Comp.statStrip(a,
                new String[]{
                        a.getString(R.string.pools_budget_total),
                        a.getString(R.string.pools_balance_total),
                        a.getString(R.string.pools_spent_month)
                },
                new String[]{
                        Money.format(budget),
                        Money.format(balance),
                        Money.format(spent)
                },
                new int[]{
                        Theme.text,
                        balance < 0 ? Theme.danger : Theme.text,
                        Theme.text
                }));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 16);
        col.addView(summary, summaryParams);

        java.util.LinkedHashMap<Long, Long> saved = a.db.savedByPool();
        for (int i = 0; i < pools.size(); i++) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Theme.dp(a, 12);
            Long savedValue = saved.get(pools.get(i).id);
            col.addView(poolCard(a, pools.get(i), monthKey,
                    savedValue == null ? 0L : savedValue), params);
        }

        col.addView(Comp.spacer(a, 6));
        return Comp.page(a, col);
    }

    private static View poolCard(final MainActivity a, final Pool pool,
                                 String monthKey, long saved) {
        LinearLayout card = Comp.card(a);
        long spentValue = a.db.spentForPool(pool.id, monthKey);
        int base = Marks.poolColor(pool);
        int color = Theme.usageColorFor(spentValue, pool.budget, base);

        LinearLayout top = Comp.row(a);
        View dot = Comp.dot(a, base, 9);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 9), Theme.dp(a, 9));
        dotParams.rightMargin = Theme.dp(a, 12);
        top.addView(dot, dotParams);

        LinearLayout names = Comp.col(a);
        TextView name = Comp.text(a, pool.name, 16, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        names.addView(name);
        if (pool.categoryId > 0) {
            String categoryName = Text.categoryName(a, pool.categoryId);
            // A pool called "Freizeit" needs no second line saying "Freizeit".
            if (!categoryName.equalsIgnoreCase(pool.name)) {
                TextView category = Comp.muted(a, categoryName, 11.5f);
                category.setPadding(0, Theme.dp(a, 4), 0, 0);
                names.addView(category);
            }
        }
        top.addView(names, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = Comp.col(a);
        right.setGravity(Gravity.END);
        TextView value = Comp.money(a, Money.format(pool.balance), 20,
                pool.balance < 0 ? Theme.danger : Theme.text, false);
        value.setGravity(Gravity.END);
        right.addView(value);
        TextView caption = Comp.text(a, a.getString(R.string.pools_balance_total),
                10.5f, Theme.muted, true);
        caption.setGravity(Gravity.END);
        caption.setPadding(0, Theme.dp(a, 3), 0, 0);
        right.addView(caption);
        top.addView(right);
        card.addView(top);

        View bar = Comp.progress(a, pool.budget - spentValue, pool.budget, color, 6);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 6));
        barParams.topMargin = Theme.dp(a, 14);
        card.addView(bar, barParams);

        LinearLayout bottom = Comp.row(a);
        bottom.setPadding(0, Theme.dp(a, 11), 0, 0);
        TextView spentLine = Comp.muted(a, a.getString(R.string.pool_spent_line,
                Money.format(spentValue), Money.format(pool.budget)), 11.5f);
        spentLine.setSingleLine(true);
        spentLine.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bottom.addView(spentLine, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (pool.budget > 0) {
            bottom.addView(Comp.badge(a,
                    Theme.percentOf(spentValue, pool.budget) + " %", color));
        } else {
            bottom.addView(Comp.badge(a, a.getString(R.string.pool_no_budget),
                    Theme.alpha(Theme.muted, 0.9f)));
        }
        card.addView(bottom);

        if (pool.goal > 0) {
            TextView goal = Comp.muted(a, Text.savedLine(a, saved, pool.goal), 11.5f);
            goal.setPadding(0, Theme.dp(a, 12), 0, 0);
            card.addView(goal);
            View goalBar = Comp.progressSaved(a, saved, pool.goal, base, 3);
            LinearLayout.LayoutParams goalParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 3));
            goalParams.topMargin = Theme.dp(a, 6);
            card.addView(goalBar, goalParams);
        }

        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.poolDetail(a, pool);
            }
        });
        Comp.press(card);
        return card;
    }
}
