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
    static final String BRIEF = "brief", ALWAYS = "always", LOG = "log";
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

    private static String key(int[] s) { return "spot_" + s[1] + "x" + s[2]; }

    static boolean placed(Context c, int[] s) { return prefs(c).contains(key(s) + "_edge"); }

    static void save(Context c, int[] s, int edge, float fraction) {
        prefs(c).edit().putInt(key(s) + "_edge", edge).putFloat(key(s) + "_f", fraction).apply();
    }

    static int[] rect(Context c, int[] s) {
        float dp = c.getResources().getDisplayMetrics().density;
        return Geometry.rect(prefs(c).getInt(key(s) + "_edge", Geometry.RIGHT),
                prefs(c).getFloat(key(s) + "_f", 0.4f), s[0], s[1], s[2],
                Math.round(72 * dp), Math.round(8 * dp));
    }

    static void log(Context c, String line) {
        String old = prefs(c).getString(LOG, "");
        String now = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String all = now + "  " + line + "\n" + old;
        if (all.length() > LOG_MAX) all = all.substring(0, LOG_MAX);
        prefs(c).edit().putString(LOG, all).apply();
    }
}
