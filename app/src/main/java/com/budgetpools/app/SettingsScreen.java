package com.budgetpools.app;

import android.app.KeyguardManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Settings in three short pages instead of one long wall. */
public class SettingsScreen {

    static final int PAGE_ROOT = 0;
    static final int PAGE_GENERAL = 1;
    static final int PAGE_PLAN = 2;
    static final int PAGE_DATA = 3;
    static final int PAGE_WIDGETS = 4;

    private static LinearLayout group(MainActivity a) {
        LinearLayout g = Ui.column(a);
        g.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.line));
        return g;
    }

    private static void addRow(LinearLayout g, View row) {
        if (g.getChildCount() > 0) {
            g.addView(Ui.hline(g.getContext()));
        }
        g.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static View row(MainActivity a, String label, String value,
                            int labelColor, View.OnClickListener click) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(a, 14), Ui.dp(a, 15), Ui.dp(a, 14), Ui.dp(a, 15));
        r.addView(Ui.text(a, label, 15, labelColor, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = Ui.text(a, value, 13, Ui.pal.muted, false);
            v.setPadding(Ui.dp(a, 10), 0, 0, 0);
            r.addView(v);
        }
        if (click != null) {
            r.setClickable(true);
            r.setOnClickListener(click);
            Motion.press(r);
        }
        return r;
    }

    private static View switchRow(MainActivity a, String label, String description,
                                  boolean checked, CompoundButton.OnCheckedChangeListener l) {
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, label, 15, Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(a);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(l);
        head.addView(sw);
        col.addView(head);
        if (description != null) {
            TextView desc = Ui.muted(a, description, 12);
            desc.setPadding(0, Ui.dp(a, 4), 0, 0);
            col.addView(desc);
        }
        return col;
    }

    private static void section(MainActivity a, LinearLayout parent, String label) {
        TextView t = Ui.sectionLabel(a, label);
        t.setPadding(Ui.dp(a, 4), Ui.dp(a, 20), 0, Ui.dp(a, 8));
        parent.addView(t);
    }

    private static LinearLayout page(MainActivity a, ScrollView scroll) {
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 32));
        scroll.addView(col);
        return col;
    }

    private static void header(final MainActivity a, LinearLayout col, String title,
                               boolean back) {
        if (back) {
            col.addView(Ui.link(a, "‹  " + a.getString(R.string.settings_title), Ui.pal.accent,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.openSettingsPage(PAGE_ROOT);
                        }
                    }));
            TextView t = Ui.heading(a, title, 24);
            t.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 16));
            col.addView(t);
        } else {
            col.addView(Ui.heading(a, title, 26));
            col.addView(Ui.spacer(a, 16));
        }
    }

    static View build(final MainActivity a, int page) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        if (page == PAGE_WIDGETS) {
            return WidgetSettingsScreen.build(a);
        }

        LinearLayout col = page(a, scroll);
        if (page == PAGE_GENERAL) {
            header(a, col, a.getString(R.string.settings_general), true);
            general(a, col);
        } else if (page == PAGE_PLAN) {
            header(a, col, a.getString(R.string.settings_plan), true);
            plan(a, col);
        } else if (page == PAGE_DATA) {
            header(a, col, a.getString(R.string.settings_data_app), true);
            data(a, col);
        } else {
            header(a, col, a.getString(R.string.settings_title), false);
            root(a, col);
        }
        return scroll;
    }

    // ----------------------------------------------------------------- root

    private static void root(final MainActivity a, LinearLayout col) {
        String name = Prefs.name(a).trim();
        String sub = name.isEmpty() ? a.getString(R.string.settings_name_none) : name;
        col.addView(Ui.muted(a, a.getString(R.string.settings_root_hint), 13));
        col.addView(Ui.spacer(a, 16));

        LinearLayout nav = group(a);
        addRow(nav, navRow(a, Ui.Glyph.SLIDERS, a.getString(R.string.settings_general), sub,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettingsPage(PAGE_GENERAL);
                    }
                }));
        addRow(nav, navRow(a, Ui.Glyph.WALLET, a.getString(R.string.settings_plan),
                a.getString(R.string.settings_plan_sub), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettingsPage(PAGE_PLAN);
                    }
                }));
        addRow(nav, navRow(a, Ui.Glyph.GRID, a.getString(R.string.settings_data_app),
                a.getString(R.string.settings_data_sub), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettingsPage(PAGE_DATA);
                    }
                }));
        col.addView(nav);

        TextView version = Ui.muted(a, "Budgetpools · v" + BuildConfig.VERSION_NAME, 12);
        version.setPadding(Ui.dp(a, 4), Ui.dp(a, 24), 0, 0);
        col.addView(version);
    }

    private static View navRow(MainActivity a, int glyph, String title, String subtitle,
                               View.OnClickListener click) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        r.addView(Ui.glyph(a, glyph, 20, Ui.pal.muted));
        LinearLayout text = Ui.column(a);
        text.setPadding(Ui.dp(a, 12), 0, 0, 0);
        text.addView(Ui.text(a, title, 15, Ui.pal.text, true));
        TextView s = Ui.muted(a, subtitle, 12);
        s.setPadding(0, Ui.dp(a, 3), 0, 0);
        text.addView(s);
        r.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(Ui.text(a, "›", 20, Ui.pal.faint, false));
        r.setClickable(true);
        r.setOnClickListener(click);
        Motion.press(r);
        return r;
    }

    // -------------------------------------------------------------- general

    private static void general(final MainActivity a, LinearLayout col) {
        LinearLayout general = group(a);
        String langValue = "de".equals(Prefs.lang(a)) ? "Deutsch"
                : "pl".equals(Prefs.lang(a)) ? "Polski" : "English";
        addRow(general, row(a, a.getString(R.string.settings_language), langValue,
                Ui.pal.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.language(a);
                    }
                }));
        String nameValue = Prefs.name(a).trim().isEmpty()
                ? a.getString(R.string.settings_name_none) : Prefs.name(a).trim();
        addRow(general, row(a, a.getString(R.string.settings_name), nameValue, Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.name(a);
                    }
                }));
        addRow(general, row(a, a.getString(R.string.settings_currency),
                Money.code() + "  " + Money.symbol(Money.code()), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.currency(a, null);
                    }
                }));
        String themeValue;
        if ("light".equals(Prefs.theme(a))) {
            themeValue = a.getString(R.string.settings_theme_light);
        } else if ("dark".equals(Prefs.theme(a))) {
            themeValue = a.getString(R.string.settings_theme_dark);
        } else {
            themeValue = a.getString(R.string.settings_theme_system);
        }
        addRow(general, row(a, a.getString(R.string.settings_theme), themeValue, Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.theme(a);
                    }
                }));
        addRow(general, accentRow(a));
        addRow(general, switchRow(a, a.getString(R.string.settings_compact),
                a.getString(R.string.settings_compact_desc), Prefs.compact(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setCompact(a, isChecked);
                        a.recreate();
                    }
                }));
        addRow(general, row(a, a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)),
                Ui.pal.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.monthStart(a);
                    }
                }));
        addRow(general, switchRow(a, a.getString(R.string.settings_applock),
                a.getString(R.string.settings_applock_desc), Prefs.lock(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        if (isChecked) {
                            KeyguardManager km = (KeyguardManager) a.getSystemService(
                                    Context.KEYGUARD_SERVICE);
                            if (km == null || !km.isDeviceSecure()) {
                                a.toast(a.getString(R.string.lock_no_credential));
                                buttonView.setChecked(false);
                                return;
                            }
                        }
                        Prefs.setLock(a, isChecked);
                    }
                }));
        col.addView(general);
    }

    private static View accentRow(final MainActivity a) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        r.addView(Ui.text(a, a.getString(R.string.settings_accent), 15, Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout dots = Ui.row(a);
        for (int i = 0; i < Tokens.ACCENT_KEYS.length; i++) {
            final int index = i;
            View dot = new View(a);
            boolean active = Prefs.accent(a) == i;
            android.graphics.drawable.GradientDrawable shape = Ui.circle(
                    Tokens.accent(i, Ui.dark));
            if (active) {
                shape.setStroke(Ui.dp(a, 2), Ui.pal.text);
            }
            dot.setBackground(shape);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Ui.dp(a, 24), Ui.dp(a, 24));
            params.leftMargin = Ui.dp(a, 10);
            dot.setLayoutParams(params);
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setAccent(a, index);
                    Ui.applyAccent(index);
                    a.recreate();
                }
            });
            dots.addView(dot);
        }
        r.addView(dots);
        return r;
    }

    // ------------------------------------------------------------------ plan

    private static void plan(final MainActivity a, LinearLayout col) {
        LinearLayout budget = group(a);
        boolean fixedIncome = "fixed".equals(Prefs.incomeMode(a));
        String incomeValue = fixedIncome
                ? a.getString(R.string.settings_income_fixed) + " - "
                + Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual);
        addRow(budget, row(a, a.getString(R.string.settings_income), incomeValue, Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.income(a);
                    }
                }));
        addRow(budget, row(a, a.getString(R.string.settings_custom_home),
                a.getString(R.string.settings_custom_home_value), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettingsPage(PAGE_WIDGETS);
                    }
                }));
        addRow(budget, switchRow(a, a.getString(R.string.cash_title),
                a.getString(R.string.settings_cash_desc), Prefs.cashEnabled(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setCashEnabled(a, isChecked);
                        if (!isChecked) {
                            a.toast(a.getString(R.string.settings_cash_off_hint));
                        }
                        a.render();
                    }
                }));
        addRow(budget, switchRow(a, a.getString(R.string.settings_rollover),
                a.getString(R.string.settings_rollover_desc), Prefs.rolloverGlobal(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setRolloverGlobal(a, isChecked);
                        a.render();
                    }
                }));
        LinearLayout colorRow = Ui.row(a);
        colorRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 15), Ui.dp(a, 14), Ui.dp(a, 15));
        colorRow.addView(Ui.text(a, a.getString(R.string.settings_total_color), 15,
                        Ui.pal.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        colorRow.addView(Ui.dot(a, Prefs.totalColor(a), 16));
        colorRow.setClickable(true);
        colorRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Forms.totalColor(a);
            }
        });
        addRow(budget, colorRow);
        addRow(budget, row(a, a.getString(R.string.settings_categories), "", Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openCategories();
                    }
                }));
        addRow(budget, row(a, a.getString(R.string.settings_start_setup), "", Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startSetup(0);
                    }
                }));
        col.addView(budget);
    }

    // ------------------------------------------------------------------ data

    private static void data(final MainActivity a, LinearLayout col) {
        LinearLayout reminders = group(a);
        addRow(reminders, switchRow(a, a.getString(R.string.settings_remind_fixed),
                a.getString(R.string.settings_remind_fixed_desc), Prefs.remindFixed(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setRemindFixed(a, isChecked);
                        if (isChecked) {
                            a.requestNotificationPermission();
                        }
                        Reminders.schedule(a);
                    }
                }));
        addRow(reminders, switchRow(a, a.getString(R.string.settings_remind_daily),
                a.getString(R.string.settings_remind_daily_desc), Prefs.remindDaily(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setRemindDaily(a, isChecked);
                        if (isChecked) {
                            a.requestNotificationPermission();
                        }
                        Reminders.schedule(a);
                    }
                }));
        col.addView(reminders);

        section(a, col, a.getString(R.string.settings_backup));
        LinearLayout backup = group(a);
        addRow(backup, blockRow(a, a.getString(R.string.settings_export),
                a.getString(R.string.settings_export_desc), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.export(a);
                    }
                }));
        addRow(backup, blockRow(a, a.getString(R.string.settings_import),
                a.getString(R.string.settings_import_desc), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.importBackup(a);
                    }
                }));
        addRow(backup, blockRow(a, a.getString(R.string.settings_csv),
                a.getString(R.string.settings_csv_desc), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Csv.export(a);
                    }
                }));
        col.addView(backup);

        section(a, col, a.getString(R.string.settings_about));
        LinearLayout about = group(a);
        addRow(about, row(a, a.getString(R.string.settings_version),
                "v" + BuildConfig.VERSION_NAME, Ui.pal.muted, null));
        final LinearLayout intervalRow = Ui.column(a);
        intervalRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        intervalRow.addView(Ui.text(a, a.getString(R.string.settings_update_interval), 15,
                Ui.pal.text, false));
        final TextView intervalValue = Ui.muted(a,
                intervalLabel(a, Prefs.updateInterval(a)), 12);
        intervalValue.setPadding(0, Ui.dp(a, 4), 0, 0);
        intervalRow.addView(intervalValue);
        intervalRow.setClickable(true);
        intervalRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String[] codes = {"daily", "weekly", "monthly", "never"};
                String[] labels = {
                        a.getString(R.string.update_daily),
                        a.getString(R.string.update_weekly),
                        a.getString(R.string.update_monthly),
                        a.getString(R.string.update_never)
                };
                String current = Prefs.updateInterval(a);
                int selected = 1;
                for (int i = 0; i < codes.length; i++) {
                    if (codes[i].equals(current)) {
                        selected = i;
                    }
                }
                Dlg.choose(a, a.getString(R.string.settings_update_interval), labels, selected,
                        new Dlg.IndexResult() {
                            @Override
                            public void onIndex(int index) {
                                Prefs.setUpdateInterval(a, codes[index]);
                                Prefs.setUpdateLastCheck(a, 0);
                                intervalValue.setText(intervalLabel(a, codes[index]));
                                if (!"never".equals(codes[index])) {
                                    a.requestNotificationPermission();
                                }
                            }
                        });
            }
        });
        addRow(about, intervalRow);
        addRow(about, blockRow(a, a.getString(R.string.settings_check_update),
                a.getString(R.string.settings_update_desc), Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        UpdateChecker.check(a);
                    }
                }));
        col.addView(about);

        section(a, col, a.getString(R.string.settings_danger));
        LinearLayout danger = group(a);
        addRow(danger, blockRow(a, a.getString(R.string.settings_reset),
                a.getString(R.string.settings_reset_desc), Ui.pal.danger,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmReset(a);
                    }
                }));
        col.addView(danger);
    }

    private static View blockRow(MainActivity a, String title, String description,
                                 int color, View.OnClickListener click) {
        LinearLayout r = Ui.column(a);
        r.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        r.addView(Ui.text(a, title, 15, color, false));
        TextView desc = Ui.muted(a, description, 12);
        desc.setPadding(0, Ui.dp(a, 4), 0, 0);
        r.addView(desc);
        r.setClickable(true);
        r.setOnClickListener(click);
        Motion.press(r);
        return r;
    }

    private static String intervalLabel(MainActivity a, String value) {
        if ("daily".equals(value)) {
            return a.getString(R.string.update_daily);
        }
        if ("monthly".equals(value)) {
            return a.getString(R.string.update_monthly);
        }
        if ("never".equals(value)) {
            return a.getString(R.string.update_never);
        }
        return a.getString(R.string.update_weekly);
    }

    private static void confirmReset(final MainActivity a) {
        Dlg.confirm(a, a.getString(R.string.reset_title), a.getString(R.string.reset_body),
                a.getString(R.string.reset_confirm), new Dlg.Action() {
                    @Override
                    public void run() {
                        Dlg.confirm(a, a.getString(R.string.reset_title),
                                a.getString(R.string.reset_second),
                                a.getString(R.string.reset_confirm), new Dlg.Action() {
                                    @Override
                                    public void run() {
                                        a.db.resetFinancialData();
                                        a.toast(a.getString(R.string.reset_done));
                                        a.render();
                                    }
                                });
                    }
                });
    }
}
