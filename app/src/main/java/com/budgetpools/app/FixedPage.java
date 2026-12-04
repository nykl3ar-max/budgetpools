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

import java.util.ArrayList;
import java.util.List;

/** Recurring costs: what is paid, what is still open, one tap to book it. */
public class FixedPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.header(a, a.getString(R.string.fixed_title), null, null));

        final List<FixedCost> fixed = a.db.fixedCosts();
        final String monthKey = MonthEngine.currentKey(a);
        long total = 0;
        long paidSum = 0;
        long openSum = 0;
        int openCount = 0;
        List<FixedCost> open = new ArrayList<FixedCost>();
        List<FixedCost> paid = new ArrayList<FixedCost>();
        for (FixedCost f : fixed) {
            total += f.amount;
            if (isPaid(f, monthKey)) {
                paidSum += f.amount;
                paid.add(f);
            } else {
                openCount++;
                openSum += f.amount;
                open.add(f);
            }
        }

        LinearLayout summary = Comp.card(a);
        summary.addView(Comp.statStrip(a,
                new String[]{
                        a.getString(R.string.fixed_total_label),
                        a.getString(R.string.fixed_paid),
                        a.getString(R.string.fixed_open_short)
                },
                new String[]{
                        Money.format(total),
                        Money.format(paidSum),
                        Money.format(openSum)
                },
                new int[]{
                        Theme.text,
                        Theme.good,
                        openCount > 0 ? Theme.warn : Theme.good
                }));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = Theme.dp(a, 16);
        col.addView(summary, summaryParams);

        TextView add = Comp.primary(a, a.getString(R.string.fixed_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.fixed(a, null);
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Theme.dp(a, 12);
        col.addView(add, addParams);

        if (fixed.isEmpty()) {
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyParams.topMargin = Theme.dp(a, 16);
            col.addView(Comp.empty(a, a.getString(R.string.fixed_empty),
                    a.getString(R.string.fixed_empty_hint), null, null), emptyParams);
            addRuleCard(a, col);
            return Comp.page(a, col);
        }

        if (!open.isEmpty()) {
            col.addView(Comp.sectionHeader(a, a.getString(R.string.fixed_open_short),
                    openCount > 1 ? a.getString(R.string.action_pay_all) : null,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            payAllOpen(a);
                        }
                    }));
            LinearLayout card = Comp.listCard(a);
            for (int i = 0; i < open.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(fixedRow(a, open.get(i), monthKey, false));
            }
            col.addView(card);
        } else {
            col.addView(Comp.sectionHeader(a, a.getString(R.string.fixed_open_short),
                    null, null));
            LinearLayout done = Comp.card(a);
            TextView title = Comp.text(a, a.getString(R.string.fixed_all_paid),
                    Theme.T_BODY, Theme.text, true);
            done.addView(title);
            TextView sub = Comp.muted(a, a.getString(R.string.fixed_total_label) + ": "
                    + Money.format(total), 11.5f);
            sub.setPadding(0, Theme.dp(a, 4), 0, 0);
            done.addView(sub);
            col.addView(done);
        }

        if (!paid.isEmpty()) {
            col.addView(Comp.sectionHeader(a, a.getString(R.string.fixed_paid), null, null));
            LinearLayout card = Comp.listCard(a);
            for (int i = 0; i < paid.size(); i++) {
                if (i > 0) {
                    card.addView(Comp.divider(a));
                }
                card.addView(fixedRow(a, paid.get(i), monthKey, true));
            }
            col.addView(card);
        }

        addRuleCard(a, col);
        ScrollView scroll = Comp.page(a, col);
        return scroll;
    }

    private static void addRuleCard(MainActivity a, LinearLayout col) {
        col.addView(Comp.sectionHeader(a, a.getString(R.string.fixed_rule), null, null));
        LinearLayout ruleCard = Comp.card(a);
        ruleCard.addView(Comp.settingsSwitch(a, a.getString(R.string.fixed_global_auto),
                a.getString(R.string.fixed_global_auto_desc), Prefs.autoFixed(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setAutoFixed(a, checked);
                        a.render();
                    }
                }));
        col.addView(ruleCard);
    }

    private static boolean isPaid(FixedCost f, String monthKey) {
        // Every fixed cost, including an automatic one, is paid only for the
        // month recorded in paid_month. A cost added mid-month starts open.
        return monthKey.equals(f.paidMonth);
    }

    private static View fixedRow(final MainActivity a, final FixedCost f, final String monthKey,
                                 boolean paid) {
        boolean automatic = f.auto == 1 || (f.auto == -1 && Prefs.autoFixed(a));

        LinearLayout row = Comp.row(a);
        row.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));

        // Every row can be settled for this month, including an automatic rule;
        // otherwise a cost added mid-month would sit "open" with no action.
        row.addView(check(a, f, paid), checkParams(a));

        LinearLayout text = Comp.col(a);
        TextView name = Comp.text(a, f.name, Theme.T_BODY, paid ? Theme.muted : Theme.text, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(name);
        // Paid is told by the filled tick and the muted amount. The second line
        // only names the pool and, when it applies, the automatic rule.
        StringBuilder meta = new StringBuilder();
        if (f.poolId > 0) {
            meta.append(Text.poolName(a, f.poolId));
        }
        if (automatic) {
            if (meta.length() > 0) {
                meta.append(" \u00B7 ");
            }
            meta.append(a.getString(R.string.stat_auto));
        }
        if (meta.length() > 0) {
            TextView sub = Comp.muted(a, meta.toString(), 11);
            sub.setPadding(0, Theme.dp(a, 4), 0, 0);
            text.addView(sub);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = Comp.money(a, Money.format(f.amount), 14.5f,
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
        params.rightMargin = Theme.dp(a, 6);
        return params;
    }

    private static View check(final MainActivity a, final FixedCost f, final boolean checked) {
        final TextView box = Comp.text(a, checked ? "\u2713" : "", Theme.T_META,
                checked ? Theme.readableOn(Theme.good) : Theme.faint, true);
        box.setGravity(Gravity.CENTER);
        final GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(Theme.dp(a, 9));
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
                    entryId = a.db.addEntry("expense", f.amount, f.poolId, 0,
                            Categories.forFixed(a.db, f),
                            a.getString(R.string.auto_fixed_note, f.name), now);
                }
                a.db.markFixedPaid(f.id, monthKey, entryId);
            }
        });
        a.render();
    }

    /**
     * One definition of "open": unpaid in this month. The header, the button's
     * count and the loop that pays them all use it, so they cannot drift.
     */
    private static boolean isOpen(FixedCost f, String monthKey) {
        return !monthKey.equals(f.paidMonth);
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
        int open = 0;
        long sum = 0;
        for (FixedCost f : a.db.fixedCosts()) {
            if (isOpen(f, monthKey)) {
                open++;
                sum += f.amount;
            }
        }
        if (open == 0) {
            a.toast(a.getString(R.string.fixed_all_paid));
            return;
        }
        // One tap pays every open cost; pool-bound ones also get an expense in
        // the ledger. State the count and the total first.
        String body = a.getResources().getQuantityString(R.plurals.fixed_pay_all_body,
                open, open, Money.format(sum));
        Dlg.confirm(a, a.getString(R.string.action_pay_all), body,
                a.getString(R.string.action_pay_all), new Dlg.Action() {
                    @Override
                    public void run() {
                        payAllNow(a, monthKey);
                    }
                });
    }

    private static void payAllNow(final MainActivity a, final String monthKey) {
        final long now = System.currentTimeMillis();
        a.db.transaction(new Runnable() {
            @Override
            public void run() {
                for (FixedCost f : a.db.fixedCosts()) {
                    if (monthKey.equals(f.paidMonth)) {
                        continue;
                    }
                    long entryId = 0;
                    if (f.poolId > 0) {
                        entryId = a.db.addEntry("expense", f.amount, f.poolId, 0,
                                Categories.forFixed(a.db, f),
                                a.getString(R.string.auto_fixed_note, f.name), now);
                    }
                    a.db.markFixedPaid(f.id, monthKey, entryId);
                }
            }
        });
        Comp.haptic(a.getWindow().getDecorView());
        a.render();
    }
}
