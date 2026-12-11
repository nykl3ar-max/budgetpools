package com.budgetpools.app;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.Locale;

/** App shell: five tabs, the setup flow and the lock screen. */
public class MainActivity extends Activity {

    public static final String EXTRA_UPDATE_CHECK = "check_update";
    public static final String EXTRA_UPDATE_TOKEN = "check_update_token";

    public static final int TAB_HOME = 0;
    public static final int TAB_POOLS = 1;
    public static final int TAB_RECORDS = 2;
    public static final int TAB_FIXED = 3;
    public static final int TAB_SETTINGS = 4;
    private static final int TAB_COUNT = 5;

    private static final int REQ_LOCK = 41;

    Db db;
    int tab = TAB_HOME;
    boolean categoriesOpen;
    int settingsSection;
    String categoriesKind = "expense";
    boolean locked;
    boolean unlocked;
    boolean appInBackground;

    int recordsFilter = 0;
    boolean recordsAllTime;
    boolean recordsAnalysisOpen;
    int recordsMonthOffset;
    String recordsQuery = "";

    boolean setupActive;
    int setupStep;
    private int setupDirection = 1;
    private int lastSetupStep = -1;
    private int pendingPermission = 0;

    private LinearLayout root;
    private FrameLayout content;
    private FrameLayout actionDock;
    private LinearLayout navWrap;
    private LinearLayout nav;
    private final TextView[] navLabels = new TextView[TAB_COUNT];
    private final ImageView[] navIcons = new ImageView[TAB_COUNT];
    private int lastRenderedTab = -1;
    private boolean lastCategoriesOpen;
    private int lastSettingsSection = -1;
    private int appliedNightMode;

