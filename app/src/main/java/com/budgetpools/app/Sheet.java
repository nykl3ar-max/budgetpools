package com.budgetpools.app;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Map;
import java.util.WeakHashMap;

/** Full-width bottom sheet with a fixed action row above the keyboard. */
public class Sheet {

    /** All windows created by this app, so the lock screen can dismiss them. */
    private static final Map<Dialog, Boolean> OPEN_DIALOGS = new WeakHashMap<>();

    /** Track a dialog and hide it from screenshots while the app is locked. */
    public static void secureWindow(Dialog dialog, Context c) {
        if (dialog == null) {
            return;
        }
        synchronized (OPEN_DIALOGS) {
            OPEN_DIALOGS.put(dialog, Boolean.TRUE);
        }
        if (dialog.getWindow() != null && Prefs.lock(c)) {
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    /** Close every app dialog before a lock screen or a background stop. */
    public static void dismissAll() {
        Dialog[] dialogs;
        synchronized (OPEN_DIALOGS) {
            dialogs = OPEN_DIALOGS.keySet().toArray(new Dialog[0]);
        }
        for (Dialog dialog : dialogs) {
            if (dialog != null && dialog.isShowing()) {
                try {
                    dialog.dismiss();
                } catch (Exception ignored) {
                    // A window that is already gone needs no further handling.
                }
            }
        }
    }

    public static Dialog show(Context c, String title, View body, String primary,
                              Dlg.Check check) {
        return show(c, title, body, primary, null, null, check);
    }
    public static Dialog show(final Context c, final String title, View body,
                              String primary, String neutral, final Dlg.Action neutralAction,
                              final Dlg.Check check) {
        return show(c, title, body, primary, neutral, neutralAction, check, true);
    }

    /** A sheet with a single primary action and no cancel button. */
    public static Dialog only(Context c, String title, View body, String primary,
                              Dlg.Check check) {
        return show(c, title, body, primary, null, null, check, false);
    }

    public static Dialog show(final Context c, final String title, View body,
                              String primary, String neutral, final Dlg.Action neutralAction,
                              final Dlg.Check check, boolean withCancel) {
        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final FrameLayout container = new FrameLayout(c);
        container.setBackgroundColor(Color.TRANSPARENT);
        container.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        final LinearLayout root = Comp.col(c);
        root.setClickable(true);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Theme.surface);
        float radius = Theme.dp(c, Theme.RADIUS_SHEET);
        background.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        root.setBackground(background);
        final int paddingLeft = Theme.dp(c, 20);
        final int paddingTop = Theme.dp(c, 4);
        final int paddingRight = Theme.dp(c, 20);
        final int paddingBottom = Theme.dp(c, 20);
        root.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);

        FrameLayout.LayoutParams rootParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rootParams.gravity = Gravity.BOTTOM;
        container.addView(root, rootParams);

        View handle = new View(c);
        handle.setBackground(Comp.shape(c, Theme.line, 1.5f, null));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(
                Theme.dp(c, 40), Theme.dp(c, 3));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.topMargin = Theme.dp(c, 8);
        root.addView(handle, handleParams);

        if (title != null && !title.isEmpty()) {
            LinearLayout head = Comp.row(c);
            head.setPadding(0, Theme.dp(c, 16), 0, 0);
            TextView heading = Comp.display(c, title, Theme.T_TITLE, Theme.text);
            heading.setTypeface(Theme.medium());
            Comp.oneLine(heading, 20, Theme.T_TITLE);
            head.addView(heading, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = Comp.text(c, "\u00D7", 24, Theme.muted, false);
            close.setGravity(Gravity.CENTER);
            close.setContentDescription(c.getString(R.string.a11y_close));
            close.setClickable(true);
            close.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
            Comp.press(close);
            head.addView(close, new LinearLayout.LayoutParams(
                    Theme.dp(c, 48), Theme.dp(c, 48)));
            root.addView(head);
        }

        final BodyScroll scroll = new BodyScroll(c);
        // The clipped next row is the scroll cue; the platform bar drew a bright
        // line across the right-hand chips and looked like a rendering fault.
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollParams.topMargin = Theme.dp(c, 8);
        root.addView(scroll, scrollParams);

        View actionLine = Comp.divider(c);
        LinearLayout.LayoutParams actionLineParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(c, 1)));
        actionLineParams.topMargin = Theme.dp(c, 16);
        root.addView(actionLine, actionLineParams);

