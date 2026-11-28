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

/** Start screen built from the widgets the user enabled. */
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
        return name.isEmpty() ? base : a.getString(R.string.greeting_with_name, base, name);
    }

    static List<String> widgetKeys(MainActivity a) {
        List<String> keys = new ArrayList<String>();
        for (String part : Prefs.startWidgets(a).split(",")) {
            String key = part.trim();
            if (key.isEmpty() || keys.contains(key)) {
                continue;
            }
            if ("cash".equals(key) && !Prefs.cashEnabled(a)) {
                continue;
            }
            keys.add(key);
        }
        return keys;
    }

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 24), Ui.dp(a, 20), Ui.dp(a, 32));

        col.addView(Ui.heading(a, greeting(a), 25));
        String monthText = MonthEngine.label(a) + " · "
                + a.getString(R.string.days_left, MonthEngine.remainingDays(a));
        TextView monthLine = Ui.muted(a, monthText, 12);
        monthLine.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 16));
        col.addView(monthLine);

        // ---------------------------------------------------------- data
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
        long available = bookedIncome > 0 ? bookedIncome : plannedIncome;

        List<FixedCost> fixed = a.db.fixedCosts();
        boolean globalAuto = Prefs.autoFixed(a);
        long fixedTotal = 0;
        long reservedFixed = 0;
        List<FixedCost> open = new ArrayList<FixedCost>();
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
        final long free = available - reservedFixed - totalBudget;
        final boolean cashOn = Prefs.cashEnabled(a);

        if (!Prefs.hintHome(a)) {
            LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            helpParams.bottomMargin = Ui.dp(a, 12);
            col.addView(helpCard(a), helpParams);
        }

        String context = contextLine(a, pools, open);
        if (!context.isEmpty()) {
            TextView line = Ui.muted(a, context, 13);
            line.setPadding(0, 0, 0, Ui.dp(a, 14));
            col.addView(line);
        }

        for (String key : widgetKeys(a)) {
            View widget = null;
            if ("overview".equals(key)) {
                widget = overview(a, available, fixedTotal, free, totalBalance, pools, totalBudget);
            } else if ("actions".equals(key)) {
                widget = actions(a);
            } else if ("pools".equals(key)) {
                widget = pools(a, pools);
            } else if ("tasks".equals(key)) {
                if (!open.isEmpty()) {
                    widget = tasks(a, open);
                }
            } else if ("cash".equals(key) && cashOn) {
                widget = cash(a);
            } else if ("activity".equals(key)) {
                widget = activity(a);
            }
            if (widget != null) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                params.bottomMargin = Ui.dp(a, 12);
                col.addView(widget, params);
            }
        }

        if (widgetKeys(a).isEmpty()) {
            LinearLayout empty = Ui.card(a);
            empty.addView(Ui.text(a, a.getString(R.string.widgets_empty), 13, Ui.pal.muted, false));
            TextView choose = Ui.buttonSecondary(a, a.getString(R.string.settings_custom_home),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.openSettingsPage(SettingsScreen.PAGE_WIDGETS);
                        }
                    });
            LinearLayout.LayoutParams chooseParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chooseParams.topMargin = Ui.dp(a, 12);
            empty.addView(choose, chooseParams);
            col.addView(empty);
        }

        scroll.addView(col);
        if (a.homeIntro) {
            a.homeIntro = false;
            Motion.stagger(col);
        }
        return scroll;
    }

    private static String contextLine(MainActivity a, List<Pool> pools, List<FixedCost> open) {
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
        if (tightest != null && tightest.balance >= 0
                && tightest.balance * 100.0d / tightest.budget <= 30.0d) {
            return a.getString(R.string.home_context_low, tightest.name,
                    Money.format(tightest.balance));
        }
        if (!open.isEmpty()) {
            return a.getString(R.string.home_context_open, open.size(),
                    Money.format(sum(open)));
        }
        return pools.isEmpty() ? "" : a.getString(R.string.home_context_ok);
    }

    private static long sum(List<FixedCost> costs) {
        long total = 0;
        for (FixedCost f : costs) {
            total += f.amount;
        }
        return total;
    }

    // ------------------------------------------------------------- widgets

    private static View overview(final MainActivity a, long available, long fixedTotal,
                                 long free, long totalBalance, List<Pool> pools, long totalBudget) {
        long totalAvailable = totalBalance + free;
        int days = Math.max(1, MonthEngine.remainingDays(a));
        long perDay = Math.max(0, totalAvailable) / days;

        LinearLayout card = Ui.card(a);
        card.addView(Ui.sectionLabel(a, a.getString(R.string.home_per_day)));

        final TextView big = Ui.amount(a, Money.format(perDay), 32, Ui.pal.text, true);
        big.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(big);
        Motion.count(big, 0, perDay);

        TextView total = Ui.muted(a,
                a.getString(R.string.home_total_short, Money.format(totalAvailable)), 12);
        total.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(total);

        LinearLayout stats = Ui.row(a);
        stats.setPadding(0, Ui.dp(a, 16), 0, 0);
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(available), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.fixed_title),
                        Money.format(fixedTotal), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.home_free), Money.format(free),
                        free < 0 ? Ui.pal.danger : Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(stats);
        return card;
    }

    private static View actions(final MainActivity a) {
        LinearLayout row = Ui.row(a);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        left.rightMargin = Ui.dp(a, 8);
        row.addView(Ui.buttonPrimary(a, a.getString(R.string.action_expense_short),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "expense");
                    }
                }), left);
        row.addView(Ui.buttonSecondary(a, a.getString(R.string.action_income_short),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "income");
                    }
                }), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private static View pools(final MainActivity a, List<Pool> pools) {
        LinearLayout block = Ui.column(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_categories)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.link(a, a.getString(R.string.home_new_pool), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.pool(a, null);
                    }
                }));
        block.addView(head);

        if (pools.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_pools), 13);
            empty.setPadding(0, Ui.dp(a, 10), 0, 0);
            block.addView(empty);
            return block;
        }
        for (Pool p : pools) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Ui.dp(a, 8);
            block.addView(PoolCard.build(a, p), params);
        }
        return block;
    }

    private static View tasks(final MainActivity a, final List<FixedCost> open) {
        LinearLayout card = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, a.getString(R.string.open_items), 15, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.link(a, a.getString(R.string.action_pay_all), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        FixedScreen.payAllOpen(a);
                    }
                }));
        card.addView(head);

        for (final FixedCost f : open) {
            LinearLayout row = Ui.row(a);
            row.setPadding(0, Ui.dp(a, 6), 0, 0);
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
            card.addView(row);
        }
        return card;
    }

    private static View cash(final MainActivity a) {
        LinearLayout card = Ui.card(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, a.getString(R.string.cash_title), 15, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.amount(a, Money.format(a.db.cashBalance()), 18, Ui.pal.text, true));
        card.addView(head);

        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 12), 0, 0);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        left.rightMargin = Ui.dp(a, 8);
        row.addView(Ui.buttonSecondary(a, a.getString(R.string.home_cash_in),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_in");
                    }
                }), left);
        row.addView(Ui.buttonSecondary(a, a.getString(R.string.home_cash_out),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, "cash_out");
                    }
                }), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        return card;
    }

    private static View activity(final MainActivity a) {
        LinearLayout block = Ui.column(a);
        LinearLayout head = Ui.row(a);
        head.addView(Ui.sectionLabel(a, a.getString(R.string.home_recent)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.link(a, a.getString(R.string.home_all), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.setTab(MainActivity.TAB_RECORDS);
                    }
                }));
        block.addView(head);

        List<Tx> recent = a.db.entries("all", 0, null, 5);
        if (recent.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.home_no_activity), 13);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            block.addView(empty);
            return block;
        }
        LinearLayout list = Ui.column(a);
        list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.line));
        list.setPadding(Ui.dp(a, 16), Ui.dp(a, 2), Ui.dp(a, 16), Ui.dp(a, 2));
        for (int i = 0; i < recent.size(); i++) {
            if (i > 0) {
                list.addView(Ui.hline(a));
            }
            list.addView(RecordsScreen.txRow(a, recent.get(i)));
        }
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listParams.topMargin = Ui.dp(a, 6);
        block.addView(list, listParams);
        return block;
    }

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
}
