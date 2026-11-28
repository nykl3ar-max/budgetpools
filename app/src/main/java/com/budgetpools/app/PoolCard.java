package com.budgetpools.app;

import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One budget envelope: name, remaining amount, thin bar and quiet status. */
public class PoolCard {

    static String remainingLabel(MainActivity a, Pool pool) {
        long balance = pool.balance;
        if (balance < 0) {
            return a.getString(R.string.pool_over, Money.format(balance));
        }
        return a.getString(R.string.pool_left, Money.format(balance));
    }

    static View row(final MainActivity a, final Pool pool) {
        LinearLayout col = Ui.column(a);
        col.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));

        LinearLayout top = Ui.row(a);
        TextView name = Ui.text(a, pool.name, 15, Ui.pal.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Ui.amount(a, Money.format(pool.balance), 16,
                Ui.spentColor(pool.balance, pool.budget), true));
        col.addView(top);

        LinearLayout sub = Ui.row(a);
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        sub.addView(Ui.muted(a, a.getString(R.string.percent_spent,
                        Ui.spentPercent(pool.balance, pool.budget)), 11),
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int status = Ui.spentStatusRes(pool.balance, pool.budget);
        if (status != 0) {
            sub.addView(Ui.text(a, a.getString(status), 11,
                    Ui.spentColor(pool.balance, pool.budget), true));
        }
        col.addView(sub);

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 4));
        barParams.topMargin = Ui.dp(a, 8);
        col.addView(Ui.progressSpent(a, pool.balance, pool.budget), barParams);

        col.setClickable(true);
        col.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDetail(a, pool);
            }
        });
        return col;
    }

    static void openDetail(final MainActivity a, final Pool pool) {
        LinearLayout content = Forms.body(a);

        content.addView(Ui.amount(a, Money.format(pool.balance), 28,
                Ui.spentColor(pool.balance, pool.budget), true));
        content.addView(Ui.text(a, a.getString(R.string.pool_of_budget,
                        Money.format(pool.budget)), 12, Ui.pal.muted, false));

        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 5));
        barParams.topMargin = Ui.dp(a, 12);
        content.addView(Ui.progressSpent(a, pool.balance, pool.budget), barParams);

        long spent = Math.max(0, pool.budget - pool.balance);
        content.addView(detailLine(a, a.getString(R.string.pool_spent_label),
                Money.format(spent)));
        content.addView(detailLine(a, a.getString(R.string.percent_spent_label),
                Ui.spentPercent(pool.balance, pool.budget)));

        if (pool.goal > 0) {
            content.addView(detailLine(a, a.getString(R.string.pool_goal_label),
                    Money.format(pool.goal)));
        }
        if (pool.categoryId > 0) {
            content.addView(detailLine(a, a.getString(R.string.field_category),
                    Text.categoryName(a, pool.categoryId)));
        }

        Dialog sheet = Sheet.show(a, pool.name, content,
                a.getString(R.string.action_add_expense),
                a.getString(R.string.action_edit),
                new Dlg.Action() {
                    @Override
                    public void run() {
                        Forms.pool(a, pool);
                    }
                }, new Dlg.Check() {
                    @Override
                    public boolean ok() {
                        Forms.entry(a, pool.id, "expense");
                        return true;
                    }
                });
        sheet.setCanceledOnTouchOutside(true);
    }

    private static View detailLine(MainActivity a, String label, String value) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 10), 0, 0);
        row.addView(Ui.muted(a, label, 13), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.amount(a, value, 14, Ui.pal.text, true));
        return row;
    }
}
