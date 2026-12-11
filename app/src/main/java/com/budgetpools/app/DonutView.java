package com.budgetpools.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Lightweight animated donut; selection is driven by the legend. */
public class DonutView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private long[] values = new long[0];
    private int[] colors = new int[0];
    private float progress = 1f;
    private int selected = -1;
    private float stroke;

    public DonutView(Context c) {
        super(c);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.BUTT);
        stroke = Theme.dp(c, 10);
    }

    public void setData(long[] values, int[] colors) {
        this.values = values == null ? new long[0] : values;
        this.colors = colors == null ? new int[0] : colors;
        selected = -1;
        progress = 0f;
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(240);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                progress = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
        invalidate();
    }

    public void setSelected(int index) {
        selected = index;
        invalidate();
    }

    public int size() {
        return values.length;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        if (size <= 0) {
            return;
        }
        float inset = stroke / 2f + Theme.dp(getContext(), 4);
        rect.set((getWidth() - size) / 2f + inset, (getHeight() - size) / 2f + inset,
                (getWidth() + size) / 2f - inset, (getHeight() + size) / 2f - inset);
        paint.setStrokeWidth(stroke);
        paint.setColor(Theme.lineSoft);
        canvas.drawArc(rect, 0f, 360f, false, paint);

        long total = 0;
        for (long value : values) {
            total += Math.max(0, value);
        }
        if (total <= 0) {
            return;
        }
        float angle = -90f;
        float gap = values.length > 1 ? 2f : 0f;
        for (int i = 0; i < values.length; i++) {
            float sweep = Math.max(0, values[i]) * 360f / total;
            paint.setStrokeWidth(i == selected ? stroke + Theme.dp(getContext(), 2) : stroke);
            paint.setColor(colors.length > i ? colors[i] : Theme.muted);
            paint.setAlpha(i == selected || selected < 0 ? 255 : 110);
            canvas.drawArc(rect, angle + gap / 2f, Math.max(0f, sweep - gap),
                    false, paint);
            angle += sweep;
        }
        paint.setAlpha(255);
    }
}
