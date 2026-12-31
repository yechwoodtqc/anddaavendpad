package com.saraandshmuel.anddaaven;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/**
 * Lightweight loading spinner for API 23 devices.
 *
 * The rotation is derived from uptime and invalidated directly rather than
 * using ValueAnimator or the system animator scale. It therefore remains
 * visibly animated even when accessibility/developer animation scales are 0.
 */
public final class PrayerLoadingIndicator extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private float density;

    public PrayerLoadingIndicator(Context context) {
        super(context);
        initialize(context);
    }

    public PrayerLoadingIndicator(Context context, AttributeSet attrs) {
        super(context, attrs);
        initialize(context);
    }

    public PrayerLoadingIndicator(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        initialize(context);
    }

    private void initialize(Context context) {
        density = context.getResources().getDisplayMetrics().density;
        float stroke = 3.5f * density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0x33305A83);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(0xFF1678B5);
        tipPaint.setStyle(Paint.Style.FILL);
        tipPaint.setColor(0xFF1678B5);
        setWillNotDraw(false);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setContentDescription("Loading prayer");
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = 5f * density;
        float side = Math.min(getWidth(), getHeight());
        float radius = Math.max(1f, side / 2f - inset);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        arcBounds.set(cx - radius, cy - radius, cx + radius, cy + radius);
        canvas.drawCircle(cx, cy, radius, trackPaint);

        float rotation = (SystemClock.uptimeMillis() % 720L) * 360f / 720f;
        canvas.save();
        canvas.rotate(rotation, cx, cy);
        canvas.drawArc(arcBounds, -90f, 105f, false, arcPaint);
        canvas.drawCircle(cx, cy - radius, 2.5f * density, tipPaint);
        canvas.restore();

        if (isShown() && getVisibility() == View.VISIBLE) {
            postInvalidateDelayed(16L);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postInvalidate();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == View.VISIBLE) postInvalidate();
    }
}
