package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Monthly history with search, filters and an interactive pool donut. */
public class TxPage {

    static String filterKey(int index) {
        switch (index) {
            case 1:
                return "expense";
            case 2:
                return "income";
            case 3:
                return "transfer";
            case 4:
                return "cash";
            default:
                return "all";
        }
    }

    private static String dayKey(long ts) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new java.util.Date(ts));
    }

    private static long net(Tx tx) {
        // Cash and cash children are visible in the cash filter but never count
        // in the day total. Transfers are neutral as well.
        if ("income".equals(tx.type)) {
            return tx.amount;
        }
        if ("expense".equals(tx.type) || "saving".equals(tx.type)) {
            return -tx.amount;
        }
        return 0;
    }

    static View row(final MainActivity a, final Tx tx, boolean withDate) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));

        Category cat = tx.categoryId > 0 ? a.db.category(tx.categoryId) : null;
        int color = cat != null ? Marks.categoryColor(cat) : Marks.typeColor(tx.type);
        // A single ledger dot replaces the old icon tile; the meta line carries
        // the type in words, so the row reads like a statement, not an app tile.
        View dot = Comp.dot(a, color, 7);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 7), Theme.dp(a, 7));
        dotParams.rightMargin = Theme.dp(a, 15);
        row.addView(dot, dotParams);

        boolean transfer = "transfer".equals(tx.type);
        String route = "";
        if (transfer) {
            route = Text.poolName(a, tx.poolId) + " \u2192 " + Text.poolName(a, tx.dstPoolId);
        }
        String title = tx.note.trim();
        if (title.isEmpty() && cat != null) {
            title = cat.displayName(a);
        }
        if (title.isEmpty() && !transfer && tx.poolId > 0) {
            // Without a note or category, the pool is the most useful context.
            title = Text.poolName(a, tx.poolId);
        }
        if (title.isEmpty()) {
            title = transfer ? route : Text.typeLabel(a, tx.type);
        }

        LinearLayout left = Comp.col(a);
        TextView name = Comp.text(a, title, 14.5f, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        left.addView(name);

        StringBuilder meta = new StringBuilder();
        if (transfer) {
            meta.append(title.equals(route) ? Text.typeLabel(a, tx.type) : route);
        } else if (tx.poolId > 0) {
            String poolName = Text.poolName(a, tx.poolId);
            meta.append(title.equals(poolName) ? Text.typeLabel(a, tx.type) : poolName);
        } else if ("expense".equals(tx.type) || "saving".equals(tx.type)) {
            meta.append(a.getString(R.string.records_no_pool));
        } else if (!"cash_in".equals(tx.type) && !"cash_out".equals(tx.type)) {
            String typeLabel = Text.typeLabel(a, tx.type);
            if (!title.equals(typeLabel)) {
                meta.append(typeLabel);
            }
        } else {
            meta.append(a.getString(R.string.cash_title));
        }
        if (cat != null && !title.equals(cat.displayName(a))) {
            if (meta.length() > 0) {
                meta.append(" \u00B7 ");
            }
            meta.append(cat.displayName(a));
        }
        if (withDate) {
            if (meta.length() > 0) {
                meta.append(" \u00B7 ");
            }
            meta.append(Text.date(a, tx.ts));
        }
        if (meta.length() > 0) {
            meta.append(" \u00B7 ");
        }
        meta.append(Text.time(a, tx.ts));
        TextView sub = Comp.muted(a, meta.toString(), 11.5f);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        sub.setPadding(0, Theme.dp(a, 4), 0, 0);
        left.addView(sub);
        row.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String amount;
        int amountColor = Theme.text;
        if (Text.incoming(tx.type)) {
            amount = "+" + Money.format(tx.amount);
            amountColor = Theme.good;
        } else if ("transfer".equals(tx.type)) {
            amount = Money.format(tx.amount);
            amountColor = Theme.muted;
        } else {
            amount = "-" + Money.format(tx.amount);
        }
        TextView value = Comp.money(a, amount, 14.5f, amountColor, true);
        value.setGravity(Gravity.END);
        value.setPadding(Theme.dp(a, 10), 0, 0, 0);
        row.addView(value);

        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Tx target = tx.parentId > 0 ? a.db.entry(tx.parentId) : tx;
                if (target != null) {
                    Sheets.entryDetail(a, target);
                }
            }
        });
        Comp.press(row);
        return row;
    }

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);

        LinearLayout head = Comp.row(a);
        head.addView(Comp.title(a, a.getString(R.string.records_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Comp.link(a, a.getString(a.recordsAllTime
                        ? R.string.this_month : R.string.all_time), Theme.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsAllTime = !a.recordsAllTime;
                        a.recordsMonthOffset = 0;
                        a.render();
                    }
                }));
        col.addView(head);

        if (!a.recordsAllTime) {
            LinearLayout monthBar = Comp.row(a);
            monthBar.setPadding(0, Theme.dp(a, 4), 0, Theme.dp(a, 4));
            LinearLayout.LayoutParams monthParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            monthParams.topMargin = Theme.dp(a, 18);
            TextView previous = Comp.link(a, "\u2039", Theme.text, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    a.recordsMonthOffset--;
                    a.render();
                }
            });
            previous.setContentDescription(a.getString(R.string.records_month_previous));
            monthBar.addView(previous);
            TextView label = Comp.display(a,
                    MonthEngine.labelForOffset(a, a.recordsMonthOffset), 16, Theme.text);
            label.setGravity(Gravity.CENTER);
            monthBar.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final boolean canForward = a.recordsMonthOffset < 0;
            TextView next = Comp.link(a, "\u203A",
                    canForward ? Theme.text : Theme.faint, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (canForward) {
                                a.recordsMonthOffset++;
                                a.render();
                            }
                        }
                    });
            next.setContentDescription(a.getString(R.string.records_month_next));
            next.setEnabled(canForward);
            monthBar.addView(next);
            col.addView(monthBar, monthParams);
        }

        final String monthKey = a.recordsAllTime ? null
                : MonthEngine.keyForOffset(a, a.recordsMonthOffset);

        // ---------------------------------------------------------- summary
        long incomeValue = a.db.monthIncome(a, monthKey);
        long expenseValue = a.db.sumFor("expense", monthKey);
        long balance = incomeValue - expenseValue;
        LinearLayout summary = Comp.card(a);
        summary.setPadding(Theme.dp(a, 16), Theme.dp(a, 6),
                Theme.dp(a, 16), Theme.dp(a, 6));
        LinearLayout stats = Comp.row(a);
        stats.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));
        stats.addView(Comp.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(incomeValue), Theme.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.records_filter_expenses),
                        Money.format(expenseValue), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.records_balance),
                        Money.format(balance),
                        balance < 0 ? Theme.danger : Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 18);
        col.addView(summary, summaryParams);

        // ----------------------------------------------------------- search
        final EditText search = Comp.field(a, a.recordsQuery,
                a.getString(R.string.records_search_hint),
                android.text.InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        // Keep the live input in the page state so tapping a filter or opening
        // an entry cannot silently discard the typed query.
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                a.recordsQuery = s.toString().trim();
            }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                a.recordsQuery = v.getText().toString().trim();
                a.render();
                return true;
            }
        });
        LinearLayout searchRow = Comp.row(a);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        searchRow.setPadding(0, Theme.dp(a, 16), 0, 0);
        searchRow.addView(search, searchParams);
        TextView submit = Comp.link(a, a.getString(R.string.records_search_action),
                Theme.action, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsQuery = search.getText().toString().trim();
                        a.render();
                    }
                });
        submit.setPadding(Theme.dp(a, 10), Theme.dp(a, 6), Theme.dp(a, 4), Theme.dp(a, 6));
        searchRow.addView(submit);
        if (!a.recordsQuery.isEmpty()) {
            TextView clear = Comp.link(a, a.getString(R.string.action_clear), Theme.action,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsQuery = "";
                            a.render();
                        }
                    });
            clear.setPadding(Theme.dp(a, 12), Theme.dp(a, 6), Theme.dp(a, 4), Theme.dp(a, 6));
            searchRow.addView(clear);
        }
        col.addView(searchRow);

        // ---------------------------------------------------------- filters
        boolean cashOn = Prefs.cashEnabled(a);
        if (!cashOn && a.recordsFilter == 4) {
            a.recordsFilter = 0;
        }
        String[] filters = cashOn
                ? new String[]{
                        a.getString(R.string.records_filter_all),
                        a.getString(R.string.records_filter_expenses),
                        a.getString(R.string.records_filter_income),
                        a.getString(R.string.records_filter_transfer),
                        a.getString(R.string.records_filter_cash)}
                : new String[]{
                        a.getString(R.string.records_filter_all),
                        a.getString(R.string.records_filter_expenses),
                        a.getString(R.string.records_filter_income),
                        a.getString(R.string.records_filter_transfer)};
        // Three per row: every pill stays fully visible, no hard cut at the edge.
        LinearLayout filterGrid = Comp.col(a);
        filterGrid.setPadding(0, Theme.dp(a, 12), 0, 0);
        LinearLayout filterRow = null;
        for (int i = 0; i < filters.length; i++) {
            final int index = i;
            if (i % 3 == 0) {
                filterRow = Comp.row(a);
                if (i > 0) {
                    filterRow.setPadding(0, Theme.dp(a, 8), 0, 0);
                }
                filterGrid.addView(filterRow);
            }
            TextView chip = Comp.chip(a, filters[i], a.recordsFilter == i,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsFilter = index;
                            a.render();
                        }
                    });
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            chipParams.leftMargin = i % 3 == 0 ? 0 : Theme.dp(a, 4);
            chipParams.rightMargin = i % 3 == 2 ? 0 : Theme.dp(a, 4);
            filterRow.addView(chip, chipParams);
        }
        col.addView(filterGrid);

        // --------------------------------------------------------- analysis
        long spentTotal = a.db.sumFor("expense", monthKey);
        Map<Long, Long> byPool = a.db.expensesByPool(monthKey);
        col.addView(Comp.sectionHeader(a, a.getString(R.string.records_analysis),
                a.getString(a.recordsAnalysisOpen
                        ? R.string.action_hide : R.string.action_show),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsAnalysisOpen = !a.recordsAnalysisOpen;
                        a.render();
                    }
                }));
        if (a.recordsAnalysisOpen) {
            if (spentTotal <= 0 || byPool.isEmpty()) {
                col.addView(Comp.empty(a, "\u2014",
                        a.getString(R.string.records_analysis),
                        a.getString(R.string.records_analysis_desc), null, null));
            } else {
                col.addView(donutCard(a, byPool, spentTotal));
            }
        }

        // ---------------------------------------------------------- entries
        col.addView(Comp.sectionHeader(a, a.getString(R.string.records_list_title),
                null, null));
        List<Tx> entries = a.db.entries(filterKey(a.recordsFilter), 0,
                monthKey, 0, a.recordsQuery);
        if (entries.isEmpty()) {
            col.addView(Comp.empty(a, "\u2014",
                    a.getString(R.string.records_empty),
                    a.getString(R.string.records_empty_hint),
                    a.getString(R.string.action_add_entry), new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.entry(a, 0, null);
                        }
                    }));
        } else {
            int position = 0;
            while (position < entries.size()) {
                String day = dayKey(entries.get(position).ts);
                List<Tx> group = new ArrayList<Tx>();
                long sum = 0;
                while (position < entries.size() && dayKey(entries.get(position).ts).equals(day)) {
                    Tx tx = entries.get(position);
                    group.add(tx);
                    sum += net(tx);
                    position++;
                }
                LinearLayout dayHeader = Comp.row(a);
                dayHeader.setPadding(0, Theme.dp(a, 20), 0, Theme.dp(a, 8));
                dayHeader.addView(Comp.section(a, Text.dayLabel(a, group.get(0).ts)),
                        new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (sum != 0) {
                    dayHeader.addView(Comp.money(a,
                            (sum > 0 ? "+" : "-") + Money.format(Math.abs(sum)),
                            11, sum > 0 ? Theme.good : Theme.muted, true));
                }
                col.addView(dayHeader);

                LinearLayout card = Comp.card(a);
                card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2),
                        Theme.dp(a, 16), Theme.dp(a, 2));
                for (int i = 0; i < group.size(); i++) {
                    if (i > 0) {
                        card.addView(Comp.divider(a));
                    }
                    card.addView(row(a, group.get(i), false));
                }
                col.addView(card);
            }
        }

        ScrollView scroll = Comp.page(a, col);
        Comp.fadeIn(col);
        return scroll;
    }

    // ---------------------------------------------------------------- donut

    private static View donutCard(MainActivity a, Map<Long, Long> byPool, long total) {
        LinearLayout card = Comp.card(a);

        List<Long> values = new ArrayList<Long>();
        List<String> names = new ArrayList<String>();
        List<Integer> colors = new ArrayList<Integer>();
        for (Map.Entry<Long, Long> entry : byPool.entrySet()) {
            values.add(entry.getValue());
            if (entry.getKey() > 0) {
                Pool pool = a.db.pool(entry.getKey());
                names.add(pool == null ? a.getString(R.string.records_no_pool) : pool.name);
                colors.add(pool == null ? Theme.faint : Marks.poolColor(pool));
            } else {
                names.add(a.getString(R.string.records_no_pool));
                colors.add(Theme.faint);
            }
        }
        long[] data = new long[values.size()];
        int[] palette = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            data[i] = values.get(i);
            palette[i] = colors.get(i);
        }

        FrameLayout chart = new FrameLayout(a);
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 196));
        card.addView(chart, chartParams);

        final DonutView donut = new DonutView(a);
        FrameLayout.LayoutParams donutParams = new FrameLayout.LayoutParams(
                Theme.dp(a, 196), Theme.dp(a, 196));
        donutParams.gravity = Gravity.CENTER_HORIZONTAL;
        chart.addView(donut, donutParams);
        donut.setData(data, palette);

        LinearLayout center = Comp.col(a);
        center.setGravity(Gravity.CENTER);
        TextView amount = Comp.display(a, Money.format(total), 22, Theme.text);
        amount.setGravity(Gravity.CENTER);
        center.addView(amount);
        TextView caption = Comp.text(a, a.getString(R.string.records_filter_expenses),
                10.5f, Theme.muted, false);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, Theme.dp(a, 3), 0, 0);
        center.addView(caption);
        FrameLayout.LayoutParams centerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        centerParams.gravity = Gravity.CENTER;
        chart.addView(center, centerParams);

        final LinearLayout[] legendRows = new LinearLayout[names.size()];
        for (int i = 0; i < names.size(); i++) {
            final int index = i;
            LinearLayout legend = Comp.row(a);
            legend.setMinimumHeight(Theme.dp(a, 48));
            legend.setPadding(Theme.dp(a, 8), Theme.dp(a, 8), Theme.dp(a, 8), Theme.dp(a, 8));
            legend.setBackground(Comp.shape(a, android.graphics.Color.TRANSPARENT,
                    Theme.RADIUS_CHIP, null));
            legend.addView(Comp.dot(a, palette[i], 8));
            TextView name = Comp.text(a, names.get(i), 13, Theme.text, false);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.leftMargin = Theme.dp(a, 10);
            legend.addView(name, nameParams);
            long pct = total > 0 ? data[i] * 100L / total : 0;
            TextView share = Comp.muted(a, pct + " %", 11);
            share.setPadding(Theme.dp(a, 8), 0, Theme.dp(a, 10), 0);
            legend.addView(share);
            legend.addView(Comp.money(a, Money.format(data[i]), 13, Theme.text, true));
            final int tint = palette[i];
            legend.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    donut.setSelected(index);
                    for (int k = 0; k < legendRows.length; k++) {
                        legendRows[k].setBackground(Comp.shape(a,
                                k == index ? Theme.alpha(tint, 0.12f)
                                        : android.graphics.Color.TRANSPARENT,
                                Theme.RADIUS_CHIP, null));
                    }
                }
            });
            Comp.press(legend);
            legendRows[i] = legend;
            card.addView(legend);
        }
        return card;
    }
}
