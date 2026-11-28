package com.budgetpools.app;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {

    /** Set by the update notification; opens the check right away. */
    public static final String EXTRA_UPDATE_CHECK = "check_update";

    public static final int TAB_HOME = 0;
    public static final int TAB_RECORDS = 1;
    public static final int TAB_FIXED = 2;
    public static final int TAB_SETTINGS = 3;

    private static final int REQ_LOCK = 41;
    private static final int REQ_CREATE_FILE = 42;
    private static final int REQ_OPEN_FILE = 43;

    public interface UriResult {
        void onUri(Uri uri);
    }

    Db db;
    int tab = TAB_HOME;
    boolean categoriesOpen;
    boolean locked;
    boolean unlocked;
    int recordsFilter = 0;
    boolean recordsAllTime;
    int recordsMonthOffset = 0;
    long recordsCategory;
    String recordsQuery = "";
    boolean setupActive;
    int setupStep;
    private int lastSetupStep = -1;
    private int pendingPermission = 0;

    private FrameLayout content;
    private LinearLayout nav;
    private TextView[] navLabels = new TextView[4];
    private View[] navIcons = new View[4];
    private int lastRenderedTab = -1;
    private boolean lastCategoriesOpen;
    boolean homeIntro = true;
    int settingsPage;
    private UriResult pendingUri;

    @Override
    protected void attachBaseContext(Context base) {
        String lang = Prefs.lang(base);
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    private int themeRes() {
        String mode = Prefs.theme(this);
        if ("light".equals(mode)) {
            return R.style.AppTheme_Light;
        }
        if ("dark".equals(mode)) {
            return R.style.AppTheme_Dark;
        }
        return R.style.AppTheme;
    }

    static boolean isDarkMode(Context c) {
        String mode = Prefs.theme(c);
        if ("light".equals(mode)) {
            return false;
        }
        if ("dark".equals(mode)) {
            return true;
        }
        Configuration cfg = c.getResources().getConfiguration();
        return (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(themeRes());
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        Money.configure(this);
        Ui.init(isDarkMode(this));
        Ui.applyAccent(Prefs.accent(this));
        Ui.applyDensity(Prefs.compact(this));
        MonthEngine.ensure(this);
        buildShell();
        if (!Prefs.onboarded(this) || SetupScreen.isActive()) {
            showSetup();
            return;
        }
        if (Prefs.lock(this)) {
            showLock();
            return;
        }
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (content != null && Prefs.onboarded(this) && Prefs.lock(this) && !unlocked) {
            showLock();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (Prefs.lock(this)) {
            unlocked = false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateChecker.resumePendingInstall(this);
        UpdateChecker.autoCheck(this);
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_UPDATE_CHECK, false)) {
            getIntent().removeExtra(EXTRA_UPDATE_CHECK);
            UpdateChecker.check(this);
        }
        if (content == null || locked) {
            return;
        }
        if (!Prefs.onboarded(this) && !setupActive) {
            showSetup();
            return;
        }
        Money.configure(this);
        MonthEngine.ensure(this);
        render();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_UPDATE_CHECK, false)) {
            intent.removeExtra(EXTRA_UPDATE_CHECK);
            UpdateChecker.check(this);
        }
    }

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.pal.bg);

        FrameLayout body = new FrameLayout(this);
        content = new FrameLayout(this);
        body.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Ui.pal.surface);
        nav.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 10));

        String[] labels = {
                getString(R.string.nav_home),
                getString(R.string.nav_records),
                getString(R.string.nav_fixed),
                getString(R.string.nav_settings)
        };
        int[] icons = {Ui.Glyph.HOME, Ui.Glyph.LIST, Ui.Glyph.CLOCK, Ui.Glyph.SLIDERS};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
            View icon = Ui.glyph(this, icons[i], 22, Ui.pal.muted);
            item.addView(icon);
            TextView label = Ui.text(this, labels[i], 10.5f, Ui.pal.muted, false);
            label.setPadding(0, Ui.dp(this, 4), 0, 0);
            item.addView(label);
            item.setClickable(true);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTab(index);
                }
            });
            Motion.press(item);
            navLabels[i] = label;
            navIcons[i] = icon;
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nav.addView(item, itemParams);
        }

        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        navWrap.setBackgroundColor(Ui.pal.surface);
        navWrap.addView(Ui.hline(this), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));
        navWrap.addView(nav);
        root.addView(navWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private void styleNav() {
        for (int i = 0; i < navLabels.length; i++) {
            boolean active = !categoriesOpen && settingsPage == 0 && tab == i;
            navLabels[i].setTextColor(active ? Ui.pal.accent : Ui.pal.muted);
            navLabels[i].setTypeface(active
                    ? android.graphics.Typeface.DEFAULT_BOLD
                    : android.graphics.Typeface.DEFAULT);
            if (navIcons[i] instanceof Ui.Glyph) {
                ((Ui.Glyph) navIcons[i]).setColor(active ? Ui.pal.accent : Ui.pal.muted);
            }
        }
    }

    public void openSettingsPage(int page) {
        tab = TAB_SETTINGS;
        categoriesOpen = false;
        settingsPage = page;
        render();
    }

    public void setTab(int index) {
        tab = index;
        categoriesOpen = false;
        settingsPage = 0;
        homeIntro = index == TAB_HOME;
        render();
    }

    public void openCategories() {
        categoriesOpen = true;
        render();
    }

    public void render() {
        if (content == null) {
            return;
        }
        if (!Prefs.onboarded(this) || setupActive) {
            renderSetup();
            return;
        }
        content.removeAllViews();
        nav.setVisibility(View.VISIBLE);
        View view;
        if (categoriesOpen) {
            view = CategoriesScreen.build(this);
        } else if (tab == TAB_RECORDS) {
            view = RecordsScreen.build(this);
        } else if (tab == TAB_FIXED) {
            view = FixedScreen.build(this);
        } else if (tab == TAB_SETTINGS) {
            view = SettingsScreen.build(this, settingsPage);
        } else {
            view = HomeScreen.build(this);
        }
        content.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (lastRenderedTab != tab || lastCategoriesOpen != categoriesOpen) {
            Motion.fadeUp(view);
        }
        lastRenderedTab = tab;
        lastCategoriesOpen = categoriesOpen;
        styleNav();
    }

    private void showSetup() {
        setupActive = true;
        setupStep = SetupScreen.resumeStep();
        renderSetup();
    }

    /** Opens the setup wizard, for example from the remaining steps card. */
    public void startSetup(int step) {
        setupActive = true;
        setupStep = Math.max(0, Math.min(3, step));
        render();
    }

    public void finishSetup() {
        setupActive = false;
        setupStep = 0;
        lastSetupStep = -1;
        SetupScreen.reset();
        render();
    }

    private void renderSetup() {
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        content.removeAllViews();
        View stepView = SetupScreen.build(this, setupStep);
        content.addView(stepView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // Only a real step change slides in, so tapping a chip does not flicker.
        if (lastSetupStep != setupStep) {
            Ui.animateIn(stepView, lastSetupStep < setupStep ? 1 : -1);
            lastSetupStep = setupStep;
        }
    }

    public void applyLookAndFeel() {
        Money.configure(this);
        recreate();
    }

    // ------------------------------------------------------------------ lock

    private void showLock() {
        locked = true;
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        content.removeAllViews();

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Ui.dp(this, 28), 0, Ui.dp(this, 28), 0);
        col.setBackgroundColor(Ui.pal.bg);

        TextView title = Ui.heading(this, getString(R.string.lock_title), 22);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView body = Ui.muted(this, getString(R.string.lock_body), 14);
        body.setGravity(Gravity.CENTER);
        body.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 22));
        col.addView(body);

        TextView button = Ui.buttonPrimary(this, getString(R.string.lock_unlock),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        requestCredentials();
                    }
                });
        col.addView(button);

        content.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void requestCredentials() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            toast(getString(R.string.lock_no_credential));
            return;
        }
        Intent intent = km.createConfirmDeviceCredentialIntent(
                getString(R.string.lock_title), getString(R.string.lock_body));
        if (intent == null) {
            toast(getString(R.string.lock_no_credential));
            return;
        }
        startActivityForResult(intent, REQ_LOCK);
    }

    // -------------------------------------------------------------- file i/o

    public void createBackupFile(UriResult cb) {
        pendingUri = cb;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, getString(R.string.backup_file_name));
        try {
            startActivityForResult(intent, REQ_CREATE_FILE);
        } catch (Exception e) {
            toast(e.getMessage() == null ? "" : e.getMessage());
        }
    }

    public void createCsvFile(UriResult cb) {
        pendingUri = cb;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, getString(R.string.csv_file_name));
        try {
            startActivityForResult(intent, REQ_CREATE_FILE);
        } catch (Exception e) {
            toast(e.getMessage() == null ? "" : e.getMessage());
        }
    }

    /** Asks for the notification permission once, for the optional reminders. */
    public void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT < 33 || pendingPermission != 0) {
            return;
        }
        if (checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        pendingPermission = 44;
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 44);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 44) {
            pendingPermission = 0;
            Reminders.schedule(this);
        }
    }

    public void openBackupFile(UriResult cb) {
        pendingUri = cb;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQ_OPEN_FILE);
        } catch (Exception e) {
            toast(e.getMessage() == null ? "" : e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOCK) {
            if (resultCode == RESULT_OK) {
                locked = false;
                unlocked = true;
                render();
            } else {
                showLock();
            }
            return;
        }
        if (requestCode == REQ_CREATE_FILE || requestCode == REQ_OPEN_FILE) {
            UriResult cb = pendingUri;
            pendingUri = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null && cb != null) {
                cb.onUri(data.getData());
            }
        }
    }

    // --------------------------------------------------------------- helpers

    public String s(int res) {
        return getString(res);
    }

    public String s(int res, Object... args) {
        return getString(res, args);
    }

    public void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    public void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast(getString(R.string.update_unavailable, 0));
        }
    }

    @Override
    public void onBackPressed() {
        if (!setupActive && settingsPage != 0) {
            settingsPage = 0;
            render();
            return;
        }
        if (setupActive) {
            if (setupStep > 0) {
                startSetup(setupStep - 1);
                return;
            }
            if (Prefs.onboarded(this)) {
                finishSetup();
                return;
            }
            super.onBackPressed();
            return;
        }
        if (categoriesOpen) {
            categoriesOpen = false;
            render();
            return;
        }
        if (tab != TAB_HOME) {
            setTab(TAB_HOME);
            return;
        }
        super.onBackPressed();
    }
}
