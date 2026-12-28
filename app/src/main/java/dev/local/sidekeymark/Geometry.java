package dev.local.sidekeymark;

/**
 * Pure maths. A spot is saved as {edge, fraction along that edge} in the screen's natural
 * (rotation 0) orientation, because the side key never moves relative to the frame.
 */
final class Geometry {
    static final int LEFT = 0, TOP = 1, RIGHT = 2, BOTTOM = 3;

    private Geometry() {}

    /** Current-rotation point -> natural point. w and h are the NATURAL width and height. */
    static float[] toNatural(float x, float y, int rotation, int w, int h) {
        switch (rotation) {
            case 1: return new float[]{w - y, x};
            case 2: return new float[]{w - x, h - y};
            case 3: return new float[]{y, h - x};
            default: return new float[]{x, y};
        }
    }

    /** Natural point -> current-rotation point. */
    static float[] fromNatural(float x, float y, int rotation, int w, int h) {
        switch (rotation) {
            case 1: return new float[]{y, w - x};
            case 2: return new float[]{w - x, h - y};
            case 3: return new float[]{h - y, x};
            default: return new float[]{x, y};
        }
    }

    static int nearestEdge(float x, float y, int w, int h) {
        float[] d = {x, y, w - x, h - y};
        int best = 0;
        for (int i = 1; i < 4; i++) if (d[i] < d[best]) best = i;
        return best;
    }

    /** Touch point in the current rotation -> {natural edge, fraction}. */
    static float[] snap(float x, float y, int rotation, int w, int h) {
        float[] n = toNatural(x, y, rotation, w, h);
        int edge = nearestEdge(n[0], n[1], w, h);
        float f = (edge == LEFT || edge == RIGHT) ? n[1] / h : n[0] / w;
        return new float[]{edge, Math.max(0f, Math.min(1f, f))};
    }

    /** Saved spot -> {left, top, width, height} of the mark in the current rotation. */
    static int[] rect(int edge, float fraction, int rotation, int w, int h, int length, int thick) {
        float nx = edge == LEFT ? 0 : edge == RIGHT ? w : fraction * w;
        float ny = edge == TOP ? 0 : edge == BOTTOM ? h : fraction * h;
        float[] c = fromNatural(nx, ny, rotation, w, h);
        boolean swap = rotation % 2 == 1;
        int cw = swap ? h : w, ch = swap ? w : h;
        boolean naturalVertical = edge == LEFT || edge == RIGHT;
        boolean vertical = naturalVertical != swap;
        int mw = vertical ? thick : length, mh = vertical ? length : thick;
        int left = clamp(Math.round(c[0] - mw / 2f), cw - mw);
        int top = clamp(Math.round(c[1] - mh / 2f), ch - mh);
        return new int[]{left, top, mw, mh};
    }

    /** Which edge of the screen, as it is held now, a natural edge has become. */
    static int screenEdge(int edge, int rotation) { return (edge - rotation + 4) % 4; }

    /**
     * Like rect(), plus {screen edge, distance along the mark to the key's center}. A long mark near
     * a corner is pushed along by the clamp, so the key is not always at its middle.
     */
    static int[] layout(int edge, float fraction, int rotation, int w, int h, int length, int thick, int key) {
        int[] r = rect(edge, fraction, rotation, w, h, length, thick);
        int[] k = rect(edge, fraction, rotation, w, h, key, thick);
        int now = screenEdge(edge, rotation);
        int along = now == LEFT || now == RIGHT ? 1 : 0;
        return new int[]{r[0], r[1], r[2], r[3], now, k[along] + key / 2 - r[along]};
    }

    private static int clamp(int v, int max) { return Math.max(0, Math.min(max, v)); }
}
