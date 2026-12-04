package com.budgetpools.app;

import android.app.KeyguardManager;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Settings in clear, everyday groups, led by a compact profile card. */
public class SettingsPage {

    /** Guards the one reset question against a second tap or a rebuilt page. */
    private static boolean resetPromptOpen;

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.header(a, a.getString(R.string.settings_title), null, null));

        addProfile(a, col);

        // ------------------------------------------------------------ general
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_general), null, null));
        LinearLayout general = rows(a);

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

        // ---------------------------------------------------------------- data
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_data), null, null));
        LinearLayout data = rows(a);
        data.addView(Comp.settingNote(a, a.getString(R.string.export_title),
                a.getString(R.string.export_desc), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Export.share(a);
                    }
                }));
        data.addView(Comp.divider(a));
        data.addView(resetRow(a));
        col.addView(data);

        // ----------------------------------------------------------------- app
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_app), null, null));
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

        return Comp.page(a, col);
    }

    // --------------------------------------------------------------- profile

    private static void addProfile(final MainActivity a, LinearLayout col) {
        String name = Prefs.name(a).trim();
        String initial = name.isEmpty() ? "B"
                : name.substring(0, 1).toUpperCase(Locale.GERMANY);

        String income;
        if ("fixed".equals(Prefs.incomeMode(a)) && Prefs.incomeAmount(a) > 0) {
            income = a.getString(R.string.settings_profile_income,
                    Money.format(Prefs.incomeAmount(a)));
        } else if ("fixed".equals(Prefs.incomeMode(a))) {
            income = a.getString(R.string.settings_profile_income_none);
        } else {
            income = a.getString(R.string.settings_profile_income_manual);
        }
        String meta = a.getString(R.string.settings_profile_meta,
                income, Prefs.monthStart(a));

        LinearLayout card = Comp.card(a);
        LinearLayout row = Comp.row(a);
        row.addView(Comp.avatar(a, initial, 44));
        LinearLayout texts = Comp.col(a);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.leftMargin = Theme.dp(a, 13);
        texts.addView(Comp.display(a, name.isEmpty()
                ? a.getString(R.string.settings_profile_no_name) : name, 19, Theme.text));
        TextView sub = Comp.muted(a, meta, 11.5f);
        sub.setPadding(0, Theme.dp(a, 4), 0, 0);
        texts.addView(sub);
        row.addView(texts, textParams);
        row.addView(Comp.chevron(a));
        card.addView(row);
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sheets.name(a);
            }
        });
        Comp.press(card);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dp(a, 16);
        col.addView(card, params);
    }

    // ---------------------------------------------------------------- helpers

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
        row.setPadding(Theme.dp(a, 14), Theme.dp(a, 12), Theme.dp(a, 10), Theme.dp(a, 12));
        row.addView(Comp.text(a, a.getString(R.string.settings_reset), Theme.T_BODY,
                Theme.danger, false));
        TextView desc = Comp.muted(a, a.getString(R.string.settings_reset_desc), Theme.T_META);
        desc.setPadding(0, Theme.dp(a, 4), 0, 0);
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

    /**
     * Exactly one question. A second tap while the sheet is open does nothing,
     * and the flag is cleared with the sheet, not with the destructive action.
     */
    private static void confirmReset(final MainActivity a) {
        if (resetPromptOpen) {
            return;
        }
        resetPromptOpen = true;
        Dlg.confirmWithDismiss(a, a.getString(R.string.reset_title),
                a.getString(R.string.reset_body),
                a.getString(R.string.reset_confirm), new Dlg.Action() {
                    @Override
                    public void run() {
                        a.db.resetFinancialData();
                        a.restartFresh();
                    }
                }, new Runnable() {
                    @Override
                    public void run() {
                        resetPromptOpen = false;
                    }
                });
    }
}
