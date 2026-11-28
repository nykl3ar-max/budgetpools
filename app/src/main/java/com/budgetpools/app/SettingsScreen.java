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

/** Settings. */
public class SettingsScreen {

    private static LinearLayout group(MainActivity a) {
        LinearLayout g = Ui.column(a);
        g.setBackground(Ui.shape(a, Ui.pal.surface, 14, Ui.pal.divider));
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
        t.setPadding(Ui.dp(a, 4), Ui.dp(a, 24), 0, Ui.dp(a, 8));
        parent.addView(t);
    }

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 28));

        col.addView(Ui.heading(a, a.getString(R.string.settings_title), 24));

        // General
        section(a, col, a.getString(R.string.settings_general));
        LinearLayout general = group(a);
        addRow(general, row(a, a.getString(R.string.settings_language),
                Prefs.german(a) ? "Deutsch" : "English", Ui.pal.muted,
                new View.OnClickListener() {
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
        addRow(general, row(a, a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)),
                Ui.pal.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Forms.monthStart(a);
                    }
                }));
        addRow(general, row(a, a.getString(R.string.settings_start_setup), "", Ui.pal.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startSetup(0);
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

        // Budget
        section(a, col, a.getString(R.string.settings_finance));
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
        View dot = Ui.dot(a, Prefs.totalColor(a), 16);
        colorRow.addView(dot);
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
        col.addView(budget);

        // Reminders
        section(a, col, a.getString(R.string.settings_reminders));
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

        // Data
        section(a, col, a.getString(R.string.settings_data));
        LinearLayout data = group(a);
        LinearLayout exportRow = Ui.column(a);
        exportRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        exportRow.addView(Ui.text(a, a.getString(R.string.settings_export), 15, Ui.pal.text, false));
        TextView exportDesc = Ui.muted(a, a.getString(R.string.settings_export_desc), 12);
        exportDesc.setPadding(0, Ui.dp(a, 4), 0, 0);
        exportRow.addView(exportDesc);
        exportRow.setClickable(true);
        exportRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Backup.export(a);
            }
        });
        addRow(data, exportRow);

        LinearLayout csvRow = Ui.column(a);
        csvRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        csvRow.addView(Ui.text(a, a.getString(R.string.settings_csv), 15, Ui.pal.text, false));
        TextView csvDesc = Ui.muted(a, a.getString(R.string.settings_csv_desc), 12);
        csvDesc.setPadding(0, Ui.dp(a, 4), 0, 0);
        csvRow.addView(csvDesc);
        csvRow.setClickable(true);
        csvRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Csv.export(a);
            }
        });
        addRow(data, csvRow);

        LinearLayout importRow = Ui.column(a);
        importRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        importRow.addView(Ui.text(a, a.getString(R.string.settings_import), 15, Ui.pal.text, false));
        TextView importDesc = Ui.muted(a, a.getString(R.string.settings_import_desc), 12);
        importDesc.setPadding(0, Ui.dp(a, 4), 0, 0);
        importRow.addView(importDesc);
        importRow.setClickable(true);
        importRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Backup.importBackup(a);
            }
        });
        addRow(data, importRow);

        LinearLayout resetRow = Ui.column(a);
        resetRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        resetRow.addView(Ui.text(a, a.getString(R.string.settings_reset), 15, Ui.pal.danger, false));
        TextView resetDesc = Ui.muted(a, a.getString(R.string.settings_reset_desc), 12);
        resetDesc.setPadding(0, Ui.dp(a, 4), 0, 0);
        resetRow.addView(resetDesc);
        resetRow.setClickable(true);
        resetRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset(a);
            }
        });
        addRow(data, resetRow);
        col.addView(data);

        // About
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

        LinearLayout updateRow = Ui.column(a);
        updateRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        updateRow.addView(Ui.text(a, a.getString(R.string.settings_check_update), 15,
                Ui.pal.text, false));
        TextView updateDesc = Ui.muted(a, a.getString(R.string.settings_update_desc), 12);
        updateDesc.setPadding(0, Ui.dp(a, 4), 0, 0);
        updateRow.addView(updateDesc);
        updateRow.setClickable(true);
        updateRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UpdateChecker.check(a);
            }
        });
        addRow(about, updateRow);
        col.addView(about);

        scroll.addView(col);
        return scroll;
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
