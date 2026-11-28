package com.budgetpools.app;

import android.app.Dialog;
import android.content.Context;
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
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Bottom sheet that replaces the platform dialog for forms and details. */
public class Sheet {

    public static Dialog show(Context c, String title, View body, String primary,
                              Dlg.Check check) {
        return show(c, title, body, primary, null, null, check);
    }

    public static Dialog show(final Context c, final String title, View body,
                              String primary, String neutral, final Dlg.Action neutralAction,
                              final Dlg.Check check) {
        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        // Full-screen, transparent host so the sheet can lift itself above the keyboard.
        final FrameLayout container = new FrameLayout(c);
        container.setBackgroundColor(Color.TRANSPARENT);
        container.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        final LinearLayout root = Ui.column(c);
        root.setClickable(true);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Ui.pal.surface);
        float radius = Ui.dp(c, 22);
        background.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        root.setBackground(background);
        final int paddingLeft = Ui.dp(c, 20);
        final int paddingTop = Ui.dp(c, 8);
        final int paddingRight = Ui.dp(c, 20);
        final int paddingBottom = Ui.dp(c, 20);
        root.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);

        FrameLayout.LayoutParams rootParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rootParams.gravity = Gravity.BOTTOM;
        container.addView(root, rootParams);

        final View handle = new View(c);
        handle.setBackground(Ui.shape(c, Ui.pal.line, 2, null));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(
                Ui.dp(c, 36), Ui.dp(c, 4));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.topMargin = Ui.dp(c, 4);
        root.addView(handle, handleParams);

        if (title != null && !title.isEmpty()) {
            TextView heading = Ui.heading(c, title, 19);
            heading.setPadding(0, Ui.dp(c, 14), 0, 0);
            root.addView(heading);
        }

        final BodyScroll scroll = new BodyScroll(c);
        scroll.addView(body);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollParams.topMargin = Ui.dp(c, 12);
        root.addView(scroll, scrollParams);

        LinearLayout actions = Ui.row(c);
        actions.setPadding(0, Ui.dp(c, 14), 0, 0);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cancelParams.rightMargin = Ui.dp(c, 8);
        actions.addView(Ui.buttonSecondary(c, c.getString(R.string.action_cancel),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dialog.dismiss();
                    }
                }), cancelParams);
        if (neutral != null) {
            TextView neutralView = Ui.link(c, neutral, Ui.pal.muted,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (neutralAction != null) {
                                neutralAction.run();
                                dialog.dismiss();
                            }
                        }
                    });
            neutralView.setPadding(Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10));
            actions.addView(neutralView);
        }
        actions.addView(Ui.buttonPrimary(c, primary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (check == null || check.ok()) {
                    dialog.dismiss();
                }
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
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
            attributes.dimAmount = 0.55f;
            window.setAttributes(attributes);
            window.setWindowAnimations(R.style.SheetAnimation);
            if (Build.VERSION.SDK_INT >= 30) {
                // The sheet handles the keyboard itself, so the window never gets resized.
                window.setDecorFitsSystemWindows(false);
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
            } else {
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
        }

        final int[] imeHeight = {0};
        final int[] lastCap = {0};
        container.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int ime = 0;
                int bars = 0;
                if (Build.VERSION.SDK_INT >= 30) {
                    ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                    bars = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
                }
                imeHeight[0] = ime;
                root.setTranslationY(-ime);
                root.setPadding(paddingLeft, paddingTop, paddingRight,
                        paddingBottom + (ime > 0 ? 0 : bars));
                root.requestLayout();
                return insets;
            }
        });

        // Keep the actions above the keyboard: the body scrolls, the buttons do not.
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                int available = container.getHeight() - imeHeight[0];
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
                final int cap = Math.max(Ui.dp(c, 140), available - chrome - Ui.dp(c, 16));
                if (cap != lastCap[0]) {
                    lastCap[0] = cap;
                    scroll.post(new Runnable() {
                        @Override
                        public void run() {
                            scroll.setMaxHeight(cap);
                        }
                    });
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
                    if (dy > Ui.dp(c, 110)) {
                        dialog.dismiss();
                    } else {
                        root.animate().translationY(-imeHeight[0]).setDuration(160).start();
                    }
                    return true;
                }
                return false;
            }
        });

        dialog.show();
        return dialog;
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
