package com.budgetpools.app;

import android.content.Context;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

/** Shared motion values so every transition feels the same. */
public class Motion {

    public static final long QUICK = 180;
    public static final long STANDARD = 240;
    public static final long COUNT = 480;

    static boolean reduced(Context c) {
        try {
            return Settings.Global.getFloat(c.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    static long duration(Context c, long value) {
        return reduced(c) ? 0L : value;
    }

    /** Fade and short lift, used when a whole screen appears. */
    public static void fadeUp(View v) {
        Context c = v.getContext();
        v.setAlpha(0f);
        v.setTranslationY(Ui.dp(c, 10));
        v.animate().alpha(1f).translationY(0f)
                .setDuration(duration(c, STANDARD))
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /** Horizontal shared axis: 1 slides in from the right, -1 from the left. */
    public static void slideIn(View v, int direction) {
        Context c = v.getContext();
        v.setAlpha(0f);
        v.setTranslationX(Ui.dp(c, 28) * direction);
        v.animate().alpha(1f).translationX(0f)
                .setDuration(duration(c, STANDARD))
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /** Children rise in with a small stagger; the first eight are enough. */
    public static void stagger(ViewGroup group) {
        int count = Math.min(group.getChildCount(), 8);
        for (int i = 0; i < count; i++) {
            View child = group.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(Ui.dp(group.getContext(), 12));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(i * 30L)
                    .setDuration(duration(group.getContext(), 280))
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    /** Counts an amount up once, so a changed balance is noticeable. */
    public static void count(final android.widget.TextView view, long from, final long to) {
        Context c = view.getContext();
        if (reduced(c) || from == to) {
            view.setText(Money.format(to));
            return;
        }
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(COUNT);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator animation) {
                float t = animation.getAnimatedFraction();
                long value = Math.round(from + (to - from) * (double) t);
                view.setText(Money.format(value));
            }
        });
        animator.start();
    }

    public static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, android.view.MotionEvent event) {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.97f).scaleY(0.97f)
                            .setDuration(reduced(view.getContext()) ? 0 : 90).start();
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                        || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f)
                            .setDuration(reduced(view.getContext()) ? 0 : 140).start();
                }
                return false;
            }
        });
    }

    public static void haptic(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }
}
