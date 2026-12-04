package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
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
        addMasthead(a, col);
        addHero(a, col, d);
        addQuickBook(a, col, d);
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

    /** Wordmark and month on one line, then the personal greeting. */
    private static void addMasthead(MainActivity a, LinearLayout col) {
        LinearLayout top = Comp.row(a);
        TextView wordmark = Comp.display(a, "budgetpools", 19, Theme.text);
        top.addView(wordmark);
        View dot = new View(a);
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        shape.setColor(Theme.accent);
        dot.setBackground(shape);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 5), Theme.dp(a, 5));
        dotParams.leftMargin = Theme.dp(a, 4);
        dotParams.gravity = Gravity.BOTTOM;
        top.addView(dot, dotParams);
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView month = Comp.text(a, MonthEngine.label(a), Theme.T_META, Theme.muted, false);
        top.addView(month);
        col.addView(top);

        TextView hello = Comp.title(a, greeting(a));
        hello.setPadding(0, Theme.dp(a, 10), 0, 0);
        col.addView(hello);
    }

    private static void addHero(final MainActivity a, LinearLayout col, final Data d) {
        LinearLayout hero = Comp.col(a);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 16);

        LinearLayout labelRow = Comp.row(a);
        labelRow.addView(Comp.text(a, a.getString(R.string.home_today_available),
                        Theme.T_LABEL, Theme.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        labelRow.addView(Comp.link(a, a.getString(R.string.home_calc),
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
        hero.addView(labelRow);

        TextView big = Comp.display(a, Money.format(d.perDay), Theme.T_FIGURE, Theme.text);
        big.setPadding(0, Theme.dp(a, 2), 0, 0);
        Comp.oneLine(big, 22, Theme.T_FIGURE);
        hero.addView(big);

        TextView sub = Comp.text(a, d.totalAvailable > 0
                ? a.getString(R.string.home_total_short, Money.format(d.totalAvailable))
                : a.getString(R.string.home_no_income), Theme.T_META, Theme.muted, false);
        sub.setPadding(0, Theme.dp(a, 4), 0, 0);
        hero.addView(sub);

        // One quiet line under the figure: days and the untouched budget.
        TextView meta = Comp.text(a, Text.daysLeft(a, d.days) + "  ·  "
                + a.getString(R.string.home_budget_line, Money.format(d.totalBudget)),
                Theme.T_META, Theme.faint, false);
        meta.setPadding(0, Theme.dp(a, 8), 0, 0);
        hero.addView(meta);

        View rule = Comp.rule(a, Theme.lineSoft);
        LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
        ruleParams.topMargin = Theme.dp(a, 16);
        hero.addView(rule, ruleParams);
        col.addView(hero, params);
    }

    // -------------------------------------------------------------- quick book

    /** The three pools this person actually uses, one tap from a booking. */
    private static void addQuickBook(final MainActivity a, LinearLayout col, Data d) {
        if (d.pools.isEmpty()) {
            return;
        }
        List<Pool> quick = new ArrayList<Pool>();
        for (Long id : a.db.mostUsedPools(3)) {
            Pool p = a.db.pool(id);
            if (p != null) {
                quick.add(p);
            }
        }
        for (Pool p : d.pools) {
            if (quick.size() >= 3) {
                break;
            }
            boolean known = false;
            for (Pool already : quick) {
                if (already.id == p.id) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                quick.add(p);
            }
        }
        if (quick.isEmpty()) {
            return;
        }
        TextView quickLabel = Comp.text(a, a.getString(R.string.home_quick),
                Theme.T_LABEL, Theme.faint, false);
        quickLabel.setPadding(0, Theme.dp(a, 10), 0, 0);
        col.addView(quickLabel);
        LinearLayout chips = Comp.row(a);
        chips.setPadding(0, 0, Theme.dp(a, 8), 0);
        for (Pool p : quick) {
            final Pool pool = p;
            TextView chip = Comp.chip(a, pool.name, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Sheets.entry(a, pool.id, "expense");
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Theme.dp(a, 6);
            chips.addView(chip, params);
        }
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(chips);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 6);
        col.addView(scroll, params);
    }

    // ------------------------------------------------------------------ pools

    private static void addPools(final MainActivity a, LinearLayout col, Data d) {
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

        LinearLayout list = Comp.col(a);
        for (int i = 0; i < d.pools.size(); i++) {
            if (i > 0) {
                list.addView(Comp.divider(a));
            }
            list.addView(poolRow(a, d.pools.get(i), d));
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

    /** A ledger row, not a card: mark, name, figures and one reading of the bar. */
    private static View poolRow(MainActivity a, final Pool pool, Data d) {
        LinearLayout block = Comp.col(a);
        block.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 3));
        int base = Marks.poolColor(pool);
        // This month's spending comes from the ledger, not from the balance:
        // a carried-over pool could otherwise show weeks of rent as 0 %.
        long spentValue = a.db.spentForPool(pool.id, d.monthKey);
        if (spentValue == 0 && pool.balance < pool.budget) {
            spentValue = pool.budget - pool.balance;
        }
        int color = Theme.usageColorFor(spentValue, pool.budget, base);

        LinearLayout row = Comp.row(a);
        View mark = new View(a);
        mark.setBackgroundColor(base);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 3), Theme.dp(a, 32));
        markParams.rightMargin = Theme.dp(a, 10);
        row.addView(mark, markParams);

        LinearLayout titleBox = Comp.col(a);
        TextView name = Comp.text(a, pool.name, Theme.T_BODY, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBox.addView(name);
        TextView spent = Comp.muted(a, a.getString(R.string.pool_spent_line,
                Money.format(spentValue), Money.format(pool.budget)), Theme.T_META);
        spent.setPadding(0, Theme.dp(a, 3), 0, 0);
        titleBox.addView(spent);
        row.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = Comp.col(a);
        right.setGravity(Gravity.END);
        TextView left = Comp.money(a, Money.format(pool.balance), Theme.T_HEADING,
                pool.balance < 0 ? Theme.danger : Theme.text, false);
        left.setGravity(Gravity.END);
        right.addView(left);
        if (pool.budget > 0) {
            TextView percent = Comp.text(a, Theme.percentOf(spentValue, pool.budget) + " %",
                    Theme.T_LABEL, color, true);
            percent.setGravity(Gravity.END);
            percent.setPadding(0, Theme.dp(a, 2), 0, 0);
            right.addView(percent);
        }
        row.addView(right);
        block.addView(row);

        // Straight into the column: a MATCH_PARENT child inside a wrap_content
        // row measured to zero and the bar never appeared.
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 2));
        barParams.topMargin = Theme.dp(a, 9);
        barParams.leftMargin = Theme.dp(a, 13);
        block.addView(Comp.progress(a, pool.budget - spentValue, pool.budget, color, 2),
                barParams);

        if (pool.goal > 0) {
            Long savedValue = d.savedByPool.get(pool.id);
            long saved = savedValue == null ? 0L : savedValue;
            TextView goalLine = Comp.muted(a, Text.savedLine(a, saved, pool.goal), Theme.T_META);
            goalLine.setPadding(Theme.dp(a, 13), Theme.dp(a, 9), 0, Theme.dp(a, 5));
            block.addView(goalLine);
            View goalBar = Comp.progressSaved(a, saved, pool.goal, base, 2);
            LinearLayout.LayoutParams goalParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 2));
            goalParams.leftMargin = Theme.dp(a, 13);
            block.addView(goalBar, goalParams);
        }

        block.setClickable(true);
        block.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.poolDetail(a, pool);
            }
        });
        Comp.press(block);
        return block;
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
        card.setPadding(Theme.dp(a, 12), Theme.dp(a, 2), Theme.dp(a, 12), Theme.dp(a, 2));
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
        row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));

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
        row.addView(Comp.money(a, Money.format(f.amount), Theme.T_BODY, Theme.text, false));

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
        final long cash = a.db.cashBalance();
        col.addView(Comp.sectionHeader(a, a.getString(R.string.cash_title), null, null));
        LinearLayout card = Comp.card(a);
        LinearLayout head = Comp.row(a);
        LinearLayout titleBox = Comp.col(a);
        titleBox.addView(Comp.text(a, a.getString(R.string.cash_wallet_title),
                Theme.T_BODY, Theme.text, true));
        TextView hint = Comp.muted(a, cash == 0
                ? a.getString(R.string.cash_empty) : a.getString(R.string.cash_hint), 11);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Theme.dp(a, 3), 0, 0);
        titleBox.addView(hint);
        head.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView value = Comp.money(a, Money.format(cash), Theme.T_HEADING,
                cash == 0 ? Theme.muted : Theme.text, false);
        value.setGravity(Gravity.END);
        head.addView(value);
        card.addView(head);

        LinearLayout actions = Comp.row(a);
        actions.setPadding(0, Theme.dp(a, 10), 0, 0);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        left.rightMargin = Theme.dp(a, 6);
        actions.addView(Comp.secondary(a, a.getString(R.string.cash_in_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_in");
                    }
                }), left);
        actions.addView(Comp.secondary(a, a.getString(R.string.cash_out_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_out");
                    }
                }), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions);
        col.addView(card);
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
        card.setPadding(Theme.dp(a, 12), Theme.dp(a, 2),
                Theme.dp(a, 12), Theme.dp(a, 2));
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
        bar.setPadding(Theme.dp(a, 16), Theme.dp(a, 10), Theme.dp(a, 16), Theme.dp(a, 12));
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
