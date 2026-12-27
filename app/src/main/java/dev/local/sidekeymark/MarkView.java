package dev.local.sidekeymark;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** The mark: an orange pill with a white outline, visible on light and dark screens. */
final class MarkView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    MarkView(Context c) { super(c); }

    @Override protected void onDraw(Canvas canvas) {
        draw(canvas, paint, 0, 0, getWidth(), getHeight());
    }

    static void draw(Canvas canvas, Paint p, float l, float t, float r, float b) {
        float radius = Math.min(r - l, b - t) / 2f, inset = radius * 0.35f;
        p.setColor(0xFFFFFFFF);
        canvas.drawRoundRect(l, t, r, b, radius, radius, p);
        p.setColor(0xFFFF6D00);
        canvas.drawRoundRect(l + inset, t + inset, r - inset, b - inset, radius, radius, p);
    }
}
