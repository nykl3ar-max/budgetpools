package com.budgetpools.app;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** One budget envelope: remaining amount, traffic light and a quick expense button. */
public class PoolCard {

    static String remainingLabel(MainActivity a, Pool pool) {
        long balance = pool.balance;
        if (balance < 0) {
            return a.getString(R.string.pool_over, Money.format(balance));
        }
        return a.getString(R.string.pool_left, Money.format(balance));
    }

    static View build(final MainActivity a, final Pool pool) {
        LinearLayout card = Ui.cardTinted(a, pool.color);
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));

        LinearLayout head = Ui.row(a);
        head.addView(Ui.dot(a, pool.color, 10));
        TextView name = Ui.text(a, pool.name, 15, Ui.pal.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 8), 0);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int status = Ui.spentStatusRes(pool.balance, pool.budget);
        if (status != 0) {
            head.addView(Ui.pill(a, a.getString(status),
                    Ui.spentColor(pool.balance, pool.budget)));
        }
        card.addView(head);

        LinearLayout amountRow = Ui.row(a);
        amountRow.setPadding(0, Ui.dp(a, 8), 0, 0);
        TextView remaining = Ui.amount(a, remainingLabel(a, pool), 21,
                Ui.spentColor(pool.balance, pool.budget), true);
        amountRow.addView(remaining, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView add = Ui.buttonSmall(a, a.getString(R.string.action_add_expense_short),
                pool.color, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.entry(a, pool.id, "expense");
                    }
                });
        amountRow.addView(add);
        card.addView(amountRow);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 10);
        card.addView(Ui.progressSpent(a, pool.balance, pool.budget), barParams);

        TextView sub = Ui.muted(a, a.getString(R.string.pool_share_line,
                Money.format(pool.budget), Ui.spentPercent(pool.balance, pool.budget)), 11);
        sub.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(sub);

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

        content.addView(Ui.amount(a, remainingLabel(a, pool), 26,
                Ui.spentColor(pool.balance, pool.budget), true));
        content.addView(Ui.text(a, a.getString(R.string.percent_spent,
                        Ui.spentPercent(pool.balance, pool.budget)), 12,
                Ui.spentColor(pool.balance, pool.budget), true));

        View bar = Ui.progressSpent(a, pool.balance, pool.budget);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        barParams.topMargin = Ui.dp(a, 12);
        content.addView(bar, barParams);

        long spent = Math.max(0, pool.budget - pool.balance);
        content.addView(detailLine(a, a.getString(R.string.field_budget),
                Money.format(pool.budget)));
        content.addView(detailLine(a, a.getString(R.string.pool_spent_label),
                Money.format(spent)));

        if (pool.goal > 0) {
            long saved = Math.max(0, pool.balance);
            content.addView(detailLine(a, a.getString(R.string.pool_goal_label),
                    Money.format(pool.goal)));
            content.addView(Ui.muted(a, a.getString(R.string.pool_goal_line,
                    Money.format(saved), Ui.percent(saved, pool.goal)), 11));
        }

        if (pool.categoryId > 0) {
            content.addView(detailLine(a, a.getString(R.string.field_category),
                    Text.categoryName(a, pool.categoryId)));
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
        b.setPositiveButton(a.getString(R.string.action_add_expense),
                new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        Forms.entry(a, pool.id, "expense");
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
