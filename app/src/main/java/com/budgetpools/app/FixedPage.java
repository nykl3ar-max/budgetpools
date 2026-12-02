package com.budgetpools.app;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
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
        int manualOpen = 0;
        for (FixedCost f : fixed) {
            total += f.amount;
            if (isPaid(a, f, monthKey)) {
                paidSum += f.amount;
            } else {
                openCount++;
                openSum += f.amount;
                boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));
                if (!automatic) {
                    manualOpen++;
                }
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

        // Stacked actions keep the wide, tracked primary label readable on
        // narrow screens; side by side it would compete with the secondary.
        LinearLayout actions = Comp.col(a);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = Theme.dp(a, 12);
        actions.addView(Comp.primary(a, a.getString(R.string.fixed_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.fixed(a, null);
                    }
                }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (manualOpen > 0) {
            TextView payAll = Comp.secondary(a, a.getString(R.string.action_pay_all),
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            payAllOpen(a);
                        }
                    });
            LinearLayout.LayoutParams payParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            payParams.topMargin = Theme.dp(a, 8);
            actions.addView(payAll, payParams);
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
            // The primary "Neue Fixkosten" action above already covers this;
            // a second identical button here would read as a duplicate.
            col.addView(Comp.empty(a, "\u2014", a.getString(R.string.fixed_empty),
                    a.getString(R.string.fixed_manual_hint), null, null));
        } else {
            LinearLayout card = Comp.card(a);
            card.setPadding(Theme.dp(a, 16), Theme.dp(a, 2), Theme.dp(a, 16), Theme.dp(a, 2));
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
        // Every fixed cost, including an automatic one, is paid only for the
        // month recorded in paid_month. A cost added mid-month starts open.
        return monthKey.equals(f.paidMonth);
    }

    private static View fixedRow(final MainActivity a, final FixedCost f, final String monthKey) {
        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));
        boolean paid = isPaid(a, f, monthKey);

        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 12), 0, Theme.dp(a, 12));

        if (automatic) {
            TextView auto = Comp.iconBadge(a, "\u21BB", Theme.exact, 28, 15, 10);
            LinearLayout.LayoutParams autoParams = new LinearLayout.LayoutParams(
                    Theme.dp(a, 28), Theme.dp(a, 28));
            autoParams.rightMargin = Theme.dp(a, 12);
            row.addView(auto, autoParams);
        } else {
            row.addView(check(a, f, paid), checkParams(a));
        }

        LinearLayout text = Comp.col(a);
        LinearLayout nameRow = Comp.row(a);
        TextView name = Comp.text(a, f.name, 15, paid ? Theme.muted : Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameRow.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (automatic) {
            nameRow.addView(Comp.badge(a, a.getString(R.string.stat_auto), Theme.exact));
            if (!paid) {
                nameRow.addView(Comp.badge(a, a.getString(R.string.fixed_open_short), Theme.warn));
            }
        } else if (paid) {
            nameRow.addView(Comp.badge(a, a.getString(R.string.fixed_badge_paid), Theme.good));
        } else {
            nameRow.addView(Comp.badge(a, a.getString(R.string.fixed_open_short), Theme.warn));
        }
        text.addView(nameRow);
        if (f.poolId > 0) {
            TextView sub = Comp.muted(a, Text.poolName(a, f.poolId), 11);
            sub.setPadding(0, Theme.dp(a, 4), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = Comp.money(a, Money.format(f.amount), 15,
                paid ? Theme.muted : Theme.text, true);
        value.setPadding(Theme.dp(a, 10), 0, Theme.dp(a, 2), 0);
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

    private static LinearLayout.LayoutParams checkParams(MainActivity a) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Theme.dp(a, 48), Theme.dp(a, 48));
        params.rightMargin = Theme.dp(a, 8);
        return params;
    }

    private static View check(final MainActivity a, final FixedCost f, final boolean checked) {
        final TextView box = Comp.text(a, checked ? "\u2713" : "", 13,
                checked ? Theme.onAction : Theme.faint, true);
        box.setGravity(Gravity.CENTER);
        final GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(a, Theme.RADIUS_CHIP));
        shape.setColor(checked ? Theme.good : android.graphics.Color.TRANSPARENT);
        shape.setStroke(Math.max(1, Theme.dp(a, 1)), checked ? Theme.good : Theme.faint);
        box.setBackground(shape);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        // 48 dp touch target around the 28 dp visual square. The row itself
        // opens editing, so the checkbox needs its own comfortable hit area.
        FrameLayout hit = new FrameLayout(a);
        FrameLayout.LayoutParams boxParams = new FrameLayout.LayoutParams(
                Theme.dp(a, 28), Theme.dp(a, 28));
        boxParams.gravity = Gravity.CENTER;
        hit.addView(box, boxParams);
        hit.setContentDescription(checked
                ? a.getString(R.string.fixed_badge_paid)
                : a.getString(R.string.fixed_mark_paid));
        hit.setClickable(true);
        hit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (checked) {
                    Comp.haptic(box);
                    unmarkPaid(a, f);
                } else {
                    Comp.celebrateCheck(box, new Runnable() {
                        @Override
                        public void run() {
                            markPaid(a, f);
                        }
                    });
                }
            }
        });
        return hit;
    }

    /** Books a manual fixed cost and remembers the created entry for undo. */
    static void markPaid(final MainActivity a, final FixedCost f) {
        if (f.amount <= 0) {
            a.toast(a.getString(R.string.err_amount_invalid));
            a.render();
            return;
        }
        final String monthKey = MonthEngine.currentKey(a);
        final long now = System.currentTimeMillis();
        a.db.transaction(new Runnable() {
            @Override
            public void run() {
                long entryId = 0;
                if (f.poolId > 0) {
                    Pool pool = a.db.pool(f.poolId);
                    long categoryId = pool == null ? 0 : pool.categoryId;
                    entryId = a.db.addEntry("expense", f.amount, f.poolId, 0,
                            categoryId,
                            a.getString(R.string.auto_fixed_note, f.name), now);
                }
                a.db.markFixedPaid(f.id, monthKey, entryId);
            }
        });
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
        final String monthKey = MonthEngine.currentKey(a);
        final boolean globalAuto = Prefs.autoFixed(a);
        final long now = System.currentTimeMillis();
        final int[] paid = {0};
        a.db.transaction(new Runnable() {
            @Override
            public void run() {
                for (FixedCost f : a.db.fixedCosts()) {
                    boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
                    if (automatic || monthKey.equals(f.paidMonth)) {
                        continue;
                    }
                    long entryId = 0;
                    if (f.poolId > 0) {
                        Pool pool = a.db.pool(f.poolId);
                        long categoryId = pool == null ? 0 : pool.categoryId;
                        entryId = a.db.addEntry("expense", f.amount, f.poolId, 0,
                                categoryId,
                                a.getString(R.string.auto_fixed_note, f.name), now);
                    }
                    a.db.markFixedPaid(f.id, monthKey, entryId);
                    paid[0]++;
                }
            }
        });
        if (paid[0] == 0) {
            a.toast(a.getString(R.string.fixed_all_paid));
        } else {
            Comp.haptic(a.getWindow().getDecorView());
        }
        a.render();
    }
}
