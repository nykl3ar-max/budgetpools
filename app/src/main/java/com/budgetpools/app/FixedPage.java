package com.budgetpools.app;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Recurring costs: what is paid, what is still open, one tap to book it. */
public class FixedPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.title(a, a.getString(R.string.fixed_title)));
        TextView subtitle = Comp.muted(a, a.getString(R.string.fixed_subtitle), 13);
        subtitle.setPadding(0, Theme.dp(a, 6), 0, 0);
        col.addView(subtitle);

        final List<FixedCost> fixed = a.db.fixedCosts();
        final String monthKey = MonthEngine.currentKey(a);
        long total = 0;
        long paidSum = 0;
        long openSum = 0;
        int openCount = 0;
        for (FixedCost f : fixed) {
            total += f.amount;
            if (isPaid(a, f, monthKey)) {
                paidSum += f.amount;
            } else {
                openCount++;
                openSum += f.amount;
            }
        }

        LinearLayout summary = Comp.card(a);
        LinearLayout stats = Comp.row(a);
        stats.addView(Comp.stat(a, a.getString(R.string.fixed_total_label),
                        Money.format(total), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.fixed_paid),
                        Money.format(paidSum), Theme.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(Comp.stat(a, a.getString(R.string.fixed_open_short),
                        Money.format(openSum), openCount > 0 ? Theme.warn : Theme.good),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        summary.addView(stats);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 18);
        col.addView(summary, summaryParams);

        LinearLayout actions = Comp.row(a);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = Theme.dp(a, 12);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (openCount > 0) {
            left.rightMargin = Theme.dp(a, 8);
        }
        actions.addView(Comp.primary(a, a.getString(R.string.fixed_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.fixed(a, null);
                    }
                }), left);
        if (openCount > 0) {
            actions.addView(Comp.secondary(a, a.getString(R.string.action_pay_all),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            payAllOpen(a);
                        }
                    }), new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        col.addView(actions, actionsParams);

        LinearLayout ruleCard = Comp.card(a);
        LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ruleParams.topMargin = Theme.dp(a, 18);
        ruleCard.addView(Comp.settingsSwitch(a, a.getString(R.string.fixed_global_auto),
                a.getString(R.string.fixed_global_auto_desc), Prefs.autoFixed(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setAutoFixed(a, checked);
                        a.render();
                    }
                }));
        col.addView(ruleCard, ruleParams);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.fixed_list), null, null));

        if (fixed.isEmpty()) {
            LinearLayout empty = Comp.card(a);
            empty.addView(Comp.muted(a, a.getString(R.string.fixed_empty), 13));
            col.addView(empty);
        } else {
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 4));
            for (int i = 0; i < fixed.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(fixedRow(a, fixed.get(i), monthKey));
            }
            col.addView(card);
        }

        ScrollView scroll = Comp.page(a, col);
        Comp.fadeIn(col);
        return scroll;
    }

    private static boolean isPaid(MainActivity a, FixedCost f, String monthKey) {
        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));
        return automatic || monthKey.equals(f.paidMonth);
    }

    private static View fixedRow(final MainActivity a, final FixedCost f, final String monthKey) {
        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));
        boolean paid = isPaid(a, f, monthKey) && !automatic;

        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));

        if (automatic) {
            TextView tag = Comp.chip(a, a.getString(R.string.stat_auto), false, null);
            tag.setTextSize(11);
            tag.setPadding(Theme.dp(a, 10), Theme.dp(a, 4), Theme.dp(a, 10), Theme.dp(a, 4));
            LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tagParams.rightMargin = Theme.dp(a, 12);
            row.addView(tag, tagParams);
        } else {
            LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(
                    Theme.dp(a, 24), Theme.dp(a, 24));
            checkParams.rightMargin = Theme.dp(a, 12);
            row.addView(check(a, paid, f, monthKey), checkParams);
        }

        LinearLayout text = Comp.col(a);
        TextView name = Comp.text(a, f.name, 15, paid ? Theme.muted : Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(name);
        if (f.poolId > 0) {
            TextView sub = Comp.muted(a, Text.poolName(a, f.poolId), 11);
            sub.setPadding(0, Theme.dp(a, 3), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = Comp.money(a, Money.format(f.amount), 15,
                paid ? Theme.muted : Theme.text, true);
        value.setPadding(Theme.dp(a, 10), 0, 0, 0);
        row.addView(value);

        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.fixed(a, f);
            }
        });
        Comp.press(row);
        return row;
    }

    private static View check(final MainActivity a, boolean checked, final FixedCost f,
                              final String monthKey) {
        final TextView box = Comp.text(a, checked ? "\u2713" : "", 12,
                checked ? Theme.onAccent : Theme.muted, true);
        box.setGravity(android.view.Gravity.CENTER);
        final GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(checked ? Theme.accent : android.graphics.Color.TRANSPARENT);
        shape.setStroke(Math.max(1, Theme.dp(a, 1)), checked ? Theme.accent : Theme.faint);
        box.setBackground(shape);
        box.setClickable(true);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (checked) {
                    unmarkPaid(a, f);
                } else {
                    markPaid(a, f);
                }
            }
        });
        return box;
    }

    /** Books a manual fixed cost and remembers the created entry for undo. */
    static void markPaid(final MainActivity a, final FixedCost f) {
        if (f.amount <= 0) {
            a.toast(a.getString(R.string.err_amount_invalid));
            a.render();
            return;
        }
        long entryId = 0;
        if (f.poolId > 0) {
            entryId = a.db.addEntry("expense", f.amount, f.poolId, 0, 0,
                    a.getString(R.string.auto_fixed_note, f.name), System.currentTimeMillis());
        }
        a.db.markFixedPaid(f.id, MonthEngine.currentKey(a), entryId);
        a.render();
    }

    /** Removes the booking again and clears the tick. */
    static void unmarkPaid(final MainActivity a, final FixedCost f) {
        if (f.paidEntryId > 0) {
            a.db.deleteEntry(f.paidEntryId);
        }
        a.db.clearFixedPaid(f.id);
        a.render();
    }

    static void payAllOpen(final MainActivity a) {
        String monthKey = MonthEngine.currentKey(a);
        boolean globalAuto = Prefs.autoFixed(a);
        long now = System.currentTimeMillis();
        int paid = 0;
        for (FixedCost f : a.db.fixedCosts()) {
            boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
            if (automatic || monthKey.equals(f.paidMonth)) {
                continue;
            }
            long entryId = 0;
            if (f.poolId > 0) {
                entryId = a.db.addEntry("expense", f.amount, f.poolId, 0, 0,
                        a.getString(R.string.auto_fixed_note, f.name), now);
            }
            a.db.markFixedPaid(f.id, monthKey, entryId);
            paid++;
        }
        if (paid == 0) {
            a.toast(a.getString(R.string.fixed_all_paid));
        }
        a.render();
    }
}
