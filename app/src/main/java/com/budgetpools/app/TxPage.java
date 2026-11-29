package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Monthly history with search, filters and a quiet per-pool breakdown. */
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
        if (Text.incoming(tx.type)) {
            return tx.amount;
        }
        if ("expense".equals(tx.type) || "saving".equals(tx.type) || "cash_out".equals(tx.type)) {
            return -tx.amount;
        }
        return 0;
    }

    static View row(final MainActivity a, final Tx tx, boolean withDate) {
        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 11), 0, Theme.dp(a, 11));

        LinearLayout left = Comp.col(a);
        String title = tx.note.trim().isEmpty() ? Text.typeLabel(a, tx.type) : tx.note.trim();
        TextView name = Comp.text(a, title, 14, Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        left.addView(name);

        StringBuilder meta = new StringBuilder();
        if ("transfer".equals(tx.type) && tx.dstPoolId > 0) {
            meta.append(Text.poolName(a, tx.poolId)).append(" \u2192 ")
                    .append(Text.poolName(a, tx.dstPoolId));
        } else if (tx.poolId > 0) {
            meta.append(Text.poolName(a, tx.poolId));
        } else if (!"cash_in".equals(tx.type) && !"cash_out".equals(tx.type)) {
            meta.append(Text.typeLabel(a, tx.type));
        }
        if (tx.categoryId > 0) {
            if (meta.length() > 0) {
                meta.append(" \u00B7 ");
            }
            meta.append(Text.categoryName(a, tx.categoryId));
        }
        if (withDate) {
            if (meta.length() > 0) {
                meta.append(" \u00B7 ");
            }
            meta.append(Text.date(a, tx.ts));
        }
        if (meta.length() > 0) {
            TextView sub = Comp.muted(a, meta.toString(), 12);
            sub.setSingleLine(true);
            sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
            sub.setPadding(0, Theme.dp(a, 3), 0, 0);
            left.addView(sub);
        }
        row.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String amount;
        int color = Theme.text;
        if (Text.incoming(tx.type)) {
            amount = "+" + Money.format(tx.amount);
            color = Theme.good;
        } else if ("expense".equals(tx.type) || "saving".equals(tx.type)
                || "cash_out".equals(tx.type)) {
            amount = "-" + Money.format(tx.amount);
        } else {
            amount = Money.format(tx.amount);
        }
        TextView value = Comp.money(a, amount, 14, color, true);
        value.setGravity(Gravity.END);
        value.setPadding(Theme.dp(a, 10), 0, 0, 0);
        row.addView(value);

        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.entryDetail(a, tx);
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
                        ? R.string.this_month : R.string.all_time), Theme.accent,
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
            monthBar.setBackground(Comp.shape(a, Theme.raised, 12, null));
            monthBar.setPadding(Theme.dp(a, 12), Theme.dp(a, 4), Theme.dp(a, 12), Theme.dp(a, 4));
            LinearLayout.LayoutParams monthParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            monthParams.topMargin = Theme.dp(a, 14);
            monthBar.addView(Comp.link(a, "\u2039", Theme.text, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    a.recordsMonthOffset--;
                    a.render();
                }
            }));
            TextView label = Comp.money(a,
                    MonthEngine.labelForOffset(a, a.recordsMonthOffset), 15, Theme.text, true);
            label.setGravity(Gravity.CENTER);
            monthBar.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final boolean canForward = a.recordsMonthOffset < 0;
            monthBar.addView(Comp.link(a, "\u203A",
                    canForward ? Theme.text : Theme.faint, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (canForward) {
                                a.recordsMonthOffset++;
                                a.render();
                            }
                        }
                    }));
            col.addView(monthBar, monthParams);
        }

        final String monthKey = a.recordsAllTime ? null
                : MonthEngine.keyForOffset(a, a.recordsMonthOffset);

        // ---------------------------------------------------------- summary
        boolean autoFixed = Prefs.autoFixed(a);
        long fixedPaid = 0;
        for (FixedCost f : a.db.fixedCosts()) {
            boolean automatic = f.auto == 1 || (f.auto == -1 && autoFixed);
            if (automatic || (monthKey != null && monthKey.equals(f.paidMonth))) {
                fixedPaid += f.amount;
            }
        }
        long incomeValue = a.db.sumFor("income", monthKey);
        if (incomeValue <= 0 && monthKey != null
                && monthKey.equals(MonthEngine.currentKey(a))) {
            incomeValue = Prefs.incomeAmount(a);
        }
        LinearLayout summary = Comp.card(a);
        LinearLayout stats = Comp.row(a);
        stats.addView(Comp.stat(a, a.getString(R.string.records_filter_income),
                        Money.format(incomeValue), Theme.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.records_filter_expenses),
                        Money.format(a.db.sumFor("expense", monthKey)), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.fixed_title),
                        Money.format(fixedPaid), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 12);
        col.addView(summary, summaryParams);

        // ----------------------------------------------------------- search
        final EditText search = Comp.field(a, a.recordsQuery,
                a.getString(R.string.records_search_hint),
                android.text.InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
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
        searchRow.setPadding(0, Theme.dp(a, 14), 0, 0);
        searchRow.addView(search, searchParams);
        if (!a.recordsQuery.isEmpty()) {
            searchRow.addView(Comp.link(a, a.getString(R.string.action_clear), Theme.accent,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsQuery = "";
                            a.render();
                        }
                    }));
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
                        a.getString(R.string.type_transfer),
                        a.getString(R.string.records_filter_cash)}
                : new String[]{
                        a.getString(R.string.records_filter_all),
                        a.getString(R.string.records_filter_expenses),
                        a.getString(R.string.records_filter_income),
                        a.getString(R.string.type_transfer)};
        LinearLayout chipRow = Comp.row(a);
        chipRow.setPadding(0, Theme.dp(a, 12), 0, 0);
        for (int i = 0; i < filters.length; i++) {
            final int index = i;
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Theme.dp(a, 6);
            chipRow.addView(Comp.chip(a, filters[i], a.recordsFilter == i,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsFilter = index;
                            a.render();
                        }
                    }), chipParams);
        }
        HorizontalScrollView chipScroll = new HorizontalScrollView(a);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(chipRow);
        col.addView(chipScroll);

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
                TextView empty = Comp.muted(a, a.getString(R.string.records_analysis_desc), 13);
                empty.setPadding(0, 0, 0, Theme.dp(a, 4));
                col.addView(empty);
            } else {
                LinearLayout card = Comp.card(a);
                int index = 0;
                for (Map.Entry<Long, Long> entry : byPool.entrySet()) {
                    if (index++ >= 6) {
                        break;
                    }
                    card.addView(shareRow(a, entry.getKey() > 0
                                    ? Text.poolName(a, entry.getKey())
                                    : a.getString(R.string.records_no_category),
                            entry.getValue(), spentTotal));
                }
                col.addView(card);
            }
        }

        // ---------------------------------------------------------- entries
        List<Tx> entries = a.db.entries(filterKey(a.recordsFilter), 0,
                monthKey, 0, a.recordsQuery);
        if (entries.isEmpty()) {
            TextView empty = Comp.muted(a, a.getString(R.string.records_empty), 13);
            empty.setPadding(0, Theme.dp(a, 20), 0, 0);
            col.addView(empty);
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
                dayHeader.setPadding(0, Theme.dp(a, 18), 0, Theme.dp(a, 6));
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
                        Theme.dp(a, 16), Theme.dp(a, 4));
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

    private static View shareRow(MainActivity a, String name, long amount, long total) {
        LinearLayout box = Comp.col(a);
        box.setPadding(0, Theme.dp(a, 8), 0, 0);

        LinearLayout top = Comp.row(a);
        top.addView(Comp.text(a, name, 13, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Comp.muted(a, Theme.percent(total - amount, total) + " %", 11));
        TextView value = Comp.money(a, Money.format(amount), 13, Theme.text, true);
        value.setPadding(Theme.dp(a, 8), 0, 0, 0);
        top.addView(value);
        box.addView(top);

        View bar = Comp.progress(a, total - amount, total, Theme.accent, 4);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 4));
        barParams.topMargin = Theme.dp(a, 6);
        box.addView(bar, barParams);
        return box;
    }
}
