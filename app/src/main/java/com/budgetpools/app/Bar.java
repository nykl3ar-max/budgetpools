package com.budgetpools.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Flat progress bar with a rounded track and a rounded fill. */
public class Bar extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float fraction;
    private int fill;
    private int track;

    public Bar(Context c) {
        super(c);
        paint.setStyle(Paint.Style.FILL);
    }

    public void set(float fraction, int fill, int track) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        this.fill = fill;
        this.track = track;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float r = h / 2f;
        paint.setColor(track);
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, r, r, paint);
        if (fraction <= 0.001f) {
            return;
        }
        paint.setColor(fill);
        float filled = Math.max(h, w * fraction);
        rect.set(0, 0, Math.min(w, filled), h);
        canvas.drawRoundRect(rect, r, r, paint);
    }
}
