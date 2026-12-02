package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Start screen: the day number, then pools, tasks, cash and the latest bookings. */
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
        addHeader(a, col, d);
        if (d.custom) {
            addCustom(a, col, d);
        } else {
            addPreset(a, col, d);
        }
        return wrap(a, col);
    }

    // ------------------------------------------------------------------- data

    /** Every figure the dashboard needs, calculated once for all layouts. */
    private static final class Data {
        final List<Pool> pools;
        final List<FixedCost> open = new ArrayList<FixedCost>();
        final String monthKey;
        final long totalBudget;
        final long totalBalance;
        final long available;
        final long fixedTotal;
        final long reservedFixed;
        final long directSpent;
        final long free;
        final long totalAvailable;
        final long perDay;
        final int days;
        final HomeLayout layout;
        final boolean custom;
        final boolean card;
        final boolean focus;
        final boolean empty;

        Data(MainActivity a) {
            pools = a.db.pools();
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
            boolean globalAuto = Prefs.autoFixed(a);
            long total = 0;
            long reserved = 0;
            for (FixedCost f : fixed) {
                total += f.amount;
                if (f.poolId <= 0) {
                    reserved += f.amount;
                }
                boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
                if (!automatic && f.amount > 0 && !monthKey.equals(f.paidMonth)) {
                    open.add(f);
                }
            }
            fixedTotal = total;
            reservedFixed = reserved;
            directSpent = a.db.directExpenses(monthKey);
            free = available - reservedFixed - totalBudget - directSpent;
            totalAvailable = available > 0 ? totalBalance + free : totalBalance;
            days = Math.max(1, MonthEngine.remainingDays(a));
            perDay = Math.max(0, totalAvailable) / days;
            layout = HomeLayout.fromKey(Prefs.homeLayout(a));
            custom = layout == HomeLayout.CUSTOM;
            card = layout == HomeLayout.CARDS;
            focus = layout == HomeLayout.FOCUS;
            empty = available <= 0 && pools.isEmpty() && fixedTotal == 0;
        }
    }

    // --------------------------------------------------------------- presets

    private static void addPreset(final MainActivity a, LinearLayout col, final Data d) {
        LinearLayout hero = dayWidget(a, d);
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroParams.topMargin = Theme.dp(a, 28);
        col.addView(hero, heroParams);

        if (!d.focus && !d.empty) {
            col.addView(availableStrip(a, d));
        }

        col.addView(poolsWidget(a, d));

        if (d.focus) {
            TextView hint = Comp.muted(a, a.getString(R.string.layout_focus_hint), 11);
            hint.setPadding(0, Theme.dp(a, 18), 0, 0);
            col.addView(hint);
        }

        if (!d.focus) {
            View tasks = tasksWidget(a, d);
            if (tasks != null) {
                col.addView(tasks);
            }
        }

        View cash = cashWidget(a, d);
        if (cash != null) {
            col.addView(cash);
        }

        if (!d.focus) {
            col.addView(recentWidget(a, d));
        }
    }

    private static void addCustom(final MainActivity a, LinearLayout col, final Data d) {
        boolean added = false;
        List<HomeWidget> visible = HomeWidgets.visible(a);
        for (HomeWidget widget : visible) {
            View view;
            if (widget == HomeWidget.DAY) {
                view = dayWidget(a, d);
            } else if (widget == HomeWidget.AVAILABLE) {
                view = availableWidget(a, d);
            } else if (widget == HomeWidget.POOLS) {
                view = poolsWidget(a, d);
            } else if (widget == HomeWidget.TASKS) {
                String title = a.getString(R.string.widget_tasks);
                view = tasksWidget(a, d, title);
                if (view == null) {
                    view = emptyTasksWidget(a, d, title);
                }
            } else if (widget == HomeWidget.CASH) {
                view = cashWidget(a, d);
            } else {
                view = recentWidget(a, d);
            }
            if (view == null) {
                continue;
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (widget == HomeWidget.DAY) {
                params.topMargin = Theme.dp(a, 28);
            }
            col.addView(view, params);
            added = true;
        }
        if (!added) {
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyParams.topMargin = Theme.dp(a, 28);
            // A selected tile can legitimately have no data (no open fixed costs,
            // cash switched off). Say so instead of claiming no tiles are enabled.
            boolean selected = HomeWidgets.enabledCount(a) > 0;
            col.addView(Comp.empty(a, "\u2014",
                    a.getString(selected ? R.string.widgets_no_content_title
                            : R.string.widgets_empty_title),
                    a.getString(selected ? R.string.widgets_no_content_hint
                            : R.string.widgets_empty_hint),
                    a.getString(R.string.widgets_customize),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.openHomeWidgets();
                        }
                    }), emptyParams);
        }
    }

    // --------------------------------------------------------------- widgets

    private static LinearLayout dayWidget(final MainActivity a, final Data d) {
        LinearLayout hero = Comp.heroCard(a);
        hero.addView(Comp.divider(a));
        TextView dailyLabel = Comp.section(a, a.getString(d.days == 1
                ? R.string.home_today : R.string.home_per_day));
        dailyLabel.setPadding(0, Theme.dp(a, 18), 0, 0);
        hero.addView(dailyLabel);
        TextView big = Comp.display(a, Money.format(d.perDay), 52, Theme.text);
        big.setMaxLines(1);
        big.setPadding(0, Theme.dp(a, 8), 0, 0);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            big.setAutoSizeTextTypeUniformWithConfiguration(28, 52, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        hero.addView(big);

        TextView sub = Comp.text(a, d.totalAvailable > 0
                ? a.getString(R.string.home_total_short, Money.format(d.totalAvailable))
                : a.getString(R.string.home_no_income), 12.5f, Theme.muted, false);
        sub.setPadding(0, Theme.dp(a, 8), 0, 0);
        hero.addView(sub);
        View heroRule = Comp.divider(a);
        LinearLayout.LayoutParams heroRuleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
        heroRuleParams.topMargin = Theme.dp(a, 22);
        hero.addView(heroRule, heroRuleParams);

        hero.setClickable(true);
        hero.setOnClickListener(explainListener(a, d));
        Comp.press(hero);
        return hero;
    }

    private static View availableWidget(final MainActivity a, final Data d) {
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, a.getString(R.string.widget_available),
                null, null));
        LinearLayout card = Comp.card(a);
        TextView total = Comp.display(a, Money.format(d.totalAvailable), 34,
                d.totalAvailable < 0 ? Theme.danger : Theme.text);
        total.setMaxLines(1);
        card.addView(total);
        TextView free = Comp.muted(a, a.getString(R.string.widget_available_free,
                Money.format(d.free)), 12);
        free.setPadding(0, Theme.dp(a, 6), 0, 0);
        card.addView(free);
        card.setClickable(true);
        card.setOnClickListener(explainListener(a, d));
        Comp.press(card);
        block.addView(card);
        return block;
    }

    private static View availableStrip(final MainActivity a, final Data d) {
        // The preset layouts keep the quiet three-figure strip; the custom
        // dashboard uses the larger "total available" tile instead.
        LinearLayout overview = Comp.row(a);
        overview.setPadding(0, Theme.dp(a, 18), 0, 0);
        overview.addView(Comp.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(d.available), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        overview.addView(Comp.verticalRule(a, 36),
                new LinearLayout.LayoutParams(Math.max(1, Theme.dp(a, 1)),
                        Theme.dp(a, 36)));
        overview.addView(Comp.stat(a, a.getString(R.string.fixed_total_home),
                        Money.format(d.fixedTotal), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        overview.addView(Comp.verticalRule(a, 36),
                new LinearLayout.LayoutParams(Math.max(1, Theme.dp(a, 1)),
                        Theme.dp(a, 36)));
        overview.addView(Comp.stat(a, a.getString(R.string.home_free), Money.format(d.free),
                        d.free < 0 ? Theme.danger : Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return overview;
    }

    private static View poolsWidget(final MainActivity a, final Data d) {
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, a.getString(R.string.home_pools),
                d.pools.isEmpty() ? null : a.getString(R.string.home_new_pool),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                }));

        if (d.pools.isEmpty()) {
            block.addView(emptyPools(a));
        } else if (d.card) {
            // One plate per pool: more air, same ledger language.
            for (int i = 0; i < d.pools.size(); i++) {
                LinearLayout shell = Comp.card(a);
                shell.setPadding(0, 0, 0, 0);
                shell.addView(poolCard(a, d.pools.get(i)));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) {
                    params.topMargin = Theme.dp(a, 10);
                }
                block.addView(shell, params);
            }
        } else {
            LinearLayout poolList = Comp.card(a);
            poolList.setPadding(0, 0, 0, 0);
            for (int i = 0; i < d.pools.size(); i++) {
                if (i > 0) {
                    poolList.addView(Comp.divider(a));
                }
                poolList.addView(poolCard(a, d.pools.get(i)));
            }
            block.addView(poolList);
        }
        return block;
    }

    /** A selected empty tile still shows up: its switch must not lie. */
    private static View emptyTasksWidget(final MainActivity a, final Data d,
                                         String title) {
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, title, null, null));
        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 18), Theme.dp(a, 16),
                Theme.dp(a, 18), Theme.dp(a, 16));
        card.addView(Comp.muted(a, a.getString(d.fixedTotal == 0
                ? R.string.fixed_empty : R.string.fixed_none_open), 12));
        block.addView(card);
        return block;
    }

    private static View tasksWidget(final MainActivity a, final Data d) {
        return tasksWidget(a, d, a.getString(R.string.home_tasks));
    }

    private static View tasksWidget(final MainActivity a, final Data d,
                                    String title) {
        if (d.open.isEmpty()) {
            return null;
        }
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, title,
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
        block.addView(card);
        return block;
    }

    private static View cashWidget(final MainActivity a, final Data d) {
        if (!Prefs.cashEnabled(a)) {
            return null;
        }
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, a.getString(R.string.cash_title), null, null));
        block.addView(cashCard(a));
        return block;
    }

    private static View recentWidget(final MainActivity a, final Data d) {
        // Custom shows the latest entries across months; the existing presets
        // deliberately keep their month-scoped list.
        List<Tx> recent = a.db.entries("all", 0, d.custom ? null : d.monthKey, 3);
        LinearLayout block = Comp.col(a);
        block.addView(Comp.sectionHeader(a, a.getString(R.string.home_recent),
                recent.isEmpty() ? null : a.getString(R.string.home_all),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (d.custom) {
                            // The list above is all-time, so “Alle” must not
                            // drop older entries by opening the current month.
                            a.recordsFilter = 0;
                            a.recordsAllTime = true;
                            a.recordsMonthOffset = 0;
                            a.recordsQuery = "";
                        }
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));
        if (recent.isEmpty()) {
            if (d.custom) {
                // A compact reassurance, not a full hero empty state.
                LinearLayout empty = Comp.card(a);
                empty.setPadding(Theme.dp(a, 18), Theme.dp(a, 16),
                        Theme.dp(a, 18), Theme.dp(a, 16));
                empty.addView(Comp.muted(a, a.getString(R.string.home_no_activity), 12));
                TextView hint = Comp.muted(a,
                        a.getString(R.string.home_recent_empty_hint), 11);
                hint.setPadding(0, Theme.dp(a, 4), 0, 0);
                empty.addView(hint);
                block.addView(empty);
            } else {
                block.addView(Comp.empty(a, "\u2014",
                        a.getString(R.string.home_no_activity),
                        a.getString(R.string.home_no_activity), null, null));
            }
        } else {
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2),
                    Theme.dp(a, 16), Theme.dp(a, 2));
            for (int i = 0; i < recent.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(TxPage.row(a, recent.get(i), true));
            }
            block.addView(card);
        }
        return block;
    }

    private static View.OnClickListener explainListener(final MainActivity a, final Data d) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dlg.message(a, a.getString(R.string.home_explain_title),
                        a.getString(R.string.home_explain_body,
                                Money.format(d.available), Money.format(d.reservedFixed),
                                Money.format(d.totalBudget), Money.format(d.directSpent),
                                Money.format(d.free), Money.format(d.totalAvailable),
                                Money.format(d.perDay)));
            }
        };
    }

    // ------------------------------------------------------------- chrome

    private static void addHeader(final MainActivity a, LinearLayout col, Data d) {
        TextView greeting = Comp.display(a, greeting(a), 27, Theme.text);
        col.addView(greeting);
        TextView month = Comp.muted(a, MonthEngine.label(a) + " \u00B7 "
                + Text.daysLeft(a, d.days), 11);
        month.setPadding(0, Theme.dp(a, 7), 0, 0);
        col.addView(month);
    }

    private static View wrap(final MainActivity a, LinearLayout col) {
        ScrollView scroll = Comp.page(a, col);
        col.setPadding(Theme.dp(a, 24), Theme.dp(a, 28), Theme.dp(a, 24), Theme.dp(a, 132));

        // One action, anchored above the navigation bar so it stays in reach.
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(Theme.bg);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bottom = Comp.col(a);
        bottom.addView(Comp.divider(a), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1))));

        LinearLayout bar = Comp.col(a);
        bar.setBackgroundColor(Theme.bg);
        bar.setPadding(Theme.dp(a, 24), Theme.dp(a, 10), Theme.dp(a, 24), Theme.dp(a, 14));
        bar.addView(Comp.primary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.entry(a, 0, null);
                    }
                }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bottom.addView(bar);

        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bottomParams.gravity = Gravity.BOTTOM;
        root.addView(bottom, bottomParams);

        Comp.fadeIn(col);
        return root;
    }

    // ------------------------------------------------------------------ cards

    /** Compact first-run prompt; the old empty plate dominated the dashboard. */
    private static View emptyPools(final MainActivity a) {
        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 20), Theme.dp(a, 18), Theme.dp(a, 20), Theme.dp(a, 18));
        TextView title = Comp.text(a, a.getString(R.string.home_no_pools_title),
                15, Theme.text, true);
        card.addView(title);
        TextView hint = Comp.muted(a, a.getString(R.string.home_no_pools_hint), 12);
        hint.setLineSpacing(Theme.dp(a, 3), 1f);
        hint.setPadding(0, Theme.dp(a, 6), 0, 0);
        card.addView(hint);
        TextView action = Comp.secondary(a, a.getString(R.string.pool_new_title),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.pool(a, null);
                    }
                });
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.topMargin = Theme.dp(a, 16);
        card.addView(action, actionParams);
        return card;
    }

    private static View poolCard(final MainActivity a, final Pool pool) {
        LinearLayout card = Comp.col(a);
        card.setPadding(Theme.dp(a, 18), Theme.dp(a, 16), Theme.dp(a, 18), Theme.dp(a, 16));
        int base = Marks.poolColor(pool);
        int color = Theme.usageColor(pool.balance, pool.budget, base);

        LinearLayout top = Comp.row(a);
        // A ledger mark, not a second icon or another monogram.
        View mark = new View(a);
        mark.setBackgroundColor(base);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 3), Theme.dp(a, 38));
        markParams.rightMargin = Theme.dp(a, 14);
        top.addView(mark, markParams);

        LinearLayout titleBox = Comp.col(a);
        TextView name = Comp.text(a, pool.name, 15, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBox.addView(name);
        TextView spent = Comp.muted(a, a.getString(R.string.pool_spent_line,
                Money.format(Theme.spent(pool.balance, pool.budget)),
                Money.format(pool.budget)), 11.5f);
        spent.setPadding(0, Theme.dp(a, 4), 0, 0);
        titleBox.addView(spent);
        top.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = Comp.col(a);
        right.setGravity(Gravity.END);
        TextView left = Comp.money(a, Money.format(pool.balance), 16.5f,
                pool.balance < 0 ? Theme.danger : Theme.text, true);
        left.setGravity(Gravity.END);
        right.addView(left);
        TextView remaining = Comp.muted(a, a.getString(R.string.pool_remaining_label), 10.5f);
        remaining.setGravity(Gravity.END);
        remaining.setPadding(0, Theme.dp(a, 4), 0, 0);
        right.addView(remaining);
        top.addView(right);
        card.addView(top);

        LinearLayout barRow = Comp.row(a);
        barRow.setPadding(0, Theme.dp(a, 14), 0, 0);
        View bar = Comp.progress(a, pool.balance, pool.budget, color, 2);
        barRow.addView(bar, new LinearLayout.LayoutParams(
                0, Theme.dp(a, 2), 1f));
        String label = pool.balance < 0
                ? a.getString(R.string.status_over)
                : Theme.percent(pool.balance, pool.budget) + " %";
        TextView percent = Comp.muted(a, label, 10);
        percent.setLetterSpacing(0.05f);
        LinearLayout.LayoutParams percentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        percentParams.leftMargin = Theme.dp(a, 12);
        barRow.addView(percent, percentParams);
        card.addView(barRow);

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

    private static View cashCard(final MainActivity a) {
        final long cash = a.db.cashBalance();
        LinearLayout card = Comp.card(a);

        LinearLayout head = Comp.row(a);
        head.addView(Comp.iconBadge(a, Money.symbol(Money.code()), Theme.action, 44, 18, 14));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 44), Theme.dp(a, 44));
        iconParams.rightMargin = Theme.dp(a, 12);
        head.getChildAt(head.getChildCount() - 1).setLayoutParams(iconParams);

        LinearLayout titleBox = Comp.col(a);
        titleBox.addView(Comp.text(a, a.getString(R.string.cash_title), 15, Theme.text, true));
        TextView hint = Comp.muted(a, cash == 0
                ? a.getString(R.string.status_empty) : a.getString(R.string.cash_hint), 11);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Theme.dp(a, 4), 0, 0);
        titleBox.addView(hint);
        head.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = Comp.money(a, Money.format(cash), 20,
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

    private static View taskRow(final MainActivity a, final FixedCost f) {
        final boolean[] busy = {false};
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));

        final TextView circle = Comp.text(a, "", 12, Theme.muted, true);
        circle.setGravity(Gravity.CENTER);
        circle.setContentDescription(a.getString(R.string.fixed_mark_paid));
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(a, Theme.RADIUS_CHIP));
        shape.setColor(android.graphics.Color.TRANSPARENT);
        shape.setStroke(Theme.dp(a, 1), Theme.faint);
        circle.setBackground(shape);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 28), Theme.dp(a, 28));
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
}
