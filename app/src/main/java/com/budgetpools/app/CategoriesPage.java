package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Preset and own categories, each row one tap away from editing. */
public class CategoriesPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);

        LinearLayout back = Comp.row(a);
        back.setPadding(0, 0, 0, 0);
        back.addView(Comp.link(a, "\u2039  " + a.getString(R.string.action_back), Theme.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.categoriesOpen = false;
                        a.render();
                    }
                }));
        col.addView(back);
        col.addView(Comp.title(a, a.getString(R.string.categories_title)));

        TextView hint = Comp.muted(a, a.getString(R.string.categories_hint), 12);
        hint.setPadding(0, Theme.dp(a, 8), 0, 0);
        col.addView(hint);

        LinearLayout kindRow = Comp.row(a);
        kindRow.setPadding(0, Theme.dp(a, 14), 0, 0);
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipParams.rightMargin = Theme.dp(a, 8);
        kindRow.addView(Comp.chip(a, a.getString(R.string.records_filter_expenses),
                "expense".equals(a.categoriesKind), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.categoriesKind = "expense";
                        a.render();
                    }
                }), chipParams);
        kindRow.addView(Comp.chip(a, a.getString(R.string.records_filter_income),
                "income".equals(a.categoriesKind), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.categoriesKind = "income";
                        a.render();
                    }
                }));
        col.addView(kindRow);

        List<Category> presets = new ArrayList<Category>();
        List<Category> own = new ArrayList<Category>();
        for (Category c : a.db.categories(a.categoriesKind, true)) {
            if (c.presetKey != null) {
                presets.add(c);
            } else {
                own.add(c);
            }
        }

        col.addView(Comp.sectionHeader(a, a.getString(R.string.categories_presets), null, null));
        LinearLayout presetCard = Comp.card(a);
        presetCard.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        for (int i = 0; i < presets.size(); i++) {
            final Category c = presets.get(i);
            if (i > 0) {
                presetCard.addView(Comp.divider(a));
            }
            LinearLayout row = Comp.row(a);
            row.setMinimumHeight(Theme.dp(a, 52));
            row.setPadding(Theme.dp(a, 12), Theme.dp(a, 10), Theme.dp(a, 8), Theme.dp(a, 10));
            TextView name = Comp.text(a, c.displayName(a), 15,
                    c.hidden ? Theme.faint : Theme.text, false);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Comp.link(a, a.getString(c.hidden
                            ? R.string.action_show : R.string.action_hide),
                    c.hidden ? Theme.accent : Theme.muted, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            c.hidden = !c.hidden;
                            a.db.updateCategory(c);
                            a.render();
                        }
                    }));
            presetCard.addView(row);
        }
        col.addView(presetCard);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.categories_custom), null, null));
        LinearLayout ownCard = Comp.card(a);
        ownCard.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        if (own.isEmpty()) {
            TextView empty = Comp.muted(a, a.getString(R.string.categories_empty), 13);
            empty.setPadding(Theme.dp(a, 12), Theme.dp(a, 12), Theme.dp(a, 12), Theme.dp(a, 12));
            ownCard.addView(empty);
        }
        for (int i = 0; i < own.size(); i++) {
            final Category c = own.get(i);
            if (i > 0) {
                ownCard.addView(Comp.divider(a));
            }
            ownCard.addView(Comp.setting(a, c.displayName(a), null,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Sheets.category(a, c);
                        }
                    }));
        }
        col.addView(ownCard);

        TextView add = Comp.primary(a, a.getString(R.string.categories_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.category(a, null, a.categoriesKind);
                    }
                });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = Theme.dp(a, 18);
        col.addView(add, addParams);

        return Comp.page(a, col);
    }
}
