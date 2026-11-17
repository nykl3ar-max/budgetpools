package com.budgetpools.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** First start: language, currency, optional name. */
public class SetupScreen {

    static View build(final MainActivity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(Ui.pal.bg);
        scroll.setFillViewport(true);

        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 24), Ui.dp(a, 40), Ui.dp(a, 24), Ui.dp(a, 32));

        col.addView(Ui.heading(a, a.getString(R.string.setup_title), 28));
        TextView subtitle = Ui.muted(a, a.getString(R.string.setup_subtitle), 14);
        subtitle.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 28));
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
        TextView currencyValue = Ui.text(a, Money.code() + "  " + Money.symbol(Money.code()),
                16, Ui.pal.text, true);
        currencyRow.addView(currencyValue, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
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

        col.addView(Ui.spacer(a, 28));

        TextView start = Ui.buttonPrimary(a, a.getString(R.string.setup_start),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setName(a, nameField.getText().toString());
                        Prefs.setOnboarded(a, true);
                        Prefs.setLastMonth(a, MonthEngine.currentKey(a));
                        a.render();
                    }
                });
        col.addView(start, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView skip = Ui.link(a, a.getString(R.string.setup_skip), Ui.pal.muted,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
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
}
