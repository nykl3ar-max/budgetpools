package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Preset and own categories with colour marks and a visibility switch. */
public class CategoriesPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);

        LinearLayout back = Comp.row(a);
        back.addView(Comp.link(a, "\u2039  " + a.getString(R.string.action_back), Theme.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.categoriesOpen = false;
                        a.render();
                    }
                }));
        col.addView(back);

        TextView title = Comp.title(a, a.getString(R.string.categories_title));
        title.setPadding(0, Theme.dp(a, 6), 0, 0);
        col.addView(title);

        TextView hint = Comp.muted(a, a.getString(R.string.categories_hint), 12);
        hint.setPadding(0, Theme.dp(a, 8), 0, 0);
        col.addView(hint);

        String[] kinds = {
                a.getString(R.string.records_filter_expenses),
                a.getString(R.string.records_filter_income)
        };
        Comp.Segment segment = new Comp.Segment(a, kinds,
                "expense".equals(a.categoriesKind) ? 0 : 1,
                new Comp.Segment.OnSelect() {
                    @Override
                    public void onSelect(int index) {
                        a.categoriesKind = index == 0 ? "expense" : "income";
                        a.render();
                    }
                });
        LinearLayout.LayoutParams segmentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        segmentParams.topMargin = Theme.dp(a, 16);
        col.addView(segment, segmentParams);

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
        presetCard.setPadding(Theme.dp(a, 8), Theme.dp(a, 2), Theme.dp(a, 8), Theme.dp(a, 2));
        for (int i = 0; i < presets.size(); i++) {
            final Category c = presets.get(i);
            if (i > 0) {
                presetCard.addView(Comp.divider(a));
            }
            presetCard.addView(categoryRow(a, c, false));
        }
        col.addView(presetCard);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.categories_custom), null, null));
        if (own.isEmpty()) {
            LinearLayout empty = Comp.card(a);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Theme.dp(a, 20), Theme.dp(a, 20), Theme.dp(a, 20), Theme.dp(a, 20));
            TextView icon = Comp.iconBadge(a, "+", Theme.action, 44, 18, 14);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                    Theme.dp(a, 44), Theme.dp(a, 44));
            iconParams.gravity = Gravity.CENTER_HORIZONTAL;
            empty.addView(icon, iconParams);
            TextView text = Comp.muted(a, a.getString(R.string.categories_empty), 12);
            text.setGravity(Gravity.CENTER);
            text.setPadding(0, Theme.dp(a, 10), 0, 0);
            empty.addView(text);
            col.addView(empty);
        } else {
            LinearLayout ownCard = Comp.card(a);
            ownCard.setPadding(Theme.dp(a, 8), Theme.dp(a, 2), Theme.dp(a, 8), Theme.dp(a, 2));
            for (int i = 0; i < own.size(); i++) {
                if (i > 0) {
                    ownCard.addView(Comp.divider(a));
                }
                ownCard.addView(categoryRow(a, own.get(i), true));
            }
            col.addView(ownCard);
        }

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

        ScrollView scroll = Comp.page(a, col);
        Comp.fadeIn(col);
        return scroll;
    }

    private static View categoryRow(final MainActivity a, final Category c, boolean editable) {
        int color = Marks.categoryColor(c);
        LinearLayout row = Comp.row(a);
        row.setMinimumHeight(Theme.dp(a, 60));
        row.setPadding(Theme.dp(a, 8), Theme.dp(a, 10), Theme.dp(a, 8), Theme.dp(a, 10));

        // A quiet colour mark replaces the old monogram ("A Auto"): the name
        // already carries the meaning, the dot only keeps the identity.
        View dot = new View(a);
        android.graphics.drawable.GradientDrawable dotShape =
                new android.graphics.drawable.GradientDrawable();
        dotShape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dotShape.setColor(color);
        dot.setBackground(dotShape);
        dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(a, 8), Theme.dp(a, 8));
        dotParams.rightMargin = Theme.dp(a, 14);
        dotParams.gravity = Gravity.CENTER_VERTICAL;
        row.addView(dot, dotParams);

        LinearLayout text = Comp.col(a);
        TextView name = Comp.text(a, c.displayName(a), 15,
                c.hidden ? Theme.faint : Theme.text, false);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(name);
        if (c.hidden) {
            TextView note = Comp.muted(a, a.getString(R.string.categories_hidden), 11);
            note.setPadding(0, Theme.dp(a, 4), 0, 0);
            text.addView(note);
        }
        row.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        CompoundButton.OnCheckedChangeListener listener =
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        c.hidden = !checked;
                        a.db.updateCategory(c);
                        a.render();
                    }
                };
        row.addView(Comp.switchView(a, !c.hidden, listener));

        if (editable) {
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Sheets.category(a, c);
                }
            });
            Comp.press(row);
        }
        return row;
    }
}
