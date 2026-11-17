package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Pool management screen. */
public class PoolsScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 28));

        col.addView(Ui.heading(a, a.getString(R.string.pools_title), 24));

        List<Pool> pools = a.db.pools();
        long totalBudget = 0;
        long totalBalance = 0;
        for (Pool p : pools) {
            totalBudget += p.budget;
            totalBalance += p.balance;
        }
        TextView subtitle = Ui.muted(a, a.getString(R.string.pools_subtitle,
                Money.format(totalBalance), Money.format(totalBudget)), 13);
        subtitle.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 16));
        col.addView(subtitle);

        LinearLayout actions = Ui.row(a);
        LinearLayout.LayoutParams primary = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams secondary = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        secondary.leftMargin = Ui.dp(a, 8);
        actions.addView(Ui.buttonPrimary(a, a.getString(R.string.home_new_pool),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.pool(a, null);
                    }
                }), primary);
        actions.addView(Ui.buttonSecondary(a, a.getString(R.string.action_move),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.move(a);
                    }
                }), secondary);
        col.addView(actions);

        if (pools.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.pools_empty), 13);
            empty.setPadding(0, Ui.dp(a, 22), 0, 0);
            col.addView(empty);
        }
        for (Pool p : pools) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = Ui.dp(a, 12);
            col.addView(PoolCard.build(a, p, true), params);
        }

        scroll.addView(col);
        return scroll;
    }
}
