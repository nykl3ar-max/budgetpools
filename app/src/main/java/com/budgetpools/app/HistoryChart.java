package com.budgetpools.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Six months of spending as plain bars. No axes, no grid, one accent. */
public class HistoryChart extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private long[] values = new long[0];
    private float shown;

    public HistoryChart(Context c) {
        super(c);
        text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10,
                c.getResources().getDisplayMetrics()));
        text.setTypeface(Theme.sans());
        setContentDescription("");
    }

    public void setValues(long[] data) {
        values = data == null ? new long[0] : data;
        StringBuilder description = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                description.append(", ");
            }
            description.append(Text.shortMonth(getContext(), i - (values.length - 1)))
                    .append(' ').append(Money.format(values[i]));
        }
        setContentDescription(description.toString());
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(520);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                shown = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (values.length == 0) {
            return;
        }
        int width = getWidth();
        int height = getHeight();
        Paint.FontMetrics fontMetrics = text.getFontMetrics();
        float labelHeight = fontMetrics.descent - fontMetrics.ascent
                + Theme.dp(getContext(), 4);
        float chartHeight = Math.max(1f, height - labelHeight);

        long max = 1;
        for (long value : values) {
            max = Math.max(max, value);
        }

        float slot = width / (float) values.length;
        float barWidth = Math.min(slot * 0.46f, Theme.dp(getContext(), 26));
        text.setTextAlign(Paint.Align.CENTER);

        // Baseline: the only rule the chart needs.
        paint.setColor(Theme.lineSoft);
        canvas.drawRect(0, chartHeight - 1, width, chartHeight, paint);

        for (int i = 0; i < values.length; i++) {
            float center = slot * i + slot / 2f;
            float barHeight = (chartHeight - Theme.dp(getContext(), 8))
                    * (values[i] / (float) max) * shown;
            if (values[i] > 0 && barHeight < Theme.dp(getContext(), 2)) {
                barHeight = Theme.dp(getContext(), 2);
            }
            boolean current = i == values.length - 1;
            paint.setColor(current ? Theme.accent : Theme.alpha(Theme.muted, 0.34f));
            rect.set(center - barWidth / 2f, chartHeight - barHeight,
                    center + barWidth / 2f, chartHeight - 1);
            float radius = Math.min(Theme.dp(getContext(), 2f), barWidth / 2f);
            canvas.drawRoundRect(rect, radius, radius, paint);

            text.setColor(current ? Theme.text : Theme.faint);
            String label = Text.shortMonth(getContext(), i - (values.length - 1));
            canvas.drawText(label, center,
                    height - Theme.dp(getContext(), 2) - fontMetrics.descent, text);
        }
    }
}
