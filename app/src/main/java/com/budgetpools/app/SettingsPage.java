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

/**
 * Settings as a hub. One card carries the three everyday areas, one action
 * repeats the setup, one row deletes the data. Each area has a page of its
 * own, so no screen mixes appearance, money and notifications.
 */
public class SettingsPage {

    static final int SECTION_FINANCE = 1;
    static final int SECTION_LOOK = 2;
    static final int SECTION_NOTIFY = 3;

    /** The one place that knows how many focused pages exist. */
    static int normalizeSection(int section) {
        if (section <= 0) {
            return 0;
        }
        return Math.min(section, SECTION_NOTIFY);
    }

    /** Guards the one reset question against a second tap or a rebuilt page. */
    private static boolean resetPromptOpen;

    static View build(final MainActivity a) {
        LinearLayout col = Comp.col(a);
        col.addView(Comp.header(a, a.getString(R.string.settings_title), null, null));

        addProfile(a, col);

        // -------------------------------------------------------- areas
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_general), null, null));
        LinearLayout areas = rows(a);
        areas.addView(Comp.menuRow(a, R.drawable.ic_euro,
                a.getString(R.string.settings_finance),
                a.getString(R.string.settings_finance_desc), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettings(SECTION_FINANCE);
                    }
                }));
        areas.addView(Comp.divider(a));
        areas.addView(Comp.menuRow(a, R.drawable.ic_contrast,
                a.getString(R.string.settings_look),
                a.getString(R.string.settings_look_desc), themeLabel(a),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettings(SECTION_LOOK);
                    }
                }));
        areas.addView(Comp.divider(a));
        areas.addView(Comp.menuRow(a, R.drawable.ic_bell,
                a.getString(R.string.settings_notify),
                a.getString(R.string.settings_notify_desc), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettings(SECTION_NOTIFY);
                    }
                }));
        col.addView(areas);

        // ---------------------------------------------------------- setup
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_app), null, null));
        LinearLayout app = rows(a);
        app.addView(Comp.menuRow(a, R.drawable.ic_repeat,
                a.getString(R.string.settings_start_setup),
                a.getString(R.string.settings_setup_desc), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startSetup(0);
                    }
                }));
        col.addView(app);

        // ----------------------------------------------------------- data
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_data), null, null));
        LinearLayout data = rows(a);
        data.addView(resetRow(a));
        col.addView(data);

        TextView version = Comp.muted(a,
                a.getString(R.string.settings_version_line, BuildConfig.VERSION_NAME),
                Theme.T_META);
        version.setGravity(Gravity.CENTER);
        version.setPadding(0, Theme.dp(a, 24), 0, 0);
        col.addView(version);

        return Comp.page(a, col);
    }

    // --------------------------------------------------------------- section

    /** One focused page per area, reached from the hub and left with one back tap. */
    static View buildSection(final MainActivity a, int section) {
        LinearLayout col = Comp.col(a);
        addBack(a, col);

        int titleRes;
        int hintRes;
        if (section == SECTION_LOOK) {
            titleRes = R.string.settings_look;
            hintRes = R.string.settings_look_hint;
        } else if (section == SECTION_NOTIFY) {
            titleRes = R.string.settings_notify;
            hintRes = R.string.settings_notify_hint;
        } else {
            titleRes = R.string.settings_finance;
            hintRes = R.string.settings_finance_hint;
        }

        TextView title = Comp.title(a, a.getString(titleRes));
        title.setPadding(0, Theme.dp(a, 4), 0, 0);
        col.addView(title);

        TextView hint = Comp.muted(a, a.getString(hintRes), 12);
        hint.setLineSpacing(Theme.dp(a, 2), 1f);
        hint.setPadding(0, Theme.dp(a, 8), 0, 0);
        col.addView(hint);

        if (section == SECTION_LOOK) {
            buildLook(a, col);
        } else if (section == SECTION_NOTIFY) {
            buildNotify(a, col);
        } else {
            buildFinance(a, col);
        }
        return Comp.page(a, col);
    }

    private static void addBack(final MainActivity a, LinearLayout col) {
        LinearLayout back = Comp.row(a);
        back.setPadding(0, Theme.dp(a, 4), 0, 0);
        back.addView(Comp.link(a, "\u2039  " + a.getString(R.string.settings_title),
                Theme.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openSettings(0);
                    }
                }));
        col.addView(back);
    }

    // --------------------------------------------------------------- finance

    private static void buildFinance(final MainActivity a, LinearLayout col) {
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_month_section),
                null, null));
        LinearLayout month = rows(a);
        month.addView(Comp.setting(a, a.getString(R.string.settings_income),
                incomeLabel(a), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.income(a);
                    }
                }));
        month.addView(Comp.divider(a));
        month.addView(Comp.setting(a, a.getString(R.string.settings_month_start),
                a.getString(R.string.settings_month_start_value, Prefs.monthStart(a)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.monthStart(a);
                    }
                }));
        col.addView(month);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_pools_section),
                null, null));
        LinearLayout pools = rows(a);
        pools.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_rollover),
                a.getString(R.string.settings_rollover_desc), Prefs.rolloverGlobal(a),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                        Prefs.setRolloverGlobal(a, checked);
                        a.render();
                    }
                }));
        pools.addView(Comp.divider(a));
        pools.addView(Comp.settingsSwitch(a, a.getString(R.string.cash_title),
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
        col.addView(pools);

        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_categories),
                null, null));
        LinearLayout categories = rows(a);
        categories.addView(Comp.setting(a, a.getString(R.string.settings_categories_manage),
                null, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.openCategories();
                    }
                }));
        col.addView(categories);
    }

    // ------------------------------------------------------------- appearance

    private static void buildLook(final MainActivity a, LinearLayout col) {
        LinearLayout card = rows(a);
        card.addView(Comp.setting(a, a.getString(R.string.settings_theme),
                themeLabel(a), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Sheets.theme(a);
                    }
                }));
        card.addView(Comp.divider(a));
        card.addView(Comp.settingsSwitch(a, a.getString(R.string.settings_applock),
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
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = Theme.dp(a, 16);
        col.addView(card, cardParams);
    }

    // ------------------------------------------------------------ notifications

    private static void buildNotify(final MainActivity a, LinearLayout col) {
        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_reminders),
                null, null));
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

        col.addView(Comp.sectionHeader(a, a.getString(R.string.settings_update_section),
                null, null));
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
        col.addView(updates);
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
        textParams.leftMargin = Theme.dp(a, 12);
        TextView profileName = Comp.display(a, name.isEmpty()
                ? a.getString(R.string.settings_profile_no_name) : name, Theme.T_HEADING, Theme.text);
        profileName.setTypeface(Theme.medium());
        texts.addView(profileName);
        TextView sub = Comp.muted(a, meta, 12);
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
        card.setPadding(Theme.dp(a, 4), Theme.dp(a, 4), Theme.dp(a, 4), Theme.dp(a, 4));
        return card;
    }

    private static String incomeLabel(MainActivity a) {
        return "fixed".equals(Prefs.incomeMode(a))
                ? Money.format(Prefs.incomeAmount(a))
                : a.getString(R.string.settings_income_manual_short);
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
        row.setPadding(Theme.dp(a, 16), Theme.dp(a, 12), Theme.dp(a, 8), Theme.dp(a, 12));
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
