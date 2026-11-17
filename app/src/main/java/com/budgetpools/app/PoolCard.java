package com.budgetpools.app;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Compact pool row; tapping it opens the pool detail with its actions. */
public class PoolCard {

    static View build(final MainActivity a, final Pool pool) {
        LinearLayout card = Ui.cardTinted(a, pool.color);
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 14), Ui.dp(a, 13));

        LinearLayout head = Ui.row(a);
        head.addView(Ui.dot(a, pool.color, 10));
        TextView name = Ui.text(a, pool.name, 15, Ui.pal.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 8), 0);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int status = Ui.statusRes(pool.balance, pool.budget);
        if (status != 0) {
            TextView pill = Ui.pill(a, a.getString(status),
                    Ui.statusColor(pool.balance, pool.budget, Ui.pal.good));
            LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pillParams.rightMargin = Ui.dp(a, 8);
            head.addView(pill, pillParams);
        }
        head.addView(Ui.amount(a, Ui.percent(pool.balance, pool.budget), 12,
                Ui.statusColor(pool.balance, pool.budget, Ui.pal.muted), true));
        card.addView(head);

        LinearLayout amounts = Ui.row(a);
        amounts.setPadding(0, Ui.dp(a, 7), 0, 0);
        amounts.addView(Ui.amount(a, Money.format(pool.balance), 19,
                        Ui.statusColor(pool.balance, pool.budget, Ui.pal.text), true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        amounts.addView(Ui.muted(a, a.getString(R.string.home_of,
                Money.format(pool.budget)), 12));
        card.addView(amounts);

        View bar = Ui.progress(a, pool.balance, pool.budget, pool.color);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 11);
        card.addView(bar, barParams);

        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDetail(a, pool);
            }
        });
        return card;
    }

    static void openDetail(final MainActivity a, final Pool pool) {
        LinearLayout content = Forms.body(a);

        content.addView(Ui.amount(a, Money.format(pool.balance), 26,
                Ui.statusColor(pool.balance, pool.budget, Ui.pal.text), true));
        content.addView(Ui.muted(a, a.getString(R.string.percent_remaining,
                Ui.percent(pool.balance, pool.budget)), 12));

        View bar = Ui.progress(a, pool.balance, pool.budget, pool.color);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 12);
        content.addView(bar, barParams);

        content.addView(detailLine(a, a.getString(R.string.field_budget),
                Money.format(pool.budget)));

        long saved = 0;
        for (Tx t : a.db.entries("saving", pool.id, MonthEngine.currentKey(a), 0)) {
            saved += t.amount;
        }
        if (saved > 0) {
            content.addView(detailLine(a, a.getString(R.string.saved_label),
                    Money.format(saved)));
        }

        String rollover;
        if (pool.rollover == 1) {
            rollover = a.getString(R.string.rollover_carry);
        } else if (pool.rollover == 0) {
            rollover = a.getString(R.string.rollover_reset);
        } else {
            rollover = a.getString(R.string.rollover_global);
        }
        content.addView(detailLine(a, a.getString(R.string.field_month_end), rollover));

        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(pool.name);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(content);
        b.setView(scroll);
        b.setNegativeButton(a.getString(R.string.action_close), null);
        b.setNeutralButton(a.getString(R.string.action_edit),
                new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        Forms.pool(a, pool);
                    }
                });
        b.setPositiveButton(a.getString(R.string.action_add_entry),
                new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        Forms.entry(a, pool.id, null);
                    }
                });
        b.show();
    }

    private static View detailLine(MainActivity a, String label, String value) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 9), 0, 0);
        row.addView(Ui.muted(a, label, 13), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.amount(a, value, 14, Ui.pal.text, true));
        return row;
    }
}
