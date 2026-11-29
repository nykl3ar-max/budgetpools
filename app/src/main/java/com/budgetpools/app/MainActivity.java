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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** App shell: four tabs, the setup flow and the lock screen. */
public class MainActivity extends Activity {

    public static final String EXTRA_UPDATE_CHECK = "check_update";

    public static final int TAB_HOME = 0;
    public static final int TAB_RECORDS = 1;
    public static final int TAB_FIXED = 2;
    public static final int TAB_SETTINGS = 3;

    private static final int REQ_LOCK = 41;

    Db db;
    int tab = TAB_HOME;
    boolean categoriesOpen;
    String categoriesKind = "expense";
    boolean locked;
    boolean unlocked;

    int recordsFilter = 0;
    boolean recordsAllTime;
    boolean recordsAnalysisOpen;
    int recordsMonthOffset;
    String recordsQuery = "";

    boolean setupActive;
    int setupStep;
    private int lastSetupStep = -1;
    private int pendingPermission = 0;

    private LinearLayout root;
    private FrameLayout content;
    private LinearLayout navWrap;
    private View navDivider;
    private LinearLayout nav;
    private final TextView[] navLabels = new TextView[4];
    private final ImageView[] navIcons = new ImageView[4];
    private int lastRenderedTab = -1;
    private boolean lastCategoriesOpen;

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
        Theme.init(isDarkMode(this), Prefs.accent(this));
        applySystemBars();
        MonthEngine.ensure(this);
        if (!Prefs.onboarded(this) && hasData()) {
            Prefs.setOnboarded(this, true);
        }
        buildShell();
        if (!Prefs.onboarded(this) || SetupFlowActive()) {
            showSetup();
            return;
        }
        if (Prefs.lock(this)) {
            showLock();
            return;
        }
        render();
    }

    private boolean SetupFlowActive() {
        return setupActive;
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

    // ------------------------------------------------------------------- shell

    private void applySystemBars() {
        getWindow().setStatusBarColor(Theme.bg);
        getWindow().setNavigationBarColor(Theme.bg);
        int flags = getWindow().getDecorView().getSystemUiVisibility();
        if (Theme.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        navWrap.setBackgroundColor(Theme.bg);
        navDivider = Comp.divider(this);
        navWrap.addView(navDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(this, 1))));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(Theme.dp(this, 4), Theme.dp(this, 8), Theme.dp(this, 4),
                Theme.dp(this, 10));

        String[] labels = {
                getString(R.string.nav_home),
                getString(R.string.nav_records),
                getString(R.string.nav_fixed),
                getString(R.string.nav_settings)
        };
        int[] icons = {R.drawable.ic_home, R.drawable.ic_list, R.drawable.ic_clock,
                R.drawable.ic_sliders};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = Comp.col(this);
            item.setGravity(Gravity.CENTER);
            ImageView icon = Comp.icon(this, icons[i], Theme.muted, 22);
            item.addView(icon);
            TextView label = Comp.text(this, labels[i], 10.5f, Theme.muted, false);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Theme.dp(this, 4), 0, 0);
            item.addView(label);

            // Aktiver Dot-Indicator
            View activeDot = new View(this);
            activeDot.setTag("active_dot_" + i);
            android.graphics.drawable.GradientDrawable dotShape =
                    new android.graphics.drawable.GradientDrawable();
            dotShape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dotShape.setColor(Theme.accent);
            activeDot.setBackground(dotShape);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                    Theme.dp(this, 5), Theme.dp(this, 5));
            dotParams.gravity = Gravity.CENTER_HORIZONTAL;
            dotParams.topMargin = Theme.dp(this, 3);
            activeDot.setLayoutParams(dotParams);
            activeDot.setVisibility(View.INVISIBLE);
            item.addView(activeDot);

            item.setPadding(0, Theme.dp(this, 6), 0, Theme.dp(this, 2));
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
            public android.view.WindowInsets onApplyWindowInsets(View v,
                                                                android.view.WindowInsets insets) {
                int bottom = insets.getSystemWindowInsetBottom();
                nav.setPadding(Theme.dp(MainActivity.this, 4), Theme.dp(MainActivity.this, 8),
                        Theme.dp(MainActivity.this, 4),
                        Theme.dp(MainActivity.this, 10) + bottom);
                return insets;
            }
        });

        setContentView(root);
    }

    private void styleNav() {
        for (int i = 0; i < navLabels.length; i++) {
            boolean active = !categoriesOpen && tab == i;
            navLabels[i].setTextColor(active ? Theme.accent : Theme.muted);
            navLabels[i].setTypeface(active
                    ? android.graphics.Typeface.DEFAULT_BOLD
                    : android.graphics.Typeface.DEFAULT);
            navIcons[i].setColorFilter(active ? Theme.accent : Theme.muted);
            // Dot-Indicator sichtbar/unsichtbar schalten und Farbe aktualisieren
            LinearLayout item = (LinearLayout) navIcons[i].getParent();
            if (item != null && item.getChildCount() > 2) {
                View dotView = item.getChildAt(2);
                if (dotView.getBackground() instanceof android.graphics.drawable.GradientDrawable) {
                    ((android.graphics.drawable.GradientDrawable) dotView.getBackground())
                            .setColor(Theme.accent);
                }
                dotView.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            }
        }
    }

    public void setTab(int index) {
        tab = index;
        categoriesOpen = false;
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
        boolean sameScreen = lastRenderedTab == tab && lastCategoriesOpen == categoriesOpen;
        int savedScrollY = 0;
        if (sameScreen && content.getChildCount() > 0
                && content.getChildAt(0) instanceof android.widget.ScrollView) {
            savedScrollY = content.getChildAt(0).getScrollY();
        }
        content.removeAllViews();
        nav.setVisibility(View.VISIBLE);
        View view;
        if (categoriesOpen) {
            view = CategoriesPage.build(this);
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
        if (!sameScreen) {
            Comp.fadeIn(view);
        } else if (savedScrollY > 0 && view instanceof android.widget.ScrollView) {
            final android.widget.ScrollView sv = (android.widget.ScrollView) view;
            final int y = savedScrollY;
            sv.post(new Runnable() {
                @Override
                public void run() {
                    sv.scrollTo(0, y);
                }
            });
        }
        lastRenderedTab = tab;
        lastCategoriesOpen = categoriesOpen;
        styleNav();
    }

    // ------------------------------------------------------------------- setup

    private void showSetup() {
        setupActive = true;
        setupStep = SetupFlow.resumeStep();
        renderSetup();
    }

    public void startSetup(int step) {
        setupActive = true;
        setupStep = Math.max(0, Math.min(SetupFlow.STEPS - 1, step));
        render();
    }

    public void finishSetup() {
        setupActive = false;
        setupStep = 0;
        lastSetupStep = -1;
        SetupFlow.reset();
        render();
    }

    private void renderSetup() {
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        content.removeAllViews();
        View stepView = SetupFlow.build(this, setupStep);
        content.addView(stepView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (lastSetupStep != setupStep) {
            lastSetupStep = setupStep;
        }
    }

    public void applyLookAndFeel() {
        Money.configure(this);
        Theme.init(isDarkMode(this), Prefs.accent(this));
        applySystemBars();
        if (root != null) {
            root.setBackgroundColor(Theme.bg);
        }
        if (navWrap != null) {
            navWrap.setBackgroundColor(Theme.bg);
        }
        if (navDivider != null) {
            navDivider.setBackgroundColor(Theme.line);
        }
        lastSetupStep = -1;
        render();
    }

    public void applyLanguage() {
        Money.configure(this);
        recreate();
    }

    // -------------------------------------------------------------------- lock

    private void showLock() {
        locked = true;
        if (content == null) {
            return;
        }
        nav.setVisibility(View.GONE);
        content.removeAllViews();

        LinearLayout col = Comp.col(this);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Theme.dp(this, 28), 0, Theme.dp(this, 28), 0);
        col.setBackgroundColor(Theme.bg);

        TextView title = Comp.heading(this, getString(R.string.lock_title));
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView body = Comp.muted(this, getString(R.string.lock_body), 14);
        body.setGravity(Gravity.CENTER);
        body.setPadding(0, Theme.dp(this, 10), 0, Theme.dp(this, 22));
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
            } else {
                showLock();
            }
        }
    }

    /** Wipes the data and starts the app from scratch, as if freshly installed. */
    public void restartFresh() {
        Prefs.setOnboarded(this, false);
        Prefs.setLastMonth(this, "");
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

    public void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast(getString(R.string.update_unavailable, 0));
        }
    }

    @Override
    public void onBackPressed() {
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
