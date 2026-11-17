package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Monthly review: one financial month at a time, with figures, categories and day groups. */
public class RecordsScreen {

    static String filterKey(int index) {
        switch (index) {
            case 1:
                return "expense";
            case 2:
                return "income";
            case 3:
                return "saving";
            case 4:
                return "cash";
            default:
                return "all";
        }
    }

    private static String dayKey(long ts) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(ts));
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

    static View txRow(final MainActivity a, final Tx tx) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 11), 0, Ui.dp(a, 11));

        LinearLayout left = Ui.column(a);
        left.addView(Ui.text(a, Text.typeLabel(a, tx.type), 14, Ui.pal.text, true));

        StringBuilder sub = new StringBuilder();
        if (tx.categoryId > 0) {
            sub.append(Text.categoryName(a, tx.categoryId)).append(", ");
        }
        if ("transfer".equals(tx.type) && tx.dstPoolId > 0) {
            sub.append(Text.poolName(a, tx.poolId)).append(" -> ")
                    .append(Text.poolName(a, tx.dstPoolId)).append(", ");
        } else if (tx.poolId > 0) {
            sub.append(Text.poolName(a, tx.poolId)).append(", ");
        }
        sub.append(Text.date(a, tx.ts));
        left.addView(Ui.muted(a, sub.toString(), 12));
        row.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String amount;
        if (Text.incoming(tx.type)) {
            amount = "+" + Money.format(tx.amount);
        } else if ("expense".equals(tx.type) || "saving".equals(tx.type)
                || "cash_out".equals(tx.type)) {
            amount = "-" + Money.format(tx.amount);
        } else {
            amount = Money.format(tx.amount);
        }
        row.addView(Ui.amount(a, amount, 14,
                Text.incoming(tx.type) ? Ui.pal.good : Ui.pal.text, true));

        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Forms.entryDetail(a, tx);
            }
        });
        return row;
    }

    private static View dayHeader(MainActivity a, long ts, long net) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 4));
        row.addView(Ui.text(a, Text.dayLabel(a, ts), 11, Ui.pal.muted, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (net != 0) {
            row.addView(Ui.amount(a, (net > 0 ? "+" : "-") + Money.format(Math.abs(net)),
                    11, net > 0 ? Ui.pal.good : Ui.pal.muted, true));
        }
        return row;
    }

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 96));

        LinearLayout titleRow = Ui.row(a);
        titleRow.addView(Ui.heading(a, a.getString(R.string.records_title), 24),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(Ui.link(a, a.getString(a.recordsAllTime
                        ? R.string.this_month : R.string.all_time), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.recordsAllTime = !a.recordsAllTime;
                        a.render();
                    }
                }));
        col.addView(titleRow);

        // Month navigation
        if (!a.recordsAllTime) {
            LinearLayout monthBar = Ui.row(a);
            monthBar.setBackground(Ui.shape(a, Ui.pal.surface, 12, Ui.pal.divider));
            monthBar.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
            LinearLayout.LayoutParams monthParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            monthParams.topMargin = Ui.dp(a, 12);
            monthBar.addView(Ui.link(a, a.getString(R.string.month_prev), Ui.pal.text,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsMonthOffset--;
                            a.render();
                        }
                    }));
            TextView label = Ui.amount(a,
                    MonthEngine.labelForOffset(a, a.recordsMonthOffset), 15, Ui.pal.text, true);
            label.setGravity(Gravity.CENTER);
            monthBar.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final boolean canForward = a.recordsMonthOffset < 0;
            monthBar.addView(Ui.link(a, a.getString(R.string.month_next),
                    canForward ? Ui.pal.text : Ui.pal.muted, new View.OnClickListener() {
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

        // Key figures for the selected period
        LinearLayout summary = Ui.card(a);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Ui.dp(a, 12);
        LinearLayout stats = Ui.row(a);
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_income),
                Money.format(a.db.sumFor("income", monthKey)), Ui.pal.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_expenses),
                Money.format(a.db.sumFor("expense", monthKey)), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Ui.stat(a, a.getString(R.string.records_filter_savings),
                Money.format(a.db.sumFor("saving", monthKey)), Ui.pal.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        col.addView(summary, summaryParams);

        // Filters
        String[] filters = {
                a.getString(R.string.records_filter_all),
                a.getString(R.string.records_filter_expenses),
                a.getString(R.string.records_filter_income),
                a.getString(R.string.records_filter_savings),
                a.getString(R.string.records_filter_cash)
        };
        LinearLayout chipRow = Ui.row(a);
        chipRow.setPadding(0, Ui.dp(a, 14), 0, 0);
        for (int i = 0; i < filters.length; i++) {
            final int index = i;
            TextView chip = Ui.chip(a, filters[i], a.recordsFilter == i,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.recordsFilter = index;
                            a.render();
                        }
                    });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Ui.dp(a, 6);
            chipRow.addView(chip, params);
        }
        HorizontalScrollView chipScroll = new HorizontalScrollView(a);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(chipRow);
        col.addView(chipScroll);

        // Category breakdown
        List<Tx> expenses = a.db.entries("expense", 0, monthKey, 0);
        long expenseTotal = 0;
        for (Tx t : expenses) {
            expenseTotal += t.amount;
        }
        if (expenseTotal > 0) {
            Map<Long, Long> byCategory = new LinkedHashMap<>();
            for (Tx t : expenses) {
                Long current = byCategory.get(t.categoryId);
                byCategory.put(t.categoryId, current == null ? t.amount : current + t.amount);
            }
            List<Map.Entry<Long, Long>> sorted = new ArrayList<>(byCategory.entrySet());
            Collections.sort(sorted, new Comparator<Map.Entry<Long, Long>>() {
                @Override
                public int compare(Map.Entry<Long, Long> first, Map.Entry<Long, Long> second) {
                    return Long.compare(second.getValue(), first.getValue());
                }
            });

            LinearLayout card = Ui.card(a);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.topMargin = Ui.dp(a, 14);
            card.addView(Ui.sectionLabel(a, a.getString(R.string.expense_by_category)));
            for (int i = 0; i < Math.min(5, sorted.size()); i++) {
                Map.Entry<Long, Long> entry = sorted.get(i);
                card.addView(categoryRow(a, Text.categoryName(a, entry.getKey()),
                        entry.getValue(), expenseTotal));
            }
            col.addView(card, cardParams);
        }

        // Day groups
        List<Tx> entries = a.db.entries(filterKey(a.recordsFilter), 0, monthKey, 0);
        if (entries.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.records_empty), 13);
            empty.setPadding(0, Ui.dp(a, 18), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 4));

            int position = 0;
            while (position < entries.size()) {
                String day = dayKey(entries.get(position).ts);
                List<Tx> group = new ArrayList<>();
                long sum = 0;
                while (position < entries.size() && dayKey(entries.get(position).ts).equals(day)) {
                    Tx tx = entries.get(position);
                    group.add(tx);
                    sum += net(tx);
                    position++;
                }
                if (list.getChildCount() > 0) {
                    list.addView(Ui.hline(a));
                }
                list.addView(dayHeader(a, group.get(0).ts, sum));
                for (int i = 0; i < group.size(); i++) {
                    if (i > 0) {
                        list.addView(Ui.hline(a));
                    }
                    list.addView(txRow(a, group.get(i)));
                }
            }

            LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            listParams.topMargin = Ui.dp(a, 10);
            col.addView(list, listParams);
        }

        scroll.addView(col);
        return scroll;
    }

    private static View categoryRow(MainActivity a, String name, long amount, long total) {
        LinearLayout row = Ui.column(a);
        row.setPadding(0, Ui.dp(a, 10), 0, 0);

        LinearLayout top = Ui.row(a);
        top.addView(Ui.text(a, name, 13, Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Ui.muted(a, Ui.percent(amount, total), 11));
        TextView value = Ui.amount(a, Money.format(amount), 13, Ui.pal.text, true);
        value.setPadding(Ui.dp(a, 8), 0, 0, 0);
        top.addView(value);
        row.addView(top);

        Bar bar = new Bar(a);
        bar.set(Ui.fraction(amount, total), Ui.pal.accent, Ui.pal.divider);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 4));
        barParams.topMargin = Ui.dp(a, 6);
        row.addView(bar, barParams);
        return row;
    }
}
