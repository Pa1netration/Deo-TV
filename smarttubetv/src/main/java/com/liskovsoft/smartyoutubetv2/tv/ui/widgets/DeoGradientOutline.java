package com.liskovsoft.smartyoutubetv2.tv.ui.widgets;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Static transparent-center focus ring; no bitmap allocation or real-time blur. */
public final class DeoGradientOutline extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float radius;
    private final float stroke;

    public DeoGradientOutline(float radius, float stroke) {
        this.radius = radius;
        this.stroke = Math.max(1f, stroke);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(this.stroke);
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        rect.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
        rect.inset(stroke / 2f, stroke / 2f);
        if (bounds.width() > 0 && bounds.height() > 0) {
            paint.setShader(new LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                    new int[]{0xff328dec, 0xff7553ed, 0xffd05cb8}, null, Shader.TileMode.CLAMP));
        }
    }

    @Override public void draw(Canvas canvas) {
        if (rect.width() > 0 && rect.height() > 0) {
            float r = Math.max(0f, radius - stroke / 2f);
            canvas.drawRoundRect(rect, r, r, paint);
        }
    }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
