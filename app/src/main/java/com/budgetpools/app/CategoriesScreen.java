package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Preset and own categories. */
public class CategoriesScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 28));

        col.addView(Ui.link(a, a.getString(R.string.action_back), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.categoriesOpen = false;
                        a.render();
                    }
                }));
        col.addView(Ui.heading(a, a.getString(R.string.categories_title), 24));

        TextView hint = Ui.muted(a, a.getString(R.string.categories_hint), 12);
        hint.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 16));
        col.addView(hint);

        List<Category> presets = new ArrayList<>();
        List<Category> own = new ArrayList<>();
        for (Category c : a.db.categories(true)) {
            if (c.presetKey != null) {
                presets.add(c);
            } else {
                own.add(c);
            }
        }

        col.addView(Ui.sectionLabel(a, a.getString(R.string.categories_presets)));
        LinearLayout presetGroup = Ui.column(a);
        presetGroup.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
        for (int i = 0; i < presets.size(); i++) {
            final Category c = presets.get(i);
            if (i > 0) {
                presetGroup.addView(Ui.hline(a));
            }
            LinearLayout row = Ui.row(a);
            row.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
            row.addView(Ui.text(a, c.name(Prefs.german(a)), 15, Ui.pal.text, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView action = Ui.link(a,
                    c.hidden ? a.getString(R.string.action_show) : a.getString(R.string.action_hide),
                    c.hidden ? Ui.pal.good : Ui.pal.muted, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            c.hidden = !c.hidden;
                            a.db.updateCategory(c);
                            a.render();
                        }
                    });
            row.addView(action);
            presetGroup.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams presetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        presetParams.topMargin = Ui.dp(a, 8);
        col.addView(presetGroup, presetParams);

        col.addView(Ui.sectionLabel(a, a.getString(R.string.categories_custom)));
        LinearLayout ownGroup = Ui.column(a);
        ownGroup.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
        if (own.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.categories_empty), 13);
            empty.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
            ownGroup.addView(empty);
        }
        for (int i = 0; i < own.size(); i++) {
            final Category c = own.get(i);
            if (i > 0) {
                ownGroup.addView(Ui.hline(a));
            }
            LinearLayout row = Ui.row(a);
            row.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
            row.addView(Ui.text(a, c.name(Prefs.german(a)), 15, Ui.pal.text, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.link(a, a.getString(R.string.action_edit), Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Forms.category(a, c);
                        }
                    }));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Forms.category(a, c);
                }
            });
            ownGroup.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams ownParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ownParams.topMargin = Ui.dp(a, 8);
        col.addView(ownGroup, ownParams);

        TextView newButton = Ui.buttonPrimary(a, a.getString(R.string.categories_new),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.category(a, null);
                    }
                });
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        newParams.topMargin = Ui.dp(a, 18);
        col.addView(newButton, newParams);

        scroll.addView(col);
        return scroll;
    }
}
