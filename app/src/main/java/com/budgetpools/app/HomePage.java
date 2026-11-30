package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Start screen: one clear number, the pools, open tasks and the last entries. */
public class HomePage {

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
        return name.isEmpty() ? base : a.getString(R.string.greeting_with_name, base, name);
    }

    static View build(final MainActivity a) {
        final List<Pool> pools = a.db.pools();
        long totalBudget = 0;
        long totalBalance = 0;
        for (Pool p : pools) {
            totalBudget += p.budget;
            totalBalance += p.balance;
        }
        final String monthKey = MonthEngine.currentKey(a);
        long available = a.db.monthIncome(a, monthKey);

        List<FixedCost> fixed = a.db.fixedCosts();
        boolean globalAuto = Prefs.autoFixed(a);
        long fixedTotal = 0;
        long reservedFixed = 0;
        final List<FixedCost> open = new ArrayList<FixedCost>();
        for (FixedCost f : fixed) {
            fixedTotal += f.amount;
            if (f.poolId <= 0) {
                reservedFixed += f.amount;
            }
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (!automatic && f.amount > 0 && !monthKey.equals(f.paidMonth)) {
                open.add(f);
            }
        }
        // Expenses booked without a pool come straight out of the free money.
        long directSpent = a.db.directExpenses(monthKey);
        final long free = available - reservedFixed - totalBudget - directSpent;
        final long totalAvailable = available > 0 ? totalBalance + free : totalBalance;
        int days = Math.max(1, MonthEngine.remainingDays(a));

        LinearLayout col = Comp.col(a);

        // ------------------------------------------------------------- header
        TextView hello = Comp.text(a, greeting(a), 24, Theme.text, true);
        col.addView(hello);
        TextView month = Comp.muted(a, MonthEngine.label(a) + " \u00B7 "
                + a.getString(R.string.days_left, days), 12);
        month.setPadding(0, Theme.dp(a, 6), 0, 0);
        col.addView(month);

        // ------------------------------------------------------------- hero
        // No card around the number: the page itself is the surface.
        LinearLayout hero = Comp.col(a);
        hero.addView(Comp.section(a, a.getString(R.string.home_per_day)));
        TextView big = Comp.money(a, Money.format(Math.max(0, totalAvailable) / days),
                38, Theme.text, true);
        big.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            big.setAutoSizeTextTypeUniformWithConfiguration(24, 38, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        big.setPadding(0, Theme.dp(a, 10), 0, 0);
        hero.addView(big);
        TextView sub = Comp.muted(a, available > 0
                ? a.getString(R.string.home_total_short, Money.format(totalAvailable))
                : a.getString(R.string.home_no_income), 12);
        sub.setPadding(0, Theme.dp(a, 6), 0, 0);
        hero.addView(sub);

        if (!(available <= 0 && pools.isEmpty() && fixedTotal == 0)) {
            View divider = new View(a);
            divider.setBackgroundColor(Theme.line);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
            dividerParams.topMargin = Theme.dp(a, 18);
            hero.addView(divider, dividerParams);

            LinearLayout stats = Comp.row(a);
            stats.setPadding(0, Theme.dp(a, 14), 0, 0);
            stats.addView(Comp.stat(a, a.getString(R.string.records_filter_income),
                            Money.format(available), Theme.text),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stats.addView(Comp.stat(a, a.getString(R.string.fixed_title),
                            Money.format(fixedTotal), Theme.text),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stats.addView(Comp.stat(a, a.getString(R.string.home_free), Money.format(free),
                            free < 0 ? Theme.danger : Theme.text),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            hero.addView(stats);
        }
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroParams.topMargin = Theme.dp(a, 22);
        col.addView(hero, heroParams);

        // ---------------------------------------------------------- actions
        LinearLayout actions = Comp.row(a);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = Theme.dp(a, 12);
        actions.addView(Comp.primary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.entry(a, 0, null);
                    }
                }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(actions, actionsParams);

        // ------------------------------------------------------------ pools
        col.addView(Comp.sectionHeader(a, a.getString(R.string.home_categories),
                pools.isEmpty() ? null : a.getString(R.string.home_new_pool),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                }));

        if (pools.isEmpty()) {
            LinearLayout empty = Comp.card(a);
            empty.addView(Comp.muted(a, a.getString(R.string.home_no_pools), 13));
            TextView add = Comp.secondary(a, a.getString(R.string.pool_new_title),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.pool(a, null);
                        }
                    });
            LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            addParams.topMargin = Theme.dp(a, 12);
            empty.addView(add, addParams);
            col.addView(empty);
        } else {
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 4));
            for (int i = 0; i < pools.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(poolRow(a, pools.get(i)));
            }
            col.addView(card);
        }

        // ------------------------------------------------------------- open
        if (!open.isEmpty()) {
            col.addView(Comp.sectionHeader(a, a.getString(R.string.home_tasks),
                    open.size() > 1 ? a.getString(R.string.action_pay_all) : null,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            FixedPage.payAllOpen(a);
                        }
                    }));
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 4));
            for (int i = 0; i < open.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(openRow(a, open.get(i)));
            }
            col.addView(card);
        }

        // ------------------------------------------------------------- cash
        if (Prefs.cashEnabled(a)) {
            col.addView(Comp.sectionHeader(a, a.getString(R.string.cash_title), null, null));
            LinearLayout card = Comp.card(a);
            LinearLayout head = Comp.row(a);
            head.addView(Comp.money(a, Money.format(a.db.cashBalance()), 22, Theme.text, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (a.db.cashBalance() == 0) {
                head.addView(Comp.muted(a, a.getString(R.string.status_empty), 12));
            }
            card.addView(head);

            View divider = Comp.divider(a);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
            dividerParams.topMargin = Theme.dp(a, 14);
            card.addView(divider, dividerParams);

            LinearLayout cashActions = Comp.row(a);
            cashActions.setPadding(0, Theme.dp(a, 6), 0, 0);
            TextView cashIn = Comp.link(a, a.getString(R.string.home_cash_in), Theme.accent,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.entry(a, 0, "cash_in");
                        }
                    });
            cashIn.setGravity(android.view.Gravity.CENTER);
            cashIn.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));
            TextView cashOut = Comp.link(a, a.getString(R.string.home_cash_out), Theme.accent,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.entry(a, 0, "cash_out");
                        }
                    });
            cashOut.setGravity(android.view.Gravity.CENTER);
            cashOut.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));
            cashActions.addView(cashIn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            cashActions.addView(cashOut, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(cashActions);
            col.addView(card);
        }

        // ----------------------------------------------------------- recent
        List<Tx> recent = a.db.entries("all", 0, monthKey, 3);
        col.addView(Comp.sectionHeader(a, a.getString(R.string.home_recent),
                recent.isEmpty() ? null : a.getString(R.string.home_all),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));
        if (recent.isEmpty()) {
            TextView empty = Comp.muted(a, a.getString(R.string.home_no_activity), 13);
            empty.setPadding(0, Theme.dp(a, 2), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 4));
            for (int i = 0; i < recent.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(TxPage.row(a, recent.get(i), false));
            }
            col.addView(card);
        }

        ScrollView scroll = Comp.page(a, col);
        Comp.fadeIn(col);
        return scroll;
    }

    private static View poolRow(final MainActivity a, final Pool pool) {
        LinearLayout box = Comp.col(a);
        box.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 14));

        int poolColor = pool.color == 0 ? Theme.accent : pool.color;
        LinearLayout top = Comp.row(a);
        TextView name = Comp.text(a, pool.name, 15, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Comp.money(a, Money.format(pool.balance), 15,
                Theme.spentColor(pool.balance, pool.budget), true));
        box.addView(top);

        // A label only when it matters; the bar carries the rest.
        int status = Theme.statusRes(pool.balance, pool.budget);
        if (status != 0) {
            TextView note = Comp.text(a, a.getString(status), 11.5f,
                    Theme.spentColor(pool.balance, pool.budget), false);
            note.setPadding(0, Theme.dp(a, 4), 0, 0);
            box.addView(note);
        }

        View bar = Comp.progress(a, pool.balance, pool.budget, poolColor, 3);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 3));
        progressParams.topMargin = Theme.dp(a, 10);
        box.addView(bar, progressParams);

        box.setClickable(true);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.poolDetail(a, pool);
            }
        });
        Comp.press(box);
        return box;
    }

    private static View openRow(final MainActivity a, final FixedCost f) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));

        View circle = new View(a);
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        shape.setColor(android.graphics.Color.TRANSPARENT);
        shape.setStroke(Theme.dp(a, 2), Theme.muted);
        circle.setBackground(shape);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 20), Theme.dp(a, 20));
        circleParams.rightMargin = Theme.dp(a, 12);
        row.addView(circle, circleParams);

        LinearLayout text = Comp.col(a);
        text.addView(Comp.text(a, f.name, 15, Theme.text, false));
        if (f.poolId > 0) {
            TextView sub = Comp.muted(a, Text.poolName(a, f.poolId), 11);
            sub.setPadding(0, Theme.dp(a, 3), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Comp.money(a, Money.format(f.amount), 15, Theme.text, true));

        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FixedPage.markPaid(a, f);
            }
        });
        Comp.press(row);
        return row;
    }
}
