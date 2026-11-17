package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Booking history with one filter row and a period toggle in the header. */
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

    static View txRow(final MainActivity a, final Tx tx) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));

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
        row.addView(Ui.text(a, amount, 14,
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

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 28));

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

        TextView addButton = Ui.buttonPrimary(a, a.getString(R.string.action_add_entry),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, 0, null);
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Ui.dp(a, 14);
        col.addView(addButton, addParams);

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

        String monthKey = a.recordsAllTime ? null : MonthEngine.currentKey(a);
        List<Tx> entries = a.db.entries(filterKey(a.recordsFilter), 0, monthKey, 0);

        if (entries.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.records_empty), 13);
            empty.setPadding(0, Ui.dp(a, 18), 0, 0);
            col.addView(empty);
        } else {
            LinearLayout list = Ui.column(a);
            list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
            list.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 2));
            for (int i = 0; i < entries.size(); i++) {
                if (i > 0) {
                    list.addView(Ui.hline(a));
                }
                list.addView(txRow(a, entries.get(i)));
            }
            LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            listParams.topMargin = Ui.dp(a, 10);
            col.addView(list, listParams);
        }

        scroll.addView(col);
        return scroll;
    }
}
