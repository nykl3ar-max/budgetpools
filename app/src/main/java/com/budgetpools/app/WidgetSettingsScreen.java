package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Reorder and toggle the start screen widgets. */
public class WidgetSettingsScreen {

    private static final String[] ALL = {
            "overview", "actions", "pools", "tasks", "cash", "activity"
    };

    static String label(MainActivity a, String key) {
        if ("overview".equals(key)) {
            return a.getString(R.string.widget_overview);
        }
        if ("actions".equals(key)) {
            return a.getString(R.string.widget_actions);
        }
        if ("pools".equals(key)) {
            return a.getString(R.string.widget_pools);
        }
        if ("tasks".equals(key)) {
            return a.getString(R.string.widget_tasks);
        }
        if ("cash".equals(key)) {
            return a.getString(R.string.widget_cash);
        }
        return a.getString(R.string.widget_activity);
    }

    static String description(MainActivity a, String key) {
        if ("overview".equals(key)) {
            return a.getString(R.string.widget_overview_desc);
        }
        if ("actions".equals(key)) {
            return a.getString(R.string.widget_actions_desc);
        }
        if ("pools".equals(key)) {
            return a.getString(R.string.widget_pools_desc);
        }
        if ("tasks".equals(key)) {
            return a.getString(R.string.widget_tasks_desc);
        }
        if ("cash".equals(key)) {
            return a.getString(R.string.widget_cash_desc);
        }
        return a.getString(R.string.widget_activity_desc);
    }

    static List<String> ordered(MainActivity a) {
        List<String> list = new ArrayList<String>();
        for (String part : Prefs.startWidgets(a).split(",")) {
            String key = part.trim();
            if (Arrays.asList(ALL).contains(key) && !list.contains(key)) {
                list.add(key);
            }
        }
        for (String key : ALL) {
            if (!list.contains(key)) {
                list.add(key);
            }
        }
        return list;
    }

    static boolean enabled(MainActivity a, String key) {
        return Arrays.asList(Prefs.startWidgets(a).split(",")).contains(key);
    }

    private static void save(MainActivity a, List<String> order, List<String> enabled) {
        StringBuilder csv = new StringBuilder();
        for (String key : order) {
            if (enabled.contains(key)) {
                if (csv.length() > 0) {
                    csv.append(',');
                }
                csv.append(key);
            }
        }
        Prefs.setStartWidgets(a, csv.length() == 0 ? "" : csv.toString());
    }

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 32));

        col.addView(Ui.link(a, "‹  " + a.getString(R.string.settings_plan), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettingsPage(SettingsScreen.PAGE_PLAN);
                    }
                }));
        TextView title = Ui.heading(a, a.getString(R.string.settings_custom_home), 24);
        title.setPadding(0, Ui.dp(a, 10), 0, 0);
        col.addView(title);
        TextView hint = Ui.muted(a, a.getString(R.string.widgets_hint), 12);
        hint.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 14));
        col.addView(hint);

        final List<String> order = ordered(a);
        final List<String> enabled = new ArrayList<String>();
        for (String part : Prefs.startWidgets(a).split(",")) {
            String key = part.trim();
            if (!key.isEmpty()) {
                enabled.add(key);
            }
        }

        // Live preview of the current order.
        LinearLayout preview = Ui.column(a);
        preview.setBackground(Ui.shape(a, Ui.pal.bg, 14, Ui.pal.line));
        preview.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        TextView previewLabel = Ui.sectionLabel(a, a.getString(R.string.widgets_preview));
        preview.addView(previewLabel);
        if (enabled.isEmpty()) {
            TextView empty = Ui.muted(a, a.getString(R.string.widgets_empty), 12);
            empty.setPadding(0, Ui.dp(a, 8), 0, 0);
            preview.addView(empty);
        }
        for (String key : order) {
            if (!enabled.contains(key)) {
                continue;
            }
            LinearLayout bar = Ui.row(a);
            bar.setPadding(0, Ui.dp(a, 6), 0, 0);
            bar.setBackground(Ui.shape(a, Ui.pal.surface, 8, null));
            bar.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
            bar.addView(Ui.text(a, label(a, key), 12, Ui.pal.text, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            bar.addView(Ui.text(a, "⋮⋮", 11, Ui.pal.faint, false));
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            barParams.topMargin = Ui.dp(a, 6);
            preview.addView(bar, barParams);
        }
        col.addView(preview);
        col.addView(Ui.spacer(a, 16));

        LinearLayout list = Ui.column(a);
        list.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.line));
        for (int i = 0; i < order.size(); i++) {
            final String key = order.get(i);
            if (i > 0) {
                list.addView(Ui.hline(a));
            }
            LinearLayout row = Ui.row(a);
            row.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));

            LinearLayout text = Ui.column(a);
            text.addView(Ui.text(a, label(a, key), 15, Ui.pal.text, false));
            TextView desc = Ui.muted(a, description(a, key), 11);
            desc.setPadding(0, Ui.dp(a, 3), 0, 0);
            text.addView(desc);
            row.addView(text, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Switch sw = new Switch(a);
            sw.setChecked(enabled.contains(key));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                    if (checked) {
                        if (!enabled.contains(key)) {
                            enabled.add(key);
                        }
                    } else {
                        enabled.remove(key);
                    }
                    save(a, order, enabled);
                    a.render();
                }
            });
            row.addView(sw);

            final int index = i;
            LinearLayout arrows = Ui.column(a);
            TextView up = Ui.text(a, "▲", 11,
                    i == 0 ? Ui.pal.faint : Ui.pal.muted, false);
            up.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4));
            if (i > 0) {
                up.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        swap(order, index, index - 1);
                        save(a, order, enabled);
                        a.render();
                    }
                });
            }
            arrows.addView(up);
            TextView down = Ui.text(a, "▼", 11,
                    i == order.size() - 1 ? Ui.pal.faint : Ui.pal.muted, false);
            down.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4));
            if (i < order.size() - 1) {
                down.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        swap(order, index, index + 1);
                        save(a, order, enabled);
                        a.render();
                    }
                });
            }
            arrows.addView(down);
            row.addView(arrows);
            list.addView(row);
        }
        col.addView(list);

        TextView reset = Ui.link(a, a.getString(R.string.widgets_reset), Ui.pal.accent,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setStartWidgets(a, Prefs.DEFAULT_WIDGETS);
                        a.render();
                    }
                });
        reset.setPadding(Ui.dp(a, 4), Ui.dp(a, 18), 0, 0);
        col.addView(reset);

        scroll.addView(col);
        return scroll;
    }

    private static void swap(List<String> list, int a, int b) {
        String tmp = list.get(a);
        list.set(a, list.get(b));
        list.set(b, tmp);
    }
}
