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

    /**
     * The filter chips in display order. Chips, their labels, the database
     * filter and the list heading all derive from this one list, so a filter
     * cannot exist in the query layer without being reachable on screen.
     * "cash" is dropped when the cash feature is switched off.
     */
    private static final String[] FILTER_KEYS = {
            "all", "expense", "income", "transfer", "saving", "cash"};
    private static final int[] FILTER_LABELS = {
            R.string.records_filter_all, R.string.records_filter_expenses,
            R.string.records_filter_income, R.string.records_filter_transfer,
            R.string.records_filter_savings, R.string.records_filter_cash};

    static String filterKey(int index) {
        return index >= 0 && index < FILTER_KEYS.length ? FILTER_KEYS[index] : "all";
    }

    private static String dayKey(long ts) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new java.util.Date(ts));
    }

    private static long net(Tx tx) {
        // The day total must equal the rows above it, so every row that can be
        // listed counts: cash in and out move the wallet, transfers do not move
        // anything they are not already counted for.
        if ("income".equals(tx.type) || "cash_in".equals(tx.type)) {
            return tx.amount;
        }
        if ("expense".equals(tx.type) || "saving".equals(tx.type)
                || "cash_out".equals(tx.type)) {
            return -tx.amount;
        }
        return 0;
    }

    static View row(final MainActivity a, final Tx tx, boolean withDate) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));

        Category cat = tx.categoryId > 0 ? a.db.category(tx.categoryId) : null;
        // No icon tile and no colour dot: the row is a statement, and every
        // colour in the app belongs to a pool the user picked.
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
        TextView name = Comp.text(a, title, Theme.T_BODY, Theme.text, true);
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
        TextView sub = Comp.muted(a, meta.toString(), Theme.T_META);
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
        TextView value = Comp.money(a, amount, Theme.T_BODY, amountColor, true);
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

        col.addView(Comp.header(a, a.getString(R.string.records_title),
                a.getString(a.recordsAllTime ? R.string.this_month : R.string.all_time) + " \u203A",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsAllTime = !a.recordsAllTime;
                        a.recordsMonthOffset = 0;
                        a.render();
                    }
                }));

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
        // One expense query feeds both the summary and the analysis.
        long spentTotal = expenseValue;
        final Map<Long, Long> byPool = a.db.expensesByPool(monthKey);
        final boolean analysisEmpty = spentTotal <= 0 || byPool.isEmpty();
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

        // The analysis answers a question about these same figures, so its
        // switch lives in this card instead of a second empty section header.
        summary.addView(Comp.divider(a));
        LinearLayout analysisRow = Comp.row(a);
        analysisRow.setMinimumHeight(Theme.dp(a, 48));
        analysisRow.setPadding(0, Theme.dp(a, 6), 0, Theme.dp(a, 4));
        analysisRow.addView(Comp.text(a, a.getString(R.string.records_analysis), Theme.T_BODY,
                        Theme.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final View.OnClickListener toggleAnalysis = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.recordsAnalysisOpen = !a.recordsAnalysisOpen;
                a.render();
            }
        };
        analysisRow.addView(Comp.link(a, a.getString(a.recordsAnalysisOpen
                ? R.string.action_hide : R.string.action_show), Theme.action,
                toggleAnalysis));
        analysisRow.setOnClickListener(toggleAnalysis);
        analysisRow.setClickable(true);
        Comp.press(analysisRow);
        summary.addView(analysisRow);
        if (a.recordsAnalysisOpen && analysisEmpty) {
            // A second empty card right above the list's own empty state would
            // say the same thing twice, so the answer stays in this card.
            TextView note = Comp.muted(a, a.getString(R.string.records_analysis_empty), 12);
            note.setPadding(0, 0, 0, Theme.dp(a, 8));
            summary.addView(note);
        }
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 18);
        col.addView(summary, summaryParams);

        if (a.recordsAnalysisOpen) {
            LinearLayout.LayoutParams firstParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            firstParams.topMargin = Theme.dp(a, 12);
            col.addView(historyCard(a), firstParams);
            if (!analysisEmpty) {
                LinearLayout.LayoutParams donutParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                donutParams.topMargin = Theme.dp(a, 12);
                col.addView(donutCard(a, byPool, spentTotal), donutParams);
                LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                categoryParams.topMargin = Theme.dp(a, 12);
                col.addView(categoryCard(a, monthKey, spentTotal), categoryParams);
            }
        }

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
        int filterCount = cashOn ? FILTER_KEYS.length : FILTER_KEYS.length - 1;
        if (a.recordsFilter >= filterCount) {
            a.recordsFilter = 0;
        }
        String[] filters = new String[filterCount];
        for (int i = 0; i < filterCount; i++) {
            filters[i] = a.getString(FILTER_LABELS[i]);
        }
        // Two compact rows of natural-width chips. Every filter stays visible
        // without the equal-width slabs of a grid or a hidden chip behind a swipe.
        LinearLayout filterGrid = Comp.col(a);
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
            // maxLines, not setSingleLine: the latter drops the minimum height.
            chip.setMaxLines(1);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Theme.dp(a, 8);
            filterRow.addView(chip, chipParams);
        }
        LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        filterParams.topMargin = Theme.dp(a, 12);
        col.addView(filterGrid, filterParams);

        // ---------------------------------------------------------- entries
        // The heading follows the filter, so it never claims more than the list shows.
        col.addView(Comp.sectionHeader(a, a.recordsFilter == 0
                ? a.getString(R.string.records_list_title)
                : filters[a.recordsFilter], null, null));
        List<Tx> entries = a.db.entries(filterKey(a.recordsFilter), 0,
                monthKey, 0, a.recordsQuery);
        if (entries.isEmpty()) {
            if (a.recordsQuery.isEmpty()) {
                col.addView(Comp.empty(a, a.getString(R.string.records_empty),
                        a.getString(R.string.records_empty_hint),
                        a.getString(R.string.action_add_entry), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Sheets.entry(a, 0, null);
                            }
                        }));
            } else {
                // A search with no hits is not an empty period: the way out is
                // clearing the query, not creating an entry.
                col.addView(Comp.empty(a,
                        a.getString(R.string.records_empty_search, a.recordsQuery),
                        null, a.getString(R.string.action_clear), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                a.recordsQuery = "";
                                a.render();
                            }
                        }));
            }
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
        return scroll;
    }

    // -------------------------------------------------------------- history

    private static View historyCard(MainActivity a) {
        LinearLayout card = Comp.card(a);
        card.addView(Comp.section(a, a.getString(R.string.records_history)));
        HistoryChart chart = new HistoryChart(a);
        chart.setValues(a.db.monthlyExpenses(6));
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 124));
        chartParams.topMargin = Theme.dp(a, 8);
        card.addView(chart, chartParams);
        TextView hint = Comp.muted(a, a.getString(R.string.records_history_hint), 11);
        hint.setPadding(0, Theme.dp(a, 4), 0, 0);
        card.addView(hint);
        return card;
    }

    /** Where the money actually went, in plain rows under the pool donut. */
    private static View categoryCard(MainActivity a, String monthKey, long total) {
        java.util.LinkedHashMap<Long, Long> byCategory = a.db.expensesByCategory(monthKey);
        LinearLayout card = Comp.card(a);
        card.addView(Comp.section(a, a.getString(R.string.records_by_category)));
        int shown = 0;
        long rest = 0;
        int restCount = 0;
        for (Map.Entry<Long, Long> entry : byCategory.entrySet()) {
            long amount = entry.getValue();
            if (amount <= 0) {
                continue;
            }
            if (shown >= 4) {
                // Percentages are of the whole month, so the tail needs a row of
                // its own instead of silently vanishing.
                rest += amount;
                restCount++;
                continue;
            }
            if (shown > 0) {
                card.addView(Comp.divider(a));
            }
            long categoryId = entry.getKey();
            LinearLayout row = Comp.row(a);
            row.setPadding(0, Theme.dp(a, 9), 0, Theme.dp(a, 9));
            TextView name = Comp.text(a, categoryId > 0
                            ? Text.categoryName(a, categoryId)
                            : a.getString(R.string.uncategorized),
                    Theme.T_CONTROL, Theme.text, false);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            long pct = total > 0 ? amount * 100L / total : 0;
            row.addView(Comp.text(a, pct + " %", Theme.T_LABEL, Theme.muted, false));
            TextView value = Comp.money(a, Money.format(amount), Theme.T_CONTROL,
                    Theme.text, false);
            value.setPadding(Theme.dp(a, 10), 0, 0, 0);
            row.addView(value);
            card.addView(row);
            shown++;
        }
        if (restCount > 0) {
            card.addView(Comp.divider(a));
            LinearLayout row = Comp.row(a);
            row.setPadding(0, Theme.dp(a, 9), 0, Theme.dp(a, 9));
            row.addView(Comp.text(a,
                    a.getString(R.string.records_more_categories, restCount),
                    Theme.T_CONTROL, Theme.muted, false),
                    new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            long pct = total > 0 ? rest * 100L / total : 0;
            row.addView(Comp.text(a, pct + " %", Theme.T_LABEL, Theme.muted, false));
            TextView restValue = Comp.money(a, Money.format(rest), Theme.T_CONTROL,
                    Theme.muted, false);
            restValue.setPadding(Theme.dp(a, 10), 0, 0, 0);
            row.addView(restValue);
            card.addView(row);
        }
        if (shown == 0) {
            card.addView(Comp.muted(a, a.getString(R.string.records_analysis_empty), 12));
        }
        return card;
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
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 168));
        card.addView(chart, chartParams);

        final DonutView donut = new DonutView(a);
        FrameLayout.LayoutParams donutParams = new FrameLayout.LayoutParams(
                Theme.dp(a, 168), Theme.dp(a, 168));
        donutParams.gravity = Gravity.CENTER_HORIZONTAL;
        chart.addView(donut, donutParams);
        donut.setData(data, palette);

        LinearLayout center = Comp.col(a);
        center.setGravity(Gravity.CENTER);
        TextView amount = Comp.display(a, Money.format(total), Theme.T_HEADING, Theme.text);
        amount.setGravity(Gravity.CENTER);
        center.addView(amount);
        TextView caption = Comp.text(a, a.getString(R.string.records_filter_expenses),
                Theme.T_LABEL, Theme.muted, false);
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
            TextView name = Comp.text(a, names.get(i), Theme.T_META, Theme.text, false);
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
            legend.addView(Comp.money(a, Money.format(data[i]), Theme.T_META, Theme.text, true));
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
