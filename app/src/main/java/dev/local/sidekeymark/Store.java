package dev.local.sidekeymark;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.util.DisplayMetrics;
import android.view.Display;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Settings, the saved spot for each screen, and the on-device log. */
final class Store {
    static final String BRIEF = "brief", ALWAYS = "always", LOG = "log",
            STYLE = "style", COLOR = "color";
    private static final String STEP = "setup_step", SETUP_DONE = "setup_done";
    private static final int LOG_MAX = 16000;

    private Store() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("mark", Context.MODE_PRIVATE);
    }

    /** {rotation, natural width, natural height}. The Fold's two screens differ in size. */
    static int[] screen(Context c) {
        Display d = ((DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE))
                .getDisplay(Display.DEFAULT_DISPLAY);
        DisplayMetrics m = new DisplayMetrics();
        d.getRealMetrics(m);
        int r = d.getRotation();
        return r % 2 == 1 ? new int[]{r, m.heightPixels, m.widthPixels}
                          : new int[]{r, m.widthPixels, m.heightPixels};
    }

    /** Names a screen by its size, whichever way up it is held. */
    static String key(int[] s) { return "spot_" + s[1] + "x" + s[2]; }

    static boolean placed(Context c, int[] s) { return prefs(c).contains(key(s) + "_edge"); }

    /** How many different screens have a saved spot. */
    private static int placedCount(Context c) {
        int n = 0;
        for (String k : prefs(c).getAll().keySet()) if (k.startsWith("spot_") && k.endsWith("_edge")) n++;
        return n;
    }

    /** True if this phone folds and no screen but this one has been set up. */
    static boolean needsOtherScreen(Context c, int[] s) {
        return c.getPackageManager().hasSystemFeature("android.hardware.sensor.hinge_angle")
                && placedCount(c) == (placed(c, s) ? 1 : 0);
    }

    /** Accept the spot the mark is at now, even if it was never dragged. */
    static void keep(Context c, int[] s) {
        save(c, s, prefs(c).getInt(key(s) + "_edge", Geometry.RIGHT), prefs(c).getFloat(key(s) + "_f", 0.4f));
    }

    static void save(Context c, int[] s, int edge, float fraction) {
        prefs(c).edit().putInt(key(s) + "_edge", edge).putFloat(key(s) + "_f", fraction).apply();
    }

    static int style(Context c) { return pick(c, STYLE, MarkView.STYLES.length); }

    static int color(Context c) { return pick(c, COLOR, MarkView.COLORS.length); }

    private static int pick(Context c, String key, int count) {
        int v = prefs(c).getInt(key, 0);
        return v >= 0 && v < count ? v : 0;
    }

    /** {left, top, width, height, screen edge, key position along the mark} for the chosen style. */
    static int[] layout(Context c, int[] s) {
        int[] size = MarkView.SIZE[style(c)];
        float dp = c.getResources().getDisplayMetrics().density;
        return Geometry.layout(prefs(c).getInt(key(s) + "_edge", Geometry.RIGHT),
                prefs(c).getFloat(key(s) + "_f", 0.4f), s[0], s[1], s[2],
                Math.round(size[0] * dp), Math.round(size[1] * dp), Math.round(72 * dp));
    }

    /** New here: not finished the walkthrough, and not already set up by an older version. */
    static boolean needsOnboarding(Context c) {
        SharedPreferences p = prefs(c);
        return p.contains(STEP) || !p.getBoolean(SETUP_DONE, false) && placedCount(c) == 0;
    }

    static int step(Context c) { return prefs(c).getInt(STEP, 0); }

    static void setStep(Context c, int step) { prefs(c).edit().putInt(STEP, step).apply(); }

    static void finishOnboarding(Context c) { prefs(c).edit().remove(STEP).putBoolean(SETUP_DONE, true).apply(); }

    static void log(Context c, String line) {
        String old = prefs(c).getString(LOG, "");
        String now = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String all = now + "  " + line + "\n" + old;
        if (all.length() > LOG_MAX) all = all.substring(0, LOG_MAX);
        prefs(c).edit().putString(LOG, all).apply();
    }
}
