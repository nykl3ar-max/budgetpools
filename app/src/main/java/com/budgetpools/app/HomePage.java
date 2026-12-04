package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Start screen: one daily figure, then the things that need attention. */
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
        final Data d = new Data(a);
        LinearLayout col = Comp.col(a);
        addHeader(a, col);
        addHero(a, col, d);
        addPools(a, col, d);
        addTasks(a, col, d);
        addCash(a, col);
        addRecent(a, col, d);
        return wrap(a, col);
    }

    // ------------------------------------------------------------------- data

    /** Every figure the dashboard needs, calculated once. */
    private static final class Data {
        final List<Pool> pools;
        final List<FixedCost> open = new ArrayList<FixedCost>();
        final String monthKey;
        final long totalBudget;
        final long totalBalance;
        final long available;
        final long reservedFixed;
        final long directSpent;
        final long free;
        final long totalAvailable;
        final long perDay;
        final int days;
        final java.util.LinkedHashMap<Long, Long> savedByPool;

        Data(MainActivity a) {
            pools = a.db.pools();
            savedByPool = a.db.savedByPool();
            long budgets = 0;
            long balances = 0;
            for (Pool p : pools) {
                budgets += p.budget;
                balances += p.balance;
            }
            totalBudget = budgets;
            totalBalance = balances;
            monthKey = MonthEngine.currentKey(a);
            available = a.db.monthIncome(a, monthKey);

            List<FixedCost> fixed = a.db.fixedCosts();
            long reserved = 0;
            for (FixedCost f : fixed) {
                if (f.poolId <= 0) {
                    reserved += f.amount;
                }
                if (f.amount > 0 && !monthKey.equals(f.paidMonth)) {
                    open.add(f);
                }
            }
            reservedFixed = reserved;
            directSpent = a.db.directExpenses(monthKey);
            free = available - reservedFixed - totalBudget - directSpent;
            totalAvailable = available > 0 ? totalBalance + free : totalBalance;
            days = Math.max(1, MonthEngine.remainingDays(a));
            perDay = Math.max(0, totalAvailable) / days;
        }
    }

    // ---------------------------------------------------------------- header

    /** The home screen greets a person first; the monthly context stays close by. */
    private static void addHeader(MainActivity a, LinearLayout col) {
        col.addView(Comp.header(a, greeting(a), null, null));
        TextView month = Comp.muted(a, MonthEngine.label(a), Theme.T_CONTROL);
        month.setPadding(0, Theme.dp(a, 2), 0, 0);
        col.addView(month);
    }

    private static void addHero(final MainActivity a, LinearLayout col, final Data d) {
        LinearLayout hero = Comp.col(a);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 24);

        hero.addView(Comp.section(a, a.getString(R.string.home_today_available)));

        TextView big = Comp.display(a, Money.format(d.perDay), Theme.T_FIGURE, Theme.text);
        big.setPadding(0, Theme.dp(a, 8), 0, 0);
        Comp.oneLine(big, 22, Theme.T_FIGURE);
        hero.addView(big);

        TextView sub = Comp.text(a, d.totalAvailable > 0
                ? a.getString(R.string.home_total_short, Money.format(d.totalAvailable))
                : a.getString(R.string.home_no_income), Theme.T_CONTROL, Theme.muted, false);
        sub.setPadding(0, Theme.dp(a, 7), 0, 0);
        hero.addView(sub);

        LinearLayout explain = Comp.row(a);
        explain.setPadding(0, Theme.dp(a, 14), 0, 0);
        explain.addView(Comp.text(a, Text.daysLeft(a, d.days),
                        Theme.T_LABEL, Theme.faint, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        explain.addView(Comp.link(a, a.getString(R.string.home_calc),
                Theme.action, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Dlg.message(a, a.getString(R.string.home_explain_title),
                                a.getString(R.string.home_explain_body,
                                        Money.format(d.available), Money.format(d.reservedFixed),
                                        Money.format(d.totalBudget), Money.format(d.directSpent),
                                        Money.format(d.free), Money.format(d.totalAvailable),
                                        Money.format(d.perDay)));
                    }
                }));
        hero.addView(explain);
        col.addView(hero, params);
    }

    // ------------------------------------------------------------------ pools

    private static void addPools(MainActivity a, LinearLayout col, Data d) {
        col.addView(Comp.sectionHeader(a, a.getString(R.string.home_pools),
                d.pools.isEmpty() ? null : a.getString(R.string.home_new_pool),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                }));

        if (d.pools.isEmpty()) {
            col.addView(emptyPools(a));
            return;
        }

        LinearLayout list = Comp.card(a);
        list.setPadding(0, 0, 0, 0);
        for (int i = 0; i < d.pools.size(); i++) {
            if (i > 0) {
                list.addView(Comp.divider(a));
            }
            list.addView(poolCard(a, d.pools.get(i), d));
        }
        col.addView(list);
    }

    private static View emptyPools(final MainActivity a) {
        return Comp.empty(a, a.getString(R.string.home_no_pools_title),
                a.getString(R.string.home_no_pools_hint),
                a.getString(R.string.pool_new_title), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                });
    }

    private static View poolCard(MainActivity a, final Pool pool, Data d) {
        LinearLayout card = Comp.col(a);
        card.setPadding(Theme.dp(a, 16), Theme.dp(a, 16), Theme.dp(a, 16), Theme.dp(a, 16));
        int base = Marks.poolColor(pool);
        int color = Theme.usageColor(pool.balance, pool.budget, base);

        LinearLayout top = Comp.row(a);
        View mark = new View(a);
        mark.setBackgroundColor(base);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 4), Theme.dp(a, 38));
        markParams.rightMargin = Theme.dp(a, 12);
        top.addView(mark, markParams);

        LinearLayout titleBox = Comp.col(a);
        TextView name = Comp.text(a, pool.name, Theme.T_BODY, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBox.addView(name);
        TextView spent = Comp.muted(a, a.getString(R.string.pool_spent_line,
                Money.format(Theme.spent(pool.balance, pool.budget)),
                Money.format(pool.budget)), 12);
        spent.setPadding(0, Theme.dp(a, 4), 0, 0);
        titleBox.addView(spent);
        top.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = Comp.col(a);
        right.setGravity(Gravity.END);
        TextView left = Comp.money(a, Money.format(pool.balance), Theme.T_BODY,
                pool.balance < 0 ? Theme.danger : Theme.text, true);
        left.setGravity(Gravity.END);
        right.addView(left);
        top.addView(right);
        card.addView(top);

        LinearLayout barRow = Comp.row(a);
        barRow.setPadding(0, Theme.dp(a, 14), 0, 0);
        View bar = Comp.progress(a, pool.balance, pool.budget, color, 3);
        barRow.addView(bar, new LinearLayout.LayoutParams(
                0, Theme.dp(a, 3), 1f));
        // One reading at the end of the bar, the same on every card: how much
        // of the budget is spent. The colour carries whether that is a lot.
        if (pool.budget > 0) {
            TextView percent = Comp.text(a, Theme.percent(pool.balance, pool.budget) + " %",
                    Theme.T_LABEL, color, true);
            LinearLayout.LayoutParams percentParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            percentParams.leftMargin = Theme.dp(a, 8);
            barRow.addView(percent, percentParams);
        }
        card.addView(barRow);

        if (pool.goal > 0) {
            Long savedValue = d.savedByPool.get(pool.id);
            long saved = savedValue == null ? 0L : savedValue;
            TextView goalLine = Comp.muted(a, Text.savedLine(a, saved, pool.goal), Theme.T_META);
            goalLine.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 8));
            card.addView(goalLine);
            card.addView(Comp.progressSaved(a, saved, pool.goal, base, 3));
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

    // ------------------------------------------------------------------ tasks

    private static void addTasks(MainActivity a, LinearLayout col, Data d) {
        if (d.open.isEmpty()) {
            return;
        }
        col.addView(Comp.sectionHeader(a, a.getString(R.string.home_tasks),
                d.open.size() > 1 ? a.getString(R.string.action_pay_all) : null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        FixedPage.payAllOpen(a);
                    }
                }));
        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 2));
        for (int i = 0; i < d.open.size(); i++) {
            if (i > 0) {
                card.addView(Comp.divider(a));
            }
            card.addView(taskRow(a, d.open.get(i)));
        }
        col.addView(card);
    }

    private static View taskRow(final MainActivity a, final FixedCost f) {
        final boolean[] busy = {false};
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));

        final TextView circle = Comp.text(a, "", Theme.T_META, Theme.muted, true);
        circle.setGravity(Gravity.CENTER);
        circle.setContentDescription(a.getString(R.string.fixed_mark_paid));
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(a, 14));
        shape.setColor(android.graphics.Color.TRANSPARENT);
        shape.setStroke(Theme.dp(a, 1), Theme.faint);
        circle.setBackground(shape);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 30), Theme.dp(a, 30));
        circleParams.rightMargin = Theme.dp(a, 12);
        row.addView(circle, circleParams);

        LinearLayout text = Comp.col(a);
        text.addView(Comp.text(a, f.name, Theme.T_BODY, Theme.text, false));
        if (f.poolId > 0) {
            TextView sub = Comp.muted(a, Text.poolName(a, f.poolId), Theme.T_META);
            sub.setPadding(0, Theme.dp(a, 3), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Comp.money(a, Money.format(f.amount), Theme.T_BODY, Theme.text, true));

        View.OnClickListener tick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (busy[0]) {
                    return;
                }
                busy[0] = true;
                Comp.celebrateCheck(circle, new Runnable() {
                    @Override
                    public void run() {
                        FixedPage.markPaid(a, f);
                    }
                });
            }
        };
        circle.setOnClickListener(tick);
        row.setOnClickListener(tick);
        Comp.press(row);
        return row;
    }

    // ------------------------------------------------------------------- cash

    private static void addCash(MainActivity a, LinearLayout col) {
        if (!Prefs.cashEnabled(a)) {
            return;
        }
        col.addView(Comp.sectionHeader(a, a.getString(R.string.cash_title), null, null));
        col.addView(cashCard(a));
    }

    private static View cashCard(final MainActivity a) {
        final long cash = a.db.cashBalance();
        LinearLayout card = Comp.card(a);

        LinearLayout head = Comp.row(a);
        LinearLayout titleBox = Comp.col(a);
        titleBox.addView(Comp.text(a, a.getString(R.string.cash_balance_title), Theme.T_BODY, Theme.text, true));
        TextView hint = Comp.muted(a, cash == 0
                ? a.getString(R.string.cash_empty) : a.getString(R.string.cash_hint), 11);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Theme.dp(a, 4), 0, 0);
        titleBox.addView(hint);
        head.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = Comp.money(a, Money.format(cash), Theme.T_HEADING,
                cash == 0 ? Theme.muted : Theme.text, true);
        value.setGravity(Gravity.END);
        head.addView(value);
        card.addView(head);

        LinearLayout cashActions = Comp.row(a);
        cashActions.setPadding(0, Theme.dp(a, 14), 0, 0);
        LinearLayout.LayoutParams leftAction = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftAction.rightMargin = Theme.dp(a, 8);
        cashActions.addView(Comp.secondary(a, a.getString(R.string.cash_in_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_in");
                    }
                }), leftAction);
        cashActions.addView(Comp.secondary(a, a.getString(R.string.cash_out_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_out");
                    }
                }), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(cashActions);
        return card;
    }

    // ----------------------------------------------------------------- recent

    private static void addRecent(final MainActivity a, LinearLayout col, Data d) {
        List<Tx> recent = a.db.entries("all", 0, d.monthKey, 3);
        col.addView(Comp.sectionHeader(a, a.getString(R.string.home_recent),
                recent.isEmpty() ? null : a.getString(R.string.home_all),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));

        if (recent.isEmpty()) {
            LinearLayout empty = Comp.card(a);
            empty.addView(Comp.text(a, a.getString(R.string.home_no_activity),
                    Theme.T_BODY, Theme.text, true));
            TextView hint = Comp.muted(a, a.getString(R.string.home_recent_empty_hint), Theme.T_META);
            hint.setPadding(0, Theme.dp(a, 5), 0, 0);
            empty.addView(hint);
            col.addView(empty);
            return;
        }

        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2),
                Theme.dp(a, 16), Theme.dp(a, 2));
        for (int i = 0; i < recent.size(); i++) {
            if (i > 0) {
                card.addView(Comp.divider(a));
            }
            card.addView(TxPage.row(a, recent.get(i), true));
        }
        col.addView(card);
    }

    // ---------------------------------------------------------------- wrapper

    private static View wrap(final MainActivity a, LinearLayout col) {
        ScrollView scroll = Comp.page(a, col);

        LinearLayout root = Comp.col(a);
        root.setBackgroundColor(Theme.bg);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bottom = Comp.col(a);
        bottom.addView(Comp.divider(a), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1))));

        LinearLayout bar = Comp.col(a);
        bar.setBackgroundColor(Theme.bg);
        bar.setPadding(Theme.dp(a, 16), Theme.dp(a, 12), Theme.dp(a, 16), Theme.dp(a, 16));
        bar.addView(Comp.primary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.entry(a, 0, null);
                    }
                }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bottom.addView(bar);
        root.addView(bottom, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return root;
    }
}