        LinearLayout actions = Comp.row(c);
        actions.setPadding(0, Theme.dp(c, 12), 0, 0);
        if (withCancel) {
            TextView cancel = Comp.link(c, c.getString(R.string.action_cancel), Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dialog.dismiss();
                        }
                    });
            cancel.setPadding(Theme.dp(c, 4), Theme.dp(c, 12), Theme.dp(c, 16), Theme.dp(c, 12));
            actions.addView(cancel);
        }
        if (neutral != null) {
            TextView neutralView = Comp.link(c, neutral, Theme.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (neutralAction != null) {
                                neutralAction.run();
                            }
                            dialog.dismiss();
                        }
                    });
            neutralView.setPadding(Theme.dp(c, 8), Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));
            actions.addView(neutralView);
        }
        // One tap saves once: a double tap must not book the same entry twice.
        final boolean[] busy = {false};
        actions.addView(Comp.primary(c, primary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (busy[0]) {
                    return;
                }
                busy[0] = true;
                if (check == null || check.ok()) {
                    dialog.dismiss();
                } else {
                    busy[0] = false;
                }
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions);

        dialog.setContentView(container);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            window.setGravity(Gravity.BOTTOM);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.dimAmount = 0.6f;
            window.setAttributes(attributes);
            window.setWindowAnimations(R.style.SheetAnimation);
            configureWindow(window);
        }
        // Dialog.show() installs the decor and with it the window flags, so the
        // window setup has to run again once the window really exists.
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                Window shown = dialog.getWindow();
                if (shown != null) {
                    configureWindow(shown);
                    shown.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT);
                }
            }
        });

        final int[] imeHeight = {0};
        final int[] lastCap = {0};
        container.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int ime = 0;
                int bars = 0;
                int top = 0;
                int cutLeft = 0;
                int cutRight = 0;
                if (Build.VERSION.SDK_INT >= 30) {
                    ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                    bars = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
                    top = insets.getInsets(WindowInsets.Type.systemBars()).top;
                    android.graphics.Insets cut =
                            insets.getInsets(WindowInsets.Type.displayCutout());
                    cutLeft = cut.left;
                    cutRight = cut.right;
                    top = Math.max(top, cut.top);
                }
                // A tall sheet must stop below the status bar and, in landscape,
                // beside a cutout instead of growing underneath either.
                container.setPadding(cutLeft, top, cutRight, 0);
                int lift = imeLift(container, ime);
                imeHeight[0] = lift;
                root.setTranslationY(-lift);
                root.setPadding(paddingLeft, paddingTop, paddingRight,
                        paddingBottom + (ime > 0 ? 0 : bars));
                root.requestLayout();
                return insets;
            }
        });

        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                int available = container.getHeight() - imeHeight[0]
                        - container.getPaddingTop();
                if (available <= 0) {
                    return;
                }
                int chrome = root.getPaddingTop() + root.getPaddingBottom();
                for (int i = 0; i < root.getChildCount(); i++) {
                    View child = root.getChildAt(i);
                    if (child == scroll) {
                        continue;
                    }
                    ViewGroup.LayoutParams params = child.getLayoutParams();
                    int margins = 0;
                    if (params instanceof ViewGroup.MarginLayoutParams) {
                        ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) params;
                        margins = m.topMargin + m.bottomMargin;
                    }
                    chrome += child.getHeight() + margins;
                }
                final int cap = Math.max(Theme.dp(c, 140), available - chrome - Theme.dp(c, 16));
                if (cap != lastCap[0]) {
                    lastCap[0] = cap;
                    scroll.post(new Runnable() {
                        @Override
                        public void run() {
                            scroll.setMaxHeight(cap);
                        }
                    });
                }
                // Some IMEs draw a suggestion bar above the reported inset; keep the
                // action row above the visible keyboard, not behind it.
                if (imeHeight[0] > 0) {
                    int better = imeLift(container, imeHeight[0]);
                    if (better > imeHeight[0] + Theme.dp(c, 8)) {
                        imeHeight[0] = better;
                        root.setTranslationY(-better);
                    }
                }
            }
        });

        handle.setOnTouchListener(new View.OnTouchListener() {
            private float startY;
            private boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startY = event.getRawY();
                    dragging = true;
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE && dragging) {
                    float dy = Math.max(0f, event.getRawY() - startY);
                    root.setTranslationY(dy - imeHeight[0]);
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    dragging = false;
                    float dy = Math.max(0f, event.getRawY() - startY);
                    if (dy > Theme.dp(c, 110)) {
                        dialog.dismiss();
                    } else {
                        root.animate().translationY(-imeHeight[0]).setDuration(160).start();
                    }
                    return true;
                }
                return false;
            }
        });

        secureWindow(dialog, c);
        dialog.show();
        return dialog;
    }

    /**
     * The sheet window ends above the system bars. Drawing the dialog behind
     * them made three-button navigation paint its opaque black scrim over the
     * sheet; letting the activity own the bars keeps them in the app colour
     * and lets the window resize itself when the keyboard opens.
     */
    private static void configureWindow(Window window) {
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (Build.VERSION.SDK_INT < 30) {
            // Older dialogs keep their default bars: painting a light bar here
            // would leave white icons on paper, because only API 30+ can flip
            // the navigation icon colour for this window.
            return;
        }
        // Without this flag the window ignores navigationBarColor and the
        // system paints its default black bar below the sheet.
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setNavigationBarColor(Theme.bg);
        window.setNavigationBarContrastEnforced(false);
        window.setDecorFitsSystemWindows(true);
        WindowInsetsController controller = window.getInsetsController();
        if (controller != null) {
            int lightNav = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(Theme.dark ? 0 : lightNav, lightNav);
        }
    }

    /** Height of the visible IME including toolbars that are not part of the inset. */
    private static int imeLift(View container, int ime) {
        if (ime <= 0) {
            return 0;
        }
        int screenHeight = container.getRootView().getHeight();
        android.graphics.Rect frame = new android.graphics.Rect();
        container.getWindowVisibleDisplayFrame(frame);
        int visible = screenHeight - frame.bottom;
        if (frame.bottom <= 0 || visible <= 0 || visible > screenHeight) {
            return ime;
        }
        return Math.max(ime, visible);
    }

    /** A ScrollView that never grows past the space left between title and actions. */
    static class BodyScroll extends ScrollView {
        private int maxHeight = Integer.MAX_VALUE;

        BodyScroll(Context c) {
            super(c);
            setFillViewport(false);
        }

        void setMaxHeight(int px) {
            if (px == maxHeight) {
                return;
            }
            maxHeight = px;
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int size = MeasureSpec.getSize(heightMeasureSpec);
            int mode = MeasureSpec.getMode(heightMeasureSpec);
            int cap = maxHeight;
            if (mode == MeasureSpec.AT_MOST && size > 0) {
                cap = Math.min(cap, size);
            }
            if (cap == Integer.MAX_VALUE) {
                cap = size > 0 ? size : 0;
            }
            super.onMeasure(widthMeasureSpec,
                    MeasureSpec.makeMeasureSpec(Math.max(0, cap), MeasureSpec.AT_MOST));
        }
    }
}
