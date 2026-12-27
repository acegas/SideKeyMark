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
