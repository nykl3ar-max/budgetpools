package com.budgetpools.app;

import android.app.KeyguardManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** One settings page, three groups, no detours. */
public class SettingsPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.title(a, a.getString(R.string.settings_title)));

        // ------------------------------------------------------------ general
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_general), null, null));
        LinearLayout general = Comp.card(a);
        general.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));

        String langValue = "de".equals(Prefs.lang(a)) ? "Deutsch"
                : "pl".equals(Prefs.lang(a)) ? "Polski" : "English";
        general.addView(Comp.setting(a, a.getString(R.string.settings_language), langValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.language(a);
                    }
                }));
        general.addView(Comp.divider(a));
        String nameValue = Prefs.name(a).trim().isEmpty()
                ? a.getString(R.string.settings_name_none) : Prefs.name(a).trim();
        general.addView(Comp.setting(a, a.getString(R.string.settings_name), nameValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.name(a);
                    }
                }));
        general.addView(Comp.divider(a));
        general.addView(Comp.setting(a, a.getString(R.string.settings_currency),
                Money.code() + "  " + Money.symbol(Money.code()),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.currency(a);
                    }
                }));
        general.addView(Comp.divider(a));
        String themeValue;
        if ("light".equals(Prefs.theme(a))) {
            themeValue = a.getString(R.string.settings_theme_light);
        } else if ("dark".equals(Prefs.theme(a))) {
            themeValue = a.getString(R.string.settings_theme_dark);
        } else {
            themeValue = a.getString(R.string.settings_theme_system);
        }
        general.addView(Comp.setting(a, a.getString(R.string.settings_theme), themeValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.theme(a);
                    }
                }));
        general.addView(Comp.divider(a));
        general.addView(accentRow(a));
        general.addView(Comp.divider(a));
        general.addView(Comp.setting(a, a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.monthStart(a);
                    }
                }));
        general.addView(Comp.divider(a));
        general.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_applock),
                a.getString(R.string.settings_applock_desc), Prefs.lock(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        if (checked) {
                            KeyguardManager km = (KeyguardManager) a.getSystemService(
                                    Context.KEYGUARD_SERVICE);
                            if (km == null || !km.isDeviceSecure()) {
                                a.toast(a.getString(R.string.lock_no_credential));
                                buttonView.setChecked(false);
                                return;
                            }
                        }
                        Prefs.setLock(a, checked);
                    }
                }));
        col.addView(general);

        // -------------------------------------------------------------- plan
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_finance), null, null));
        LinearLayout plan = Comp.card(a);
        plan.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        String incomeValue = "fixed".equals(Prefs.incomeMode(a))
                ? a.getString(R.string.settings_income_fixed) + " \u00B7 "
                + Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual);
        plan.addView(Comp.setting(a, a.getString(R.string.settings_income), incomeValue,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.income(a);
                    }
                }));
        plan.addView(Comp.divider(a));
        plan.addView(Comp.settingsSwitch(a, a.getString(R.string.cash_title),
                a.getString(R.string.settings_cash_desc), Prefs.cashEnabled(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setCashEnabled(a, checked);
                        if (!checked) {
                            a.toast(a.getString(R.string.settings_cash_off_hint));
                        }
                        a.render();
                    }
                }));
        plan.addView(Comp.divider(a));
        plan.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_rollover),
                a.getString(R.string.settings_rollover_desc), Prefs.rolloverGlobal(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setRolloverGlobal(a, checked);
                        a.render();
                    }
                }));
        plan.addView(Comp.divider(a));
        plan.addView(Comp.setting(a, a.getString(R.string.settings_categories), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openCategories();
                    }
                }));
        plan.addView(Comp.divider(a));
        plan.addView(Comp.setting(a, a.getString(R.string.settings_start_setup), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startSetup(0);
                    }
                }));
        col.addView(plan);

        // ---------------------------------------------------------- data & app
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_data_app), null, null));
        LinearLayout data = Comp.card(a);
        data.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        data.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_remind_fixed),
                a.getString(R.string.settings_remind_fixed_desc), Prefs.remindFixed(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setRemindFixed(a, checked);
                        if (checked) {
                            a.requestNotificationPermission();
                        }
                        Reminders.schedule(a);
                    }
                }));
        data.addView(Comp.divider(a));
        data.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_remind_daily),
                a.getString(R.string.settings_remind_daily_desc), Prefs.remindDaily(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setRemindDaily(a, checked);
                        if (checked) {
                            a.requestNotificationPermission();
                        }
                        Reminders.schedule(a);
                    }
                }));
        data.addView(Comp.divider(a));
        data.addView(Comp.setting(a, a.getString(R.string.settings_update_interval),
                intervalLabel(a, Prefs.updateInterval(a)), new View.OnClickListener() {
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
                        Dlg.choose(a, a.getString(R.string.settings_update_interval), labels,
                                selected, new Dlg.IndexResult() {
                                    @Override
                                    public void onIndex(int index) {
                                        Prefs.setUpdateInterval(a, codes[index]);
                                        Prefs.setUpdateLastCheck(a, 0);
                                        if (!"never".equals(codes[index])) {
                                            a.requestNotificationPermission();
                                        }
                                        a.render();
                                    }
                                });
                    }
                }));
        data.addView(Comp.divider(a));
        data.addView(Comp.setting(a, a.getString(R.string.settings_check_update),
                a.getString(R.string.settings_update_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        UpdateChecker.check(a);
                    }
                }));
        data.addView(Comp.divider(a));
        data.addView(Comp.setting(a, a.getString(R.string.settings_version),
                "v" + BuildConfig.VERSION_NAME, null));
        data.addView(Comp.divider(a));
        data.addView(resetRow(a));
        col.addView(data);

        TextView foot = Comp.muted(a, "Budgetpools \u00B7 offline", 11);
        foot.setPadding(Theme.dp(a, 4), Theme.dp(a, 22), 0, 0);
        col.addView(foot);

        ScrollView scroll = Comp.page(a, col);
        Comp.fadeIn(col);
        return scroll;
    }

    private static View accentRow(final MainActivity a) {
        LinearLayout row = Comp.row(a);
        row.setMinimumHeight(Theme.dp(a, 54));
        row.setPadding(Theme.dp(a, 16), Theme.dp(a, 12), Theme.dp(a, 16), Theme.dp(a, 12));
        row.addView(Comp.text(a, a.getString(R.string.settings_accent), 15, Theme.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        for (int i = 0; i < 4; i++) {
            final int index = i;
            View dot = new View(a);
            android.graphics.drawable.GradientDrawable shape =
                    new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(Theme.accentAt(index, Theme.dark));
            if (Prefs.accent(a) == index) {
                shape.setStroke(Theme.dp(a, 2), Theme.text);
            }
            dot.setBackground(shape);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Theme.dp(a, 24), Theme.dp(a, 24));
            params.leftMargin = Theme.dp(a, 10);
            dot.setLayoutParams(params);
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setAccent(a, index);
                    a.applyLookAndFeel();
                }
            });
            row.addView(dot);
        }
        return row;
    }

    private static View resetRow(final MainActivity a) {
        LinearLayout row = Comp.col(a);
        row.setPadding(Theme.dp(a, 16), Theme.dp(a, 12), Theme.dp(a, 12), Theme.dp(a, 12));
        row.addView(Comp.text(a, a.getString(R.string.settings_reset), 15, Theme.danger, false));
        TextView desc = Comp.muted(a, a.getString(R.string.settings_reset_desc), 12);
        desc.setPadding(0, Theme.dp(a, 3), 0, 0);
        row.addView(desc);
        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmReset(a);
            }
        });
        Comp.press(row);
        return row;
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
                                        a.restartFresh();
                                    }
                                });
                    }
                });
    }
}
