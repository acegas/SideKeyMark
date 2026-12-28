package dev.local.sidekeymark;

public class LogicTest {
    static int n;
    static void ok(boolean b, String m) { n++; if (!b) throw new AssertionError(m); }

    public static void main(String[] a) {
        int W = 1000, H = 1400;
        for (int r = 0; r < 4; r++) for (int x = 0; x <= W; x += 100) for (int y = 0; y <= H; y += 100) {
            float[] c = Geometry.fromNatural(x, y, r, W, H), b = Geometry.toNatural(c[0], c[1], r, W, H);
            ok(b[0] == x && b[1] == y, "round trip " + r);
        }
        // Key on the natural right edge, 30% down. Phone turned counter-clockwise (rotation 1) -> top edge.
        int[][] want = {{992, 384, 8, 72}, {384, 0, 72, 8}, {0, 944, 8, 72}, {944, 992, 72, 8}};
        for (int r = 0; r < 4; r++) {
            int[] g = Geometry.rect(Geometry.RIGHT, .3f, r, W, H, 72, 8);
            ok(java.util.Arrays.equals(g, want[r]), r + java.util.Arrays.toString(g));
            float[] s = Geometry.snap(g[0] + g[2] / 2f, g[1] + g[3] / 2f, r, W, H);
            ok(s[0] == Geometry.RIGHT && Math.abs(s[1] - .3f) < .001, "snap " + r);
        }
        int[] edges = {Geometry.RIGHT, Geometry.TOP, Geometry.LEFT, Geometry.BOTTOM};
        for (int r = 0; r < 4; r++) ok(Geometry.screenEdge(Geometry.RIGHT, r) == edges[r], "edge " + r);
        // Every mark length must point at the same spot, even when a corner pushes the mark along.
        for (int e = 0; e < 4; e++) for (int r = 0; r < 4; r++) for (float f = 0; f <= 1; f += .125f) {
            int[] k = Geometry.rect(e, f, r, W, H, 72, 8);
            int[] g = Geometry.layout(e, f, r, W, H, 220, 56, 72);
            boolean side = g[4] == Geometry.LEFT || g[4] == Geometry.RIGHT;
            ok(side ? g[1] + g[5] == k[1] + 36 : g[0] + g[5] == k[0] + 36, "anchor " + e + r + f);
            ok(g[4] == Geometry.LEFT ? g[0] == 0 : g[4] == Geometry.TOP ? g[1] == 0
                    : g[4] == Geometry.RIGHT ? g[0] + g[2] == (r % 2 == 1 ? H : W)
                    : g[1] + g[3] == (r % 2 == 1 ? W : H), "touches edge " + e + r + f);
        }
        ok(PromptTracker.matches("com.android.systemui", "", "BiometricPrompt", ""), "aosp");
        ok(PromptTracker.matches("com.samsung.android.biometrics.app.setting", "", "", ""), "samsung");
        ok(PromptTracker.matches("com.bank", "android.app.AlertDialog", "", "[Use your fingerprint]"), "own dialog");
        ok(!PromptTracker.matches("com.news", "com.news.Main", "", "[Fingerprint tech]"), "plain app");
        ok(!PromptTracker.matches("com.android.systemui", "", "StatusBar", ""), "status bar");

        PromptTracker t = new PromptTracker();
        t.onWindowState(0, true, false); ok(t.isOpen(), "event opens");
        t.onWindows(10, false); ok(t.isOpen(), "window not listed yet");
        t.onWindows(50, true); t.onWindowState(2000, false, false); ok(t.isOpen(), "stays while window there");
        t.onWindows(3000, false); ok(!t.isOpen(), "window gone closes");
        t.onWindowState(4000, true, false); t.onWindowState(5000, false, true); ok(t.isOpen(), "keyboard ignored");
        t.onWindowState(5000, false, false); ok(!t.isOpen(), "next app closes event-only");
        t.onWindowState(6000, true, false); t.tick(26000); ok(!t.isOpen(), "event-only timeout");
        t.onWindows(30000, true); t.tick(90000); ok(!t.isOpen(), "max timeout");
        t.onWindows(91000, true); ok(!t.isOpen(), "stuck window stays hidden");
        t.onWindows(92000, false); t.onWindows(93000, true); ok(t.isOpen(), "works again");
        System.out.println(n + " checks passed");
    }
}
