package com.budgetpools.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** Lets the user choose and order the blocks of the custom home layout. */
public class HomeWidgetsPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);

        LinearLayout back = Comp.row(a);
        back.addView(Comp.link(a, "\u2039  " + a.getString(R.string.action_back), Theme.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.closeHomeWidgets();
                    }
                }));
        col.addView(back);

        TextView title = Comp.title(a, a.getString(R.string.widgets_title));
        title.setPadding(0, Theme.dp(a, 6), 0, 0);
        col.addView(title);

        TextView hint = Comp.muted(a, a.getString(R.string.widgets_hint), 12);
        hint.setLineSpacing(Theme.dp(a, 3), 1f);
        hint.setPadding(0, Theme.dp(a, 8), 0, 0);
        col.addView(hint);

        List<HomeWidgets.Item> items = HomeWidgets.load(a);

        // A compact order summary of the tiles that are switched on. Cash that
        // is globally off stays listed as unavailable instead of disappearing.
        LinearLayout preview = Comp.card(a);
        preview.setPadding(Theme.dp(a, 18), Theme.dp(a, 16),
                Theme.dp(a, 18), Theme.dp(a, 16));
        preview.addView(Comp.section(a, a.getString(R.string.widgets_preview)));
        StringBuilder summary = new StringBuilder();
        for (HomeWidgets.Item item : items) {
            if (!item.enabled) {
                continue;
            }
            if (summary.length() > 0) {
                summary.append("  \u00B7  ");
            }
            summary.append(item.widget.label(a));
            if (!HomeWidgets.isVisible(a, item.widget)) {
                summary.append(' ').append(a.getString(R.string.widgets_unavailable_suffix));
            }
        }
        String previewValue = summary.length() > 0 ? summary.toString()
                : a.getString(R.string.widgets_none);
        TextView previewText = Comp.text(a, previewValue,
                13, summary.length() == 0 ? Theme.muted : Theme.text, false);
        previewText.setLineSpacing(Theme.dp(a, 4), 1f);
        previewText.setMinLines(2);
        previewText.setPadding(0, Theme.dp(a, 10), 0, 0);
        preview.addView(previewText);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewParams.topMargin = Theme.dp(a, 16);
        col.addView(preview, previewParams);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.widgets_order), null, null));
        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                card.addView(Comp.divider(a));
            }
            card.addView(widgetRow(a, items.get(i), i, items.size()));
        }
        col.addView(card);

        TextView reset = Comp.secondary(a, a.getString(R.string.widgets_reset),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        HomeWidgets.reset(a);
                        Prefs.setHomeLayout(a, HomeLayout.CUSTOM.key);
                        a.toast(a.getString(R.string.widgets_reset_done));
                        a.render();
                    }
                });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetParams.topMargin = Theme.dp(a, 18);
        col.addView(reset, resetParams);

        TextView note = Comp.muted(a, a.getString(R.string.widgets_active_layout), 11);
        note.setPadding(0, Theme.dp(a, 10), 0, 0);
        col.addView(note);

        ScrollView scroll = Comp.page(a, col);
        return scroll;
    }

    private static View widgetRow(final MainActivity a, final HomeWidgets.Item item,
                                  final int index, final int total) {
        boolean cashOff = item.widget == HomeWidget.CASH && !Prefs.cashEnabled(a);
        LinearLayout row = Comp.row(a);
        row.setMinimumHeight(Theme.dp(a, 76));
        row.setPadding(Theme.dp(a, 4), Theme.dp(a, 8), Theme.dp(a, 8), Theme.dp(a, 8));

        row.addView(orderButton(a, "\u2191", R.string.widgets_up,
                index > 0, item.widget, -1));
        row.addView(orderButton(a, "\u2193", R.string.widgets_down,
                index < total - 1, item.widget, 1));

        LinearLayout labels = Comp.col(a);
        labels.setPadding(Theme.dp(a, 6), 0, Theme.dp(a, 6), 0);
        TextView name = Comp.text(a, item.widget.label(a), 14,
                item.enabled && !cashOff ? Theme.text : Theme.muted, true);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(name);
        TextView desc = Comp.muted(a, cashOff
                ? a.getString(R.string.widget_cash_disabled)
                : item.widget.description(a), 11.5f);
        desc.setLineSpacing(Theme.dp(a, 2), 1f);
        desc.setPadding(0, Theme.dp(a, 3), 0, 0);
        labels.addView(desc);
        row.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = Comp.switchView(a, item.enabled,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        HomeWidgets.toggle(a, item.widget);
                        activateCustom(a);
                    }
                });
        toggle.setEnabled(!cashOff);
        toggle.setContentDescription(item.widget.label(a));
        toggle.setMinimumHeight(Theme.dp(a, 48));
        toggle.setMinimumWidth(Theme.dp(a, 48));
        row.addView(toggle);

        // The label is the real toggle target; the switch itself is only 47dp wide.
        labels.setClickable(!cashOff);
        if (!cashOff) {
            labels.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HomeWidgets.toggle(a, item.widget);
                    activateCustom(a);
                }
            });
            Comp.press(labels);
        }
        return row;
    }

    private static TextView orderButton(final MainActivity a, String glyph, int description,
                                        boolean enabled, final HomeWidget widget,
                                        final int delta) {
        TextView button = Comp.text(a, glyph, 18,
                enabled ? Theme.text : Theme.faint, true);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(Theme.dp(a, 48));
        button.setMinHeight(Theme.dp(a, 48));
        button.setContentDescription(a.getString(description) + ": " + widget.label(a));
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.3f);
        if (enabled) {
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HomeWidgets.move(a, widget, delta);
                    activateCustom(a);
                }
            });
            Comp.press(button);
        }
        return button;
    }

    private static void activateCustom(MainActivity a) {
        Prefs.setHomeLayout(a, HomeLayout.CUSTOM.key);
        a.render();
    }
}
