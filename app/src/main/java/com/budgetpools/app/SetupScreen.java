package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** First start: language, currency, name, income model and the first pools. */
public class SetupScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 24), Ui.dp(a, 40), Ui.dp(a, 24), Ui.dp(a, 32));

        col.addView(Ui.heading(a, a.getString(R.string.setup_title), 28));
        TextView subtitle = Ui.muted(a, a.getString(R.string.setup_subtitle), 14);
        subtitle.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 26));
        col.addView(subtitle);

        // Language
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_language)));
        LinearLayout languageRow = Ui.row(a);
        languageRow.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 24));
        boolean german = Prefs.german(a);
        TextView de = Ui.chip(a, "Deutsch", german, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setLang(a, "de");
                a.applyLookAndFeel();
            }
        });
        TextView en = Ui.chip(a, "English", !german, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setLang(a, "en");
                a.applyLookAndFeel();
            }
        });
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipParams.rightMargin = Ui.dp(a, 8);
        languageRow.addView(de, chipParams);
        languageRow.addView(en, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(languageRow);

        // Currency
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_currency)));
        LinearLayout currencyButton = Ui.card(a);
        currencyButton.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        currencyButton.setClickable(true);
        LinearLayout currencyRow = Ui.row(a);
        currencyRow.addView(Ui.text(a, Money.code() + "  " + Money.symbol(Money.code()),
                        16, Ui.pal.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        currencyRow.addView(Ui.link(a, a.getString(R.string.action_choose), Ui.pal.muted, null));
        currencyButton.addView(currencyRow);
        currencyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Forms.currency(a, new Runnable() {
                    @Override
                    public void run() {
                        a.render();
                    }
                });
            }
        });
        LinearLayout.LayoutParams currencyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        currencyParams.topMargin = Ui.dp(a, 10);
        currencyParams.bottomMargin = Ui.dp(a, 24);
        col.addView(currencyButton, currencyParams);

        // Name
        col.addView(Ui.sectionLabel(a, a.getString(R.string.setup_name)));
        final EditText nameField = new EditText(a);
        nameField.setHint(a.getString(R.string.setup_name_hint));
        nameField.setText(Prefs.name(a));
        nameField.setTextSize(16);
        nameField.setTextColor(Ui.pal.text);
        nameField.setHintTextColor(Ui.pal.muted);
        nameField.setSingleLine(true);
        nameField.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        col.addView(nameField, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Income
        TextView incomeLabel = Ui.sectionLabel(a, a.getString(R.string.setup_income));
        incomeLabel.setPadding(0, Ui.dp(a, 24), 0, 0);
        col.addView(incomeLabel);
        String[] modes = {
                a.getString(R.string.settings_income_fixed),
                a.getString(R.string.settings_income_manual)
        };
        final Spinner incomeMode = Forms.spinner(a, modes,
                "fixed".equals(Prefs.incomeMode(a)) ? 0 : 1);
        LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        modeParams.topMargin = Ui.dp(a, 6);
        col.addView(incomeMode, modeParams);

        TextView amountLabel = Ui.muted(a, a.getString(R.string.settings_income_amount), 12);
        amountLabel.setPadding(0, Ui.dp(a, 14), 0, 0);
        col.addView(amountLabel);
        final EditText incomeAmount = Forms.amountInput(a,
                Prefs.incomeAmount(a) > 0 ? Money.plain(Prefs.incomeAmount(a)) : "");
        col.addView(incomeAmount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Pools
        TextView poolsLabel = Ui.sectionLabel(a, a.getString(R.string.pool_setup_title));
        poolsLabel.setPadding(0, Ui.dp(a, 24), 0, 0);
        col.addView(poolsLabel);
        TextView poolsHint = Ui.muted(a, a.getString(R.string.pool_setup_hint), 12);
        poolsHint.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        col.addView(poolsHint);

        final List<Category> presets = a.db.categories(false);
        final List<EditText> presetFields = new ArrayList<EditText>();
        LinearLayout poolBox = Ui.column(a);
        poolBox.setBackground(Ui.shape(a, Ui.pal.surface, 12, Ui.pal.divider));
        poolBox.setPadding(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 6));
        for (int i = 0; i < presets.size(); i++) {
            if (i > 0) {
                poolBox.addView(Ui.hline(a));
            }
            LinearLayout row = Ui.row(a);
            row.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
            row.addView(Ui.text(a, presets.get(i).name(Prefs.german(a)), 14,
                            Ui.pal.text, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            EditText field = Forms.amountInput(a, "");
            field.setTextSize(14);
            row.addView(field, new LinearLayout.LayoutParams(
                    Ui.dp(a, 120), ViewGroup.LayoutParams.WRAP_CONTENT));
            poolBox.addView(row);
            presetFields.add(field);
        }
        LinearLayout.LayoutParams poolParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        poolParams.topMargin = Ui.dp(a, 2);
        col.addView(poolBox, poolParams);

        col.addView(Ui.spacer(a, 28));

        final View.OnClickListener start = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveIncome(a, incomeMode, incomeAmount);
                savePools(a, presets, presetFields);
                Prefs.setName(a, nameField.getText().toString());
                Prefs.setOnboarded(a, true);
                Prefs.setLastMonth(a, MonthEngine.currentKey(a));
                a.render();
            }
        };

        TextView startButton = Ui.buttonPrimary(a, a.getString(R.string.setup_start), start);
        col.addView(startButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView skip = Ui.link(a, a.getString(R.string.setup_skip), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        saveIncome(a, incomeMode, incomeAmount);
                        Prefs.setName(a, "");
                        Prefs.setOnboarded(a, true);
                        Prefs.setLastMonth(a, MonthEngine.currentKey(a));
                        a.render();
                    }
                });
        LinearLayout skipWrap = Ui.row(a);
        skipWrap.setGravity(android.view.Gravity.CENTER);
        skipWrap.setPadding(0, Ui.dp(a, 18), 0, 0);
        skipWrap.addView(skip);
        col.addView(skipWrap);

        scroll.addView(col);
        return scroll;
    }

    private static void saveIncome(MainActivity a, Spinner mode, EditText amount) {
        Prefs.setIncomeMode(a, mode.getSelectedItemPosition() == 0 ? "fixed" : "manual");
        Long cents = Forms.parseAmount(amount);
        Prefs.setIncomeAmount(a, cents == null ? 0 : cents);
    }

    private static void savePools(MainActivity a, List<Category> presets, List<EditText> fields) {
        List<Pool> existing = a.db.pools();
        int colorIndex = 0;
        for (int i = 0; i < presets.size(); i++) {
            Long cents = Forms.parseAmount(fields.get(i));
            if (cents == null || cents <= 0) {
                continue;
            }
            Category category = presets.get(i);
            boolean linked = false;
            for (Pool pool : existing) {
                if (pool.categoryId == category.id) {
                    linked = true;
                    break;
                }
            }
            if (linked) {
                continue;
            }
            Pool pool = new Pool();
            pool.name = category.name(Prefs.german(a));
            pool.budget = cents;
            pool.balance = cents;
            pool.color = Ui.POOL_COLORS[colorIndex % Ui.POOL_COLORS.length];
            pool.rollover = -1;
            pool.categoryId = category.id;
            a.db.insertPool(pool);
            colorIndex++;
        }
    }
}
