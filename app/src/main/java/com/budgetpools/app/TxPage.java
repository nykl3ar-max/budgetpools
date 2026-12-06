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

    private static String typeGlyph(String type) {
        if ("income".equals(type)) {
            return "\uFF0B";
        }
        if ("saving".equals(type)) {
            return "\u25C6";
        }
        if ("transfer".equals(type)) {
            return "\u21C4";
        }
        if ("cash_in".equals(type)) {
            return "\uFF0B";
        }
        if ("cash_out".equals(type)) {
            return "\uFF0D";
        }
        return "\u2197";
    }

    static View row(final MainActivity a, final Tx tx, boolean withDate) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));

        TextView mark = Comp.mark(a, typeGlyph(tx.type), Marks.typeColor(tx.type), 32);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 32), Theme.dp(a, 32));
        markParams.rightMargin = Theme.dp(a, 11);
        row.addView(mark, markParams);

        Category cat = tx.categoryId > 0 ? a.db.category(tx.categoryId) : null;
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
        String poolName = tx.poolId > 0 ? Text.poolName(a, tx.poolId) : "";
        if (cat != null && !title.equals(cat.displayName(a))
                && !cat.displayName(a).equalsIgnoreCase(poolName)) {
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
        col.addView(Comp.header(a, a.getString(R.string.records_title), null, null));

        // --------------------------------------------------------------- period
        Comp.Segment period = new Comp.Segment(a, new String[]{
                a.getString(R.string.this_month),
                a.getString(R.string.all_time)
        }, a.recordsAllTime ? 1 : 0, new Comp.Segment.OnSelect() {
            @Override
            public void onSelect(int index) {
                a.recordsAllTime = index == 1;
                a.recordsMonthOffset = 0;
                a.render();
            }
        });
        LinearLayout.LayoutParams periodParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        periodParams.topMargin = Theme.dp(a, 12);
        col.addView(period, periodParams);

        if (!a.recordsAllTime) {
            col.addView(monthBar(a));
        }

        final String monthKey = a.recordsAllTime ? null
                : MonthEngine.keyForOffset(a, a.recordsMonthOffset);

        // -------------------------------------------------------------- summary
        long incomeValue = a.db.monthIncome(a, monthKey);
        long expenseValue = a.db.sumFor("expense", monthKey);
        long balance = incomeValue - expenseValue;
        final Map<Long, Long> byPool = a.db.expensesByPool(monthKey);
        final boolean analysisEmpty = expenseValue <= 0 || byPool.isEmpty();

        LinearLayout summary = Comp.card(a);
        summary.addView(Comp.statStrip(a,
                new String[]{
                        a.getString(R.string.records_filter_income),
                        a.getString(R.string.records_filter_expenses),
                        a.getString(R.string.records_balance)
                },
                new String[]{
                        Money.format(incomeValue),
                        Money.format(expenseValue),
                        Money.format(balance)
                },
                new int[]{
                        Theme.good,
                        Theme.text,
                        balance < 0 ? Theme.danger : Theme.text
                }));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 14);
        col.addView(summary, summaryParams);

        Comp.Segment viewMode = new Comp.Segment(a, new String[]{
                a.getString(R.string.records_view_list),
                a.getString(R.string.records_view_analysis)
        }, a.recordsAnalysisOpen ? 1 : 0, new Comp.Segment.OnSelect() {
            @Override
            public void onSelect(int index) {
                a.recordsAnalysisOpen = index == 1;
                a.render();
            }
        });
        LinearLayout.LayoutParams viewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        viewParams.topMargin = Theme.dp(a, 12);
        col.addView(viewMode, viewParams);

        if (a.recordsAnalysisOpen) {
            addAnalysis(a, col, monthKey, expenseValue, byPool, analysisEmpty);
        } else {
            addList(a, col, monthKey);
        }

        ScrollView scroll = Comp.page(a, col);
        return scroll;
    }

    // --------------------------------------------------------------- month bar

    private static View monthBar(final MainActivity a) {
        LinearLayout bar = Comp.row(a);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.topMargin = Theme.dp(a, 4);

        TextView previous = monthArrow(a, "\u2039", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.recordsMonthOffset--;
                a.render();
            }
        });
        previous.setContentDescription(a.getString(R.string.records_month_previous));
        bar.addView(previous);

        TextView label = Comp.display(a,
                MonthEngine.labelForOffset(a, a.recordsMonthOffset), 16, Theme.text);
        label.setGravity(Gravity.CENTER);
        bar.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final boolean canForward = a.recordsMonthOffset < 0;
        TextView next = monthArrow(a, "\u203A", canForward, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (canForward) {
                    a.recordsMonthOffset++;
                    a.render();
                }
            }
        });
        next.setContentDescription(a.getString(R.string.records_month_next));
        bar.addView(next);
        return bar;
    }

    private static TextView monthArrow(MainActivity a, String glyph, boolean enabled,
                                       View.OnClickListener click) {
        TextView arrow = Comp.text(a, glyph, 22, enabled ? Theme.text : Theme.faint, false);
        arrow.setGravity(Gravity.CENTER);
        arrow.setClickable(true);
        arrow.setOnClickListener(click);
        Comp.press(arrow);
        arrow.setLayoutParams(new LinearLayout.LayoutParams(
                Theme.dp(a, 48), Theme.dp(a, 48)));
        return arrow;
    }

    // ---------------------------------------------------------------- analysis

    private static void addAnalysis(MainActivity a, LinearLayout col, String monthKey,
                                    long spentTotal, Map<Long, Long> byPool,
                                    boolean empty) {
        if (empty) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Theme.dp(a, 14);
            col.addView(Comp.empty(a, a.getString(R.string.records_analysis_empty),
                    a.getString(R.string.records_history_hint), null, null), params);
            return;
        }
        LinearLayout.LayoutParams firstParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        firstParams.topMargin = Theme.dp(a, 14);
        col.addView(historyCard(a), firstParams);

        LinearLayout.LayoutParams donutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        donutParams.topMargin = Theme.dp(a, 12);
        col.addView(donutCard(a, byPool, spentTotal), donutParams);

        LinearLayout.LayoutParams categoryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        categoryParams.topMargin = Theme.dp(a, 12);
        col.addView(categoryCard(a, monthKey, spentTotal), categoryParams);
    }

    // -------------------------------------------------------------------- list

    private static void addList(final MainActivity a, LinearLayout col, String monthKey) {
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
            TextView clear = Comp.link(a, a.getString(R.string.action_clear), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsQuery = "";
                            a.render();
                        }
                    });
            clear.setPadding(Theme.dp(a, 8), Theme.dp(a, 6), 0, Theme.dp(a, 6));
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
        int chipsPerRow = a.getResources().getConfiguration().fontScale >= 1.3f ? 2 : 3;
        for (int i = 0; i < filters.length; i++) {
            final int index = i;
            if (i % chipsPerRow == 0) {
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
        filterParams.topMargin = Theme.dp(a, 14);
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

                LinearLayout card = Comp.listCard(a);
                for (int i = 0; i < group.size(); i++) {
                    if (i > 0) {
                        card.addView(Comp.divider(a));
                    }
                    card.addView(row(a, group.get(i), false));
                }
                col.addView(card);
            }
        }
    }

    // -------------------------------------------------------------- history

    private static View historyCard(MainActivity a) {
        LinearLayout card = Comp.card(a);
        card.addView(Comp.section(a, a.getString(R.string.records_history)));
        HistoryChart chart = new HistoryChart(a);
        chart.setValues(a.db.monthlyExpenses(6));
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 128));
        chartParams.topMargin = Theme.dp(a, 10);
        card.addView(chart, chartParams);
        TextView hint = Comp.muted(a, a.getString(R.string.records_history_hint), 11);
        hint.setPadding(0, Theme.dp(a, 6), 0, 0);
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
            row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));
            TextView name = Comp.text(a, categoryId > 0
                            ? Text.categoryName(a, categoryId)
                            : a.getString(R.string.uncategorized),
                    Theme.T_CONTROL, Theme.text, false);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            int pct = Theme.percentOf(amount, total);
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
            row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));
            row.addView(Comp.text(a,
                    a.getString(R.string.records_more_categories, restCount),
                    Theme.T_CONTROL, Theme.muted, false),
                    new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            int pct = Theme.percentOf(rest, total);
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

    /** Whole percentages that add up to 100, by largest remainder. */
    private static int[] shares(long[] values, long total) {
        int[] out = new int[values.length];
        long[] remainder = new long[values.length];
        if (total <= 0) {
            return out;
        }
        long assigned = 0;
        for (int i = 0; i < values.length; i++) {
            out[i] = (int) (values[i] * 100L / total);
            remainder[i] = values[i] * 100L % total;
            assigned += out[i];
        }
        while (assigned < 100) {
            int best = -1;
            for (int i = 0; i < values.length; i++) {
                if (remainder[i] > 0 && (best < 0 || remainder[i] > remainder[best])) {
                    best = i;
                }
            }
            if (best < 0) {
                break;
            }
            out[best]++;
            remainder[best] = 0;
            assigned++;
        }
        return out;
    }

    private static View donutCard(MainActivity a, Map<Long, Long> byPool, long total) {
        LinearLayout card = Comp.card(a);
        card.addView(Comp.section(a, a.getString(R.string.records_by_pool)));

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
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 178));
        chartParams.topMargin = Theme.dp(a, 6);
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

        final int[] shares = shares(data, total);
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
            TextView share = Comp.muted(a, shares[i] + " %", 11);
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