    @Override
    protected void attachBaseContext(Context base) {
        Locale locale = Locale.GERMANY;
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    private void addMainAction() {
        actionDock.removeAllViews();
        if (categoriesOpen || tab == TAB_SETTINGS) {
            actionDock.setVisibility(View.GONE);
            return;
        }

        int labelRes;
        View.OnClickListener click;
        if (tab == TAB_POOLS) {
            labelRes = R.string.home_new_pool;
            click = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Sheets.pool(MainActivity.this, null);
                }
            };
        } else if (tab == TAB_FIXED) {
            labelRes = R.string.fixed_new;
            click = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Sheets.fixed(MainActivity.this, null);
                }
            };
        } else {
            labelRes = R.string.action_add_entry;
            click = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Sheets.entry(MainActivity.this, 0, null);
                }
            };
        }

        ImageView action = Comp.fab(this, getString(labelRes), click);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Theme.dp(this, 56), Theme.dp(this, 56), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        params.rightMargin = Theme.dp(this, 16);
        actionDock.addView(action, params);
        actionDock.setVisibility(View.VISIBLE);
    }

    private int themeRes() {
        return themeRes(null);
    }

    private int themeRes(Configuration systemConfig) {
        String mode = Prefs.theme(this);
        if ("light".equals(mode)) {
            return R.style.AppTheme_Light;
        }
        if ("dark".equals(mode)) {
            return R.style.AppTheme_Dark;
        }
        if (systemConfig != null) {
            return (systemConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES
                    ? R.style.AppTheme_Dark : R.style.AppTheme_Light;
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
        appliedNightMode = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        applyPrivacyFlags();
        db = Db.get(this);
        Money.configure(this);
        Theme.init(isDarkMode(this));
        MonthEngine.ensure(this);
        if (!Prefs.onboarded(this) && hasData()) {
            Prefs.setOnboarded(this, true);
        }
        if (savedInstanceState != null) {
            setupActive = savedInstanceState.getBoolean("setup_active", false);
            setupStep = Math.max(0, Math.min(SetupFlow.STEPS - 1,
                    savedInstanceState.getInt("setup_step", 0)));
            tab = Math.max(TAB_HOME, Math.min(TAB_COUNT - 1,
                    savedInstanceState.getInt("tab", TAB_HOME)));
            categoriesOpen = savedInstanceState.getBoolean("categories_open", false);
            categoriesKind = "income".equals(savedInstanceState.getString("categories_kind"))
                    ? "income" : "expense";
            settingsSection = SettingsPage.normalizeSection(
                    savedInstanceState.getInt("settings_section", 0));
            int filterCount = Prefs.cashEnabled(this) ? 6 : 5;
            recordsFilter = savedInstanceState.getInt("records_filter", 0);
            if (recordsFilter < 0 || recordsFilter >= filterCount) {
                recordsFilter = 0;
            }
            recordsAllTime = savedInstanceState.getBoolean("records_all_time", false);
            recordsAnalysisOpen = savedInstanceState.getBoolean(
                    "records_analysis_open", false);
            recordsMonthOffset = Math.min(0,
                    savedInstanceState.getInt("records_month_offset", 0));
            String savedQuery = savedInstanceState.getString("records_query");
            recordsQuery = savedQuery == null ? "" : savedQuery;
        }
        buildShell();
        applySystemBars();
        registerBackNavigation();
        // The lock must win over setup: a reset must not expose the setup flow
        // without the device credential when app locking is enabled.
        if (Prefs.lock(this)) {
            showLock();
            return;
        }
        if (!Prefs.onboarded(this) || setupActive) {
            showSetup();
            return;
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("setup_active", setupActive);
        outState.putInt("setup_step", setupStep);
        outState.putInt("tab", tab);
        outState.putBoolean("categories_open", categoriesOpen);
        outState.putString("categories_kind", categoriesKind);
        outState.putInt("settings_section", settingsSection);
        outState.putInt("records_filter", recordsFilter);
        outState.putBoolean("records_all_time", recordsAllTime);
        outState.putBoolean("records_analysis_open", recordsAnalysisOpen);
        outState.putInt("records_month_offset", recordsMonthOffset);
        outState.putString("records_query", recordsQuery);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        int nightMode = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (nightMode != appliedNightMode) {
            appliedNightMode = nightMode;
            applyLookAndFeel(newConfig);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        appInBackground = false;
        if (content != null && Prefs.lock(this) && !unlocked) {
            showLock();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        appInBackground = true;
        if (Prefs.lock(this)) {
            unlocked = false;
            // A sheet must not stay visible above the lock screen or in recents.
            Sheet.dismissAll();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyPrivacyFlags();
        UpdateChecker.autoCheck(this);
        if (content == null || locked) {
            return;
        }
        handleUpdateIntent();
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
        if (intent != null && !locked && consumeUpdateIntent(intent)) {
            UpdateChecker.check(this);
        }
    }

    private void handleUpdateIntent() {
        if (consumeUpdateIntent(getIntent())) {
            UpdateChecker.check(this);
        }
    }

    /** Only our own notification carries the one-time token held in app storage. */
    private boolean consumeUpdateIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_UPDATE_CHECK, false)) {
            return false;
        }
        intent.removeExtra(EXTRA_UPDATE_CHECK);
        String token = intent.getStringExtra(EXTRA_UPDATE_TOKEN);
        intent.removeExtra(EXTRA_UPDATE_TOKEN);
        String expected = Prefs.updateIntentToken(this);
        if (token == null || expected.isEmpty() || !expected.equals(token)) {
            return false;
        }
        Prefs.setUpdateIntentToken(this, "");
        return true;
    }

    // ------------------------------------------------------------------- shell

    /**
     * Draws behind the system bars on every version. Android 15/16 enforce
     * this for targetSdk 35+, so the shell pads itself with the real insets
     * instead of relying on coloured bars.
     */
    private void applySystemBars() {
        Window window = getWindow();
        // Installs the decor view. Without it, PhoneWindow.getInsetsController()
        // dereferences a null decor on Android 15+.
        View decor = window.getDecorView();
        window.setStatusBarColor(Color.TRANSPARENT);
        // Android 7 has no light navigation icons, so light mode keeps a dark
        // bar there to preserve contrast; dark mode can blend into the app.
        boolean navBehind = Build.VERSION.SDK_INT >= 26;
        window.setNavigationBarColor(navBehind ? Color.TRANSPARENT
                : Theme.dark ? Theme.bg : Color.BLACK);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            if (navBehind) {
                flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            }
            decor.setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }

        boolean light = !Theme.dark;
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int appearance = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(light ? appearance : 0, appearance);
            }
        } else {
            int flags = decor.getSystemUiVisibility();
            flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            if (light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        actionDock = new FrameLayout(this);
        actionDock.setBackgroundColor(Theme.bg);
        actionDock.setVisibility(View.GONE);
        root.addView(actionDock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 72)));

        navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        navWrap.setBackgroundColor(Theme.bg);

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(Theme.dp(this, 4), Theme.dp(this, 8), Theme.dp(this, 4),
                Theme.dp(this, 8));

        String[] labels = {
                getString(R.string.nav_home),
                getString(R.string.nav_pools),
                getString(R.string.nav_records),
                getString(R.string.nav_fixed),
                getString(R.string.nav_settings)
        };
        int[] icons = {R.drawable.ic_home, R.drawable.ic_wallet, R.drawable.ic_list,
                R.drawable.ic_repeat, R.drawable.ic_sliders};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = Comp.col(this);
            item.setGravity(Gravity.CENTER);

            ImageView icon = Comp.icon(this, icons[i], Theme.muted, 20);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.addView(icon, new LinearLayout.LayoutParams(
                    Theme.dp(this, 24), Theme.dp(this, 24)));

            TextView label = Comp.text(this, labels[i], 11, Theme.muted, false);
            label.setGravity(Gravity.CENTER);
            // The longest label must survive a large system font without an
            // ellipsis; the tab bar never wraps to a second line.
            if (Build.VERSION.SDK_INT >= 26) {
                label.setAutoSizeTextTypeUniformWithConfiguration(
                        10, 11, 1, TypedValue.COMPLEX_UNIT_SP);
            }
            // One line per tab, as a native bar does, instead of a word broken
            // over two lines at a large text size. maxLines, not setSingleLine:
            // the latter would let the label measure past its column.
            label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setPadding(0, Theme.dp(this, 4), 0, 0);
            item.addView(label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            item.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, 8));
            item.setClickable(true);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTab(index);
                }
            });
            Comp.press(item);
            navLabels[i] = label;
            navIcons[i] = icon;
            nav.addView(item, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        navWrap.addView(nav);
        root.addView(navWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int left = 0;
                int top = 0;
                int right = 0;
                int imeBottom = 0;
                int barBottom;
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                    Insets cut = insets.getInsets(WindowInsets.Type.displayCutout());
                    left = Math.max(bars.left, cut.left);
                    top = Math.max(bars.top, cut.top);
                    right = Math.max(bars.right, cut.right);
                    barBottom = bars.bottom;
                    imeBottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
                } else {
                    left = insets.getSystemWindowInsetLeft();
                    top = insets.getSystemWindowInsetTop();
                    right = insets.getSystemWindowInsetRight();
                    barBottom = insets.getSystemWindowInsetBottom();
                }
                // One owner for the bottom edge: the root keeps the larger of
                // keyboard and system bars, so setup and lock, which hide the
                // tab bar, still stay clear of three-button navigation.
                root.setPadding(left, top, right, Math.max(imeBottom, barBottom));
                nav.setPadding(Theme.dp(MainActivity.this, 4), Theme.dp(MainActivity.this, 8),
                        Theme.dp(MainActivity.this, 4), Theme.dp(MainActivity.this, 8));
                return insets;
            }
        });

        setContentView(root);
    }

    private void styleNav() {
        for (int i = 0; i < navLabels.length; i++) {
            boolean active = tab == i;
            navLabels[i].setSelected(active);
            navIcons[i].setSelected(active);
            navLabels[i].setTextColor(active ? Theme.action : Theme.faint);
            navLabels[i].setTypeface(active ? Theme.medium() : Theme.sans());
            navIcons[i].setColorFilter(active ? Theme.action : Theme.muted);
        }
    }

    public void setTab(int index) {
        tab = index;
        categoriesOpen = false;
        settingsSection = 0;
        render();
    }

    public void openCategories() {
        categoriesOpen = true;
        render();
    }

    /** Leaves the categories page and returns to the area it belongs to. */
    public void closeCategories() {
        categoriesOpen = false;
        render();
    }

    /** Opens one focused settings page; 0 returns to the hub. */
    public void openSettings(int section) {
        settingsSection = SettingsPage.normalizeSection(section);
        categoriesOpen = false;
        render();
    }

    public void render() {
        if (content == null) {
            return;
        }
        if (locked) {
            // A theme or configuration change must never replace the lock
            // screen with the financial content behind it.
            showLock();
            return;
        }
        if (!Prefs.onboarded(this) || setupActive) {
            renderSetup();
            return;
        }
        boolean sameScreen = lastRenderedTab == tab && lastCategoriesOpen == categoriesOpen
                && lastSettingsSection == settingsSection;
        int savedScrollY = 0;
        android.widget.ScrollView oldScroll = findScroll(content);
        if (sameScreen && oldScroll != null) {
            savedScrollY = oldScroll.getScrollY();
        }
        content.removeAllViews();
        nav.setVisibility(View.VISIBLE);
        View view;
        if (categoriesOpen) {
            String backLabel = getString(settingsSection == SettingsPage.SECTION_FINANCE
                    ? R.string.settings_finance : R.string.settings_title);
            view = CategoriesPage.build(this, backLabel);
        } else if (tab == TAB_SETTINGS && settingsSection != 0) {
            view = SettingsPage.buildSection(this, settingsSection);
        } else if (tab == TAB_POOLS) {
            view = PoolsPage.build(this);
        } else if (tab == TAB_RECORDS) {
            view = TxPage.build(this);
        } else if (tab == TAB_FIXED) {
            view = FixedPage.build(this);
        } else if (tab == TAB_SETTINGS) {
            view = SettingsPage.build(this);
        } else {
            view = HomePage.build(this);
        }
        content.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addMainAction();
        if (sameScreen && savedScrollY > 0) {
            final android.widget.ScrollView sv = findScroll(view);
            if (sv != null) {
                final int y = savedScrollY;
                sv.post(new Runnable() {
                    @Override
                    public void run() {
                        sv.scrollTo(0, y);
                    }
                });
            }
        }
        lastRenderedTab = tab;
        lastCategoriesOpen = categoriesOpen;
        lastSettingsSection = settingsSection;
        styleNav();
    }

    /** The first scroll container, so a re-render can restore its position. */
    private static android.widget.ScrollView findScroll(View root) {
        if (root instanceof android.widget.ScrollView) {
            return (android.widget.ScrollView) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                android.widget.ScrollView found = findScroll(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------- setup

    private void showSetup() {
        setupActive = true;
        lastSetupStep = -1;
        setupDirection = 1;
        // Keep a restored step after a configuration change; otherwise resume
        // the step held by the draft.
        setupStep = Math.max(setupStep, SetupFlow.resumeStep());
        renderSetup();
    }

    public void startSetup(int step) {
        int target = Math.max(0, Math.min(SetupFlow.STEPS - 1, step));
        setupDirection = target >= setupStep ? 1 : -1;
        setupActive = true;
        setupStep = target;
        render();
    }

    public void finishSetup() {
        setupActive = false;
        setupStep = 0;
        setupDirection = 1;
        lastSetupStep = -1;
        SetupFlow.reset();
        render();
    }

    private void renderSetup() {
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        actionDock.setVisibility(View.GONE);
        content.removeAllViews();
        View stepView = SetupFlow.build(this, setupStep, setupDirection);
        content.addView(stepView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        lastSetupStep = setupStep;
    }

    public void applyLookAndFeel() {
        applyLookAndFeel(null);
    }

    private void applyLookAndFeel(Configuration systemConfig) {
        boolean dark = "system".equals(Prefs.theme(this)) && systemConfig != null
                ? (systemConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES
                : isDarkMode(this);
        setTheme(themeRes(systemConfig));
        Money.configure(this);
        Theme.init(dark);
        applySystemBars();
        if (root != null) {
            root.setBackgroundColor(Theme.bg);
        }
        if (navWrap != null) {
            navWrap.setBackgroundColor(Theme.bg);
        }
        if (actionDock != null) {
            actionDock.setBackgroundColor(Theme.bg);
        }
        lastSetupStep = -1;
        render();
    }

    // -------------------------------------------------------------------- lock

    /** Hide financial data from screenshots and the recent-apps thumbnail. */
    public void applyPrivacyFlags() {
        if (Prefs.lock(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    private void showLock() {
        Sheet.dismissAll();
        locked = true;
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        actionDock.setVisibility(View.GONE);
        content.removeAllViews();

        LinearLayout col = Comp.col(this);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Theme.dp(this, 28), 0, Theme.dp(this, 28), 0);
        col.setBackgroundColor(Theme.bg);

        TextView title = Comp.display(this, getString(R.string.lock_title), Theme.T_TITLE, Theme.text);
        title.setTypeface(Theme.medium());
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView body = Comp.muted(this, getString(R.string.lock_body), 14);
        body.setGravity(Gravity.CENTER);
        body.setPadding(0, Theme.dp(this, 12), 0, Theme.dp(this, 24));
        col.addView(body);

        col.addView(Comp.primary(this, getString(R.string.lock_unlock),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        requestCredentials();
                    }
                }));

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

    // ------------------------------------------------------------- permissions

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
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 44) {
            pendingPermission = 0;
            Reminders.schedule(this);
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
                handleUpdateIntent();
            } else {
                showLock();
            }
        }
    }

    /** Wipes the data and starts the app from scratch, as if freshly installed. */
    public void restartFresh() {
        Prefs.setOnboarded(this, false);
        Prefs.setLastMonth(this, "");
        Prefs.setIncomeBookedMonth(this, "");
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finishAffinity();
    }

    private boolean hasData() {
        return !db.pools().isEmpty() || !db.entries("all", 0, null, 1).isEmpty();
    }

    // ----------------------------------------------------------------- helpers

    public String s(int res) {
        return getString(res);
    }

    public String s(int res, Object... args) {
        return getString(res, args);
    }

    public void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void registerBackNavigation() {
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            handleBack();
                        }
                    });
        }
    }

    /**
     * One back path for both the gesture and the button. The activity's
     * onBackPressed is not called on API 33+ when predictive back is enabled,
     * so the dispatcher callback is the real entry point there.
     */
    private void handleBack() {
        if (locked) {
            // Never show the app behind the lock; leaving the task is safe.
            moveTaskToBack(true);
            return;
        }
        if (setupActive) {
            if (setupStep > 0) {
                // The footer's back link captures the step; system back must
                // do the same or edits disappear when the step is rebuilt.
                SetupFlow.capture(this, setupStep);
                startSetup(setupStep - 1);
                return;
            }
            if (Prefs.onboarded(this)) {
                finishSetup();
                return;
            }
            finish();
            return;
        }
        if (categoriesOpen) {
            categoriesOpen = false;
            render();
            return;
        }
        if (tab == TAB_SETTINGS && settingsSection != 0) {
            settingsSection = 0;
            render();
            return;
        }
        if (tab != TAB_HOME) {
            setTab(TAB_HOME);
            return;
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }
}
