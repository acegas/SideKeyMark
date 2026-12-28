package dev.local.sidekeymark;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** The mark, in whichever style and color was chosen. */
final class MarkView extends View {
    // Saved by position, so only ever add to the end of these lists.
    static final int PILL = 0, BULGE = 1, BOUNCE = 2, GLOW = 3, BADGE = 4, ARROWS = 5;
    static final String[] STYLES = {"Pill", "Bezel bulge", "Bounce", "Edge glow", "Fingerprint", "Arrows"};
    /** {length along the edge, depth into the screen}, in dp. */
    static final int[][] SIZE = {{72, 8}, {132, 22}, {72, 28}, {220, 56}, {64, 60}, {72, 56}};
    static final String[] COLOR_NAMES = {"Orange", "Blue", "Green", "Pink", "White"};
    static final int[] COLORS = {0xFFFF6D00, 0xFF0A84FF, 0xFF30D158, 0xFFFF2D92, 0xFFFFFFFF};

    private static final int DARK = 0xFF202020;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int style, color, edge = Geometry.RIGHT;
    private float anchor, dp, phase = 1f;
    private boolean pulsing;
    private ValueAnimator pulse;

    MarkView(Context c) { super(c); }

    /** anchor: how far along this view the key's center is. dp: pixels per dp, smaller for previews. */
    void set(int style, int color, int edge, float anchor, float dp) {
        this.style = style;
        this.color = color;
        this.edge = edge;
        this.anchor = anchor;
        this.dp = dp;
        invalidate();
    }

    void setPulsing(boolean on) {
        pulsing = on;
        if (on && pulse == null && getWindowVisibility() == VISIBLE) {
            pulse = ValueAnimator.ofFloat(1f, 0f);
            pulse.setDuration(450);
            pulse.setRepeatMode(ValueAnimator.REVERSE);
            pulse.setRepeatCount(ValueAnimator.INFINITE);
            pulse.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    phase = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            pulse.start();
        } else if (!on) {
            stop();
        }
    }

    private void stop() {
        if (pulse != null) { pulse.cancel(); pulse = null; }
        phase = 1f;
        invalidate();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility != VISIBLE) stop(); else setPulsing(pulsing);
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        draw(canvas, paint, style, color, edge, anchor, getWidth(), getHeight(), dp, phase);
    }

    /** phase runs 1 -> 0 -> 1 while flashing; 1 is the mark at its strongest. */
    static void draw(Canvas c, Paint p, int style, int color, int edge, float anchor,
                     float w, float h, float dp, float phase) {
        // From here on the key is at (0, 0), x points into the screen and y runs along the edge.
        float turn = edge == Geometry.LEFT ? 0 : edge == Geometry.TOP ? 90 : edge == Geometry.RIGHT ? 180 : 270;
        c.save();
        c.translate(edge == Geometry.LEFT ? 0 : edge == Geometry.RIGHT ? w : anchor,
                edge == Geometry.TOP ? 0 : edge == Geometry.BOTTOM ? h : anchor);
        c.rotate(turn);
        c.scale(dp, dp);
        p.setStyle(Paint.Style.FILL);
        switch (style) {
            case BULGE: bulge(c, p, color, phase); break;
            case BOUNCE: pill(c, p, color, 18 * (1 - phase * phase), 8, 34, 1f); break; // quick off the edge, slow at the top
            case GLOW: glow(c, p, color, phase); break;
            case BADGE: badge(c, p, color, turn, phase); break;
            case ARROWS: arrows(c, p, color, phase); break;
            default: pill(c, p, color, 0, 8, 36, 0.35f + 0.65f * phase);
        }
        c.restore();
    }

    /** White around most colors, dark around light ones, so the mark shows on any background. */
    private static int contrast(int color) {
        int light = (Color.red(color) * 3 + Color.green(color) * 6 + Color.blue(color)) / 10;
        return light > 200 ? DARK : 0xFFFFFFFF;
    }

    private static int fade(int color, float alpha) {
        return (color & 0xFFFFFF) | (Math.round(255 * alpha) << 24);
    }

    private static void pill(Canvas c, Paint p, int color, float x, float thick, float half, float alpha) {
        float r = thick / 2, in = r * 0.35f;
        p.setColor(fade(contrast(color), alpha));
        c.drawRoundRect(x, -half, x + thick, half, r, r, p);
        p.setColor(fade(color, alpha));
        c.drawRoundRect(x + in, in - half, x + thick - in, half - in, r, r, p);
    }

    /** The bezel swells into the screen. The colored rim keeps it visible on black. */
    private static void bulge(Canvas c, Paint p, int color, float phase) {
        float d = 9 + 11 * phase;
        Path path = new Path();
        path.moveTo(-2, -64);
        path.cubicTo(0, -44, d, -48, d, -26);
        path.lineTo(d, 26);
        path.cubicTo(d, 48, 0, 44, -2, 64);
        p.setColor(0xFF000000);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(color);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private static void glow(Canvas c, Paint p, int color, float phase) {
        float a = 0.45f + 0.55f * phase;
        c.save();
        c.scale(34 + 20 * phase, 108);
        p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(0, 0, 1, new int[]{fade(color, a), fade(color, a * 0.45f), fade(color, 0)},
                new float[]{0, 0.45f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, 1, p);
        p.setShader(null);
        c.restore();
    }

    private static void badge(Canvas c, Paint p, int color, float turn, float phase) {
        float x = -10 * (1 - phase); // slides partly behind the edge and back
        int ink = contrast(color);
        p.setColor(ink);
        c.drawRoundRect(x - 30, -30, x + 54, 30, 24, 24, p);
        p.setColor(color);
        c.drawRoundRect(x - 30, -28, x + 52, 28, 22, 22, p);
        c.save();
        c.translate(x + 28, 0);
        c.rotate(-turn); // keep the fingerprint upright
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.4f);
        p.setColor(ink);
        float[] legs = {11, 13, 11, 6};
        for (int i = 0; i < 4; i++) {
            float r = 1.5f + i * 4.5f, top = -2;
            Path ridge = new Path();
            ridge.moveTo(-r, top + legs[i] * (i % 2 == 0 ? 1f : 0.7f));
            ridge.lineTo(-r, top);
            ridge.arcTo(-r, top - r, r, top + r, 180, 180, false);
            ridge.lineTo(r, top + legs[i]);
            c.drawPath(ridge, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private static void arrows(Canvas c, Paint p, int color, float phase) {
        Path path = new Path();
        for (int i = 0; i < 2; i++) {
            float x = 5 + i * 17 + 10 * (1 - phase);
            path.moveTo(x + 14, -18);
            path.lineTo(x, 0);
            path.lineTo(x + 14, 18);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(9);
        p.setColor(contrast(color));
        c.drawPath(path, p);
        p.setStrokeWidth(5.5f);
        p.setColor(color);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }
}
