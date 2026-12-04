package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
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
        addTasks(a, col, d);
        addCash(a, col);
        addRecent(a, col, d);
        return Comp.page(a, col);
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
        final long fixedTotal;
        final long directSpent;
        final long free;
        final long totalAvailable;
        final long perDay;
        final int days;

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
            long reserved = 0;
            long allFixed = 0;
            for (FixedCost f : fixed) {
                allFixed += f.amount;
                if (f.poolId <= 0) {
                    reserved += f.amount;
                }
                if (f.amount > 0 && !monthKey.equals(f.paidMonth)) {
                    open.add(f);
                }
            }
            reservedFixed = reserved;
            fixedTotal = allFixed;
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
        top.setPadding(0, Theme.dp(a, 6), 0, 0);
        TextView wordmark = Comp.display(a, "budgetpools", 18, Theme.text);
        top.addView(wordmark);
        View dot = new View(a);
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        shape.setColor(Theme.action);
        dot.setBackground(shape);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 5), Theme.dp(a, 5));
        dotParams.leftMargin = Theme.dp(a, 4);
        dotParams.gravity = Gravity.BOTTOM;
        dotParams.bottomMargin = Theme.dp(a, 5);
        top.addView(dot, dotParams);
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView month = Comp.text(a, MonthEngine.label(a), Theme.T_META, Theme.muted, false);
        top.addView(month);
        col.addView(top);

        TextView hello = Comp.title(a, greeting(a));
        hello.setPadding(0, Theme.dp(a, 12), 0, 0);
        col.addView(hello);
    }

    private static void addHero(final MainActivity a, LinearLayout col, final Data d) {
        final LinearLayout hero = Comp.heroCard(a);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 18);

        View.OnClickListener explain = new View.OnClickListener() {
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

        LinearLayout labelRow = Comp.row(a);
        TextView kicker = Comp.text(a, a.getString(d.days == 1
                        ? R.string.home_today_left : R.string.home_per_day).toUpperCase(
                        java.util.Locale.GERMANY),
                10.5f, Theme.muted, true);
        kicker.setLetterSpacing(0.09f);
        labelRow.addView(kicker, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        labelRow.addView(Comp.link(a, a.getString(R.string.home_calc),
                Theme.action, explain));
        hero.addView(labelRow);

        TextView big = Comp.display(a, Money.format(d.perDay), Theme.T_FIGURE, Theme.text);
        big.setPadding(0, Theme.dp(a, 2), 0, 0);
        Comp.oneLine(big, 24, Theme.T_FIGURE);
        hero.addView(big);

        TextView sub = Comp.text(a, d.totalAvailable > 0
                ? a.getString(R.string.home_available_line, Money.format(d.totalAvailable))
                : a.getString(R.string.home_no_income), Theme.T_META, Theme.muted, false);
        sub.setPadding(0, Theme.dp(a, 5), 0, 0);
        hero.addView(sub);

        View rule = Comp.rule(a, Theme.lineSoft);
        LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(a, 1)));
        ruleParams.topMargin = Theme.dp(a, 16);
        ruleParams.bottomMargin = Theme.dp(a, 14);
        hero.addView(rule, ruleParams);

        hero.addView(Comp.statStrip(a,
                new String[]{
                        a.getString(R.string.records_filter_income),
                        a.getString(R.string.fixed_title),
                        a.getString(R.string.home_free)
                },
                new String[]{
                        Money.format(d.available),
                        Money.format(d.fixedTotal),
                        Money.format(d.free)
                },
                new int[]{
                        Theme.good,
                        Theme.text,
                        d.free < 0 ? Theme.danger : Theme.text
                }));

        TextView meta = Comp.text(a, Text.daysLeft(a, d.days) + "  ·  "
                + a.getString(R.string.home_total_line, Money.format(d.totalBudget)),
                11, Theme.faint, false);
        meta.setPadding(0, Theme.dp(a, 14), 0, 0);
        hero.addView(meta);

        hero.setClickable(true);
        hero.setOnClickListener(explain);
        Comp.press(hero);
        col.addView(hero, params);
    }

    // -------------------------------------------------------------- quick book

    /** The three pools this person actually uses, one tap from a booking. */
    private static void addQuickBook(final MainActivity a, LinearLayout col, Data d) {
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
            // A fresh install has nothing to book yet. Give both paths a
            // visible, quiet home instead of an empty section label.
            LinearLayout empty = Comp.card(a);
            empty.addView(Comp.text(a, a.getString(R.string.home_no_pools_title),
                    Theme.T_BODY, Theme.text, true));
            TextView hint = Comp.muted(a, a.getString(R.string.home_no_pools_hint), 11.5f);
            hint.setPadding(0, Theme.dp(a, 4), 0, 0);
            empty.addView(hint);
            LinearLayout actions = Comp.row(a);
            actions.setPadding(0, Theme.dp(a, 12), 0, 0);
            TextView firstEntry = Comp.secondary(a, a.getString(R.string.action_add_entry),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.entry(a, 0, null);
                        }
                    });
            LinearLayout.LayoutParams entryParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            entryParams.rightMargin = Theme.dp(a, 8);
            actions.addView(firstEntry, entryParams);
            actions.addView(Comp.secondary(a, a.getString(R.string.pool_new_title),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.pool(a, null);
                        }
                    }), new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            empty.addView(actions);
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyParams.topMargin = Theme.dp(a, 16);
            col.addView(empty, emptyParams);
            return;
        }
        LinearLayout quickHead = Comp.row(a);
        quickHead.setPadding(0, Theme.dp(a, 16), 0, Theme.dp(a, 2));
        TextView quickLabel = Comp.text(a, a.getString(R.string.home_quick),
                Theme.T_META, Theme.faint, false);
        quickHead.addView(quickLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        // The general entry lives in the page instead of a dock that covers
        // the last section. One tap from the first screen, no overlay.
        quickHead.addView(Comp.link(a, a.getString(R.string.action_add_entry),
                Theme.action, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.entry(a, 0, null);
                    }
                }));
        col.addView(quickHead);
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
            params.rightMargin = Theme.dp(a, 8);
            chips.addView(chip, params);
        }
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(chips);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 4);
        col.addView(scroll, params);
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
        LinearLayout card = Comp.listCard(a);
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
        shape.setCornerRadius(Theme.dp(a, 9));
        shape.setColor(android.graphics.Color.TRANSPARENT);
        shape.setStroke(Theme.dp(a, 1), Theme.alpha(Theme.faint, 0.85f));
        circle.setBackground(shape);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 28), Theme.dp(a, 28));
        circleParams.rightMargin = Theme.dp(a, 12);
        row.addView(circle, circleParams);

        LinearLayout text = Comp.col(a);
        text.addView(Comp.text(a, f.name, Theme.T_BODY, Theme.text, false));
        if (f.poolId > 0) {
            TextView sub = Comp.muted(a, Text.poolName(a, f.poolId), 11.5f);
            sub.setPadding(0, Theme.dp(a, 4), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Comp.money(a, Money.format(f.amount), 14, Theme.text, false));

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

    private static void addCash(final MainActivity a, LinearLayout col) {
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
                ? a.getString(R.string.cash_empty) : a.getString(R.string.cash_hint), 11.5f);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Theme.dp(a, 4), 0, 0);
        titleBox.addView(hint);
        head.addView(titleBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView value = Comp.money(a, Money.format(cash), 19,
                cash == 0 ? Theme.muted : Theme.text, false);
        value.setGravity(Gravity.END);
        head.addView(value);
        card.addView(head);

        LinearLayout actions = Comp.row(a);
        actions.setPadding(0, Theme.dp(a, 12), 0, 0);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        left.rightMargin = Theme.dp(a, 8);
        TextView in = Comp.secondary(a, a.getString(R.string.cash_in_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_in");
                    }
                });
        in.setContentDescription(a.getString(R.string.a11y_cash_in));
        actions.addView(in, left);
        TextView out = Comp.secondary(a, a.getString(R.string.cash_out_action),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.cash(a, "cash_out");
                    }
                });
        out.setContentDescription(a.getString(R.string.a11y_cash_out));
        actions.addView(out, new LinearLayout.LayoutParams(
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
            TextView hint = Comp.muted(a, a.getString(R.string.home_recent_empty_hint), 11.5f);
            hint.setPadding(0, Theme.dp(a, 5), 0, 0);
            empty.addView(hint);
            col.addView(empty);
            return;
        }

        LinearLayout card = Comp.listCard(a);
        for (int i = 0; i < recent.size(); i++) {
            if (i > 0) {
                card.addView(Comp.divider(a));
            }
            card.addView(TxPage.row(a, recent.get(i), true));
        }
        col.addView(card);
    }

}
