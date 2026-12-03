package com.budgetpools.app;

import android.app.KeyguardManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Settings in clear, everyday groups. */
public class SettingsPage {

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.title(a, a.getString(R.string.settings_title)));
        TextView intro = Comp.muted(a, a.getString(R.string.settings_intro), 13);
        intro.setLineSpacing(Theme.dp(a, 3), 1f);
        intro.setPadding(0, Theme.dp(a, 7), 0, 0);
        col.addView(intro);

        // ------------------------------------------------------------ general
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_general), null, null));
        LinearLayout general = rows(a);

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

        general.addView(Comp.setting(a, a.getString(R.string.settings_theme),
                themeLabel(a), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.theme(a);
                    }
                }));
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
                        a.applyPrivacyFlags();
                    }
                }));
        col.addView(general);

        // -------------------------------------------------------------- budget
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_finance), null, null));
        LinearLayout plan = rows(a);

        String incomeValue = "fixed".equals(Prefs.incomeMode(a))
                ? Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual_short);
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

        // ----------------------------------------------------------- reminders
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_reminders), null, null));
        LinearLayout reminders = rows(a);
        reminders.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_remind_fixed),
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
        reminders.addView(Comp.divider(a));
        reminders.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_remind_daily),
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
        col.addView(reminders);

        // ------------------------------------------------------------- updates
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_updates), null, null));
        LinearLayout updates = rows(a);
        updates.addView(Comp.setting(a, a.getString(R.string.settings_update_interval),
                intervalLabel(a, Prefs.updateInterval(a)), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseUpdateInterval(a);
                    }
                }));
        updates.addView(Comp.divider(a));
        updates.addView(Comp.settingNote(a, a.getString(R.string.settings_check_update),
                a.getString(R.string.settings_update_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        UpdateChecker.check(a);
                    }
                }));
        updates.addView(Comp.divider(a));
        updates.addView(Comp.setting(a, a.getString(R.string.settings_version),
                "v" + BuildConfig.VERSION_NAME, null));
        col.addView(updates);

        // ---------------------------------------------------------------- data
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_data), null, null));
        LinearLayout data = rows(a);
        data.addView(resetRow(a));
        col.addView(data);

        return Comp.page(a, col);
    }

    private static LinearLayout rows(MainActivity a) {
        LinearLayout card = Comp.card(a);
        card.setPadding(Theme.dp(a, 4), Theme.dp(a, 2), Theme.dp(a, 4), Theme.dp(a, 2));
        return card;
    }

    private static String themeLabel(MainActivity a) {
        if ("light".equals(Prefs.theme(a))) {
            return a.getString(R.string.settings_theme_light);
        }
        if ("dark".equals(Prefs.theme(a))) {
            return a.getString(R.string.settings_theme_dark);
        }
        return a.getString(R.string.settings_theme_system);
    }

    private static void chooseUpdateInterval(final MainActivity a) {
        final String[] codes = {"daily", "weekly", "monthly", "never"};
        String[] labels = {
                a.getString(R.string.update_daily),
                a.getString(R.string.update_weekly),
                a.getString(R.string.update_monthly),
                a.getString(R.string.update_never)
        };
        String current = Prefs.updateInterval(a);
        int selected = 3;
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
        if ("weekly".equals(value)) {
            return a.getString(R.string.update_weekly);
        }
        if ("monthly".equals(value)) {
            return a.getString(R.string.update_monthly);
        }
        return a.getString(R.string.update_never);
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
