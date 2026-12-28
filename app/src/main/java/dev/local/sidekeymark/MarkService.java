package dev.local.sidekeymark;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.List;

public class MarkService extends AccessibilityService
        implements DisplayManager.DisplayListener, SharedPreferences.OnSharedPreferenceChangeListener {
    private static final long BRIEF_MS = 3000;
    /** Look again after a window opens: its contents can arrive after the event does. */
    private static final long[] RESCAN_MS = {250, 800};
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String PROMPT_ICON = SYSTEM_UI + ":id/biometric_icon";
    static boolean running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PromptTracker tracker = new PromptTracker();
    private final Runnable refresh = new Runnable() {
        @Override public void run() { update(); }
    };
    private final Runnable rescan = new Runnable() {
        @Override public void run() {
            if (!locked()) tracker.onWindows(SystemClock.uptimeMillis(), scan());
            update();
        }
    };
    private WindowManager wm;
    private MarkView mark;
    private long briefUntil;
    private String lastApp = "", lastScreen = "", lastLog = "";
    private boolean wasOpen;

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        ((DisplayManager) getSystemService(DISPLAY_SERVICE)).registerDisplayListener(this, handler);
        Store.prefs(this).registerOnSharedPreferenceChangeListener(this);
        running = true;
        Store.log(this, "service on");
        update();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        long now = SystemClock.uptimeMillis();
        if (locked()) { tracker.reset(); update(); return; }
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            String pkg = str(e.getPackageName()), cls = str(e.getClassName());
            // The text is only checked for the word "fingerprint"; it is never logged.
            boolean match = PromptTracker.matches(pkg, cls, "", String.valueOf(e.getText()));
            boolean neutral = pkg.isEmpty() || cls.contains("SoftInputWindow")
                    || pkg.contains("inputmethod") || pkg.contains("honeyboard");
            tracker.onWindowState(now, match, neutral);
            note((match ? "MATCH " : "") + pkg + " / " + cls);
            if (!neutral && !match && !pkg.equals(SYSTEM_UI) && !pkg.equals(lastApp)) {
                lastApp = pkg;
                briefUntil = now + BRIEF_MS;
            }
        }
        tracker.onWindows(now, scan());
        update();
        handler.removeCallbacks(rescan);
        if (!tracker.isOpen()) for (long ms : RESCAN_MS) handler.postDelayed(rescan, ms);
    }

    /** True if any open window looks like a fingerprint prompt. */
    private boolean scan() {
        List<AccessibilityWindowInfo> windows = getWindows();
        for (AccessibilityWindowInfo w : windows) {
            if (w.getType() == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue;
            String title = title(w), pkg = "";
            boolean icon = false;
            if (w.getType() == AccessibilityWindowInfo.TYPE_SYSTEM) {
                AccessibilityNodeInfo root = w.getRoot();
                if (root != null) {
                    pkg = str(root.getPackageName());
                    // Stock Android titles the prompt with the app's own words, so look for its icon instead.
                    icon = w.isFocused() && pkg.equals(SYSTEM_UI)
                            && !root.findAccessibilityNodeInfosByViewId(PROMPT_ICON).isEmpty();
                }
            }
            if (icon || PromptTracker.matches(pkg, "", title, "")) {
                // On stock Android the title is on-screen text, so it stays out of the log.
                note("WINDOW " + pkg + (pkg.equals(SYSTEM_UI) ? " / prompt" : " / \"" + title + "\""));
                return true;
            }
        }
        return false;
    }

    /** getTitle() arrived in API 24; reflection keeps the project buildable with older SDKs. */
    private static String title(AccessibilityWindowInfo w) {
        try {
            return str((CharSequence) AccessibilityWindowInfo.class.getMethod("getTitle").invoke(w));
        } catch (Exception ex) {
            return "";
        }
    }

    private static String str(CharSequence s) { return s == null ? "" : s.toString(); }

    private void note(String line) {
        if (line.equals(lastLog)) return;
        lastLog = line;
        Store.log(this, line);
    }

    private boolean locked() {
        return ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();
    }

    private void update() {
        if (wm == null) return;
        long now = SystemClock.uptimeMillis();
        handler.removeCallbacks(refresh);
        tracker.tick(now);
        SharedPreferences p = Store.prefs(this);
        boolean brief = p.getBoolean(Store.BRIEF, false) && now < briefUntil;
        boolean open = tracker.isOpen();
        if (open != wasOpen) {
            wasOpen = open;
            note(open ? "=> mark ON (prompt)" : "=> mark OFF (prompt closed)");
        }
        if (open || brief || p.getBoolean(Store.ALWAYS, false)) show(open); else hide();
        if (open) handler.postDelayed(refresh, Math.max(50, tracker.deadline() - now));
        else if (brief) handler.postDelayed(refresh, briefUntil - now + 20);
    }

    private void show(boolean pulsing) {
        int[] r = Store.layout(this, Store.screen(this));
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(r[2], r[3], r[0], r[1],
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.setTitle("Side Key Mark");
        useWholeScreen(lp);
        try {
            if (mark == null) {
                MarkView v = new MarkView(this);
                wm.addView(v, lp);
                mark = v;
            } else {
                wm.updateViewLayout(mark, lp);
            }
        } catch (RuntimeException ex) {
            note("could not draw: " + ex);
            return;
        }
        mark.set(Store.style(this), MarkView.COLORS[Store.color(this)], r[4], r[5],
                getResources().getDisplayMetrics().density);
        mark.setPulsing(pulsing);
        mark.setAlpha(pulsing ? 1f : 0.7f);
    }

    /** Position from the true screen corner, not from below the status bar or camera cutout. */
    static void useWholeScreen(WindowManager.LayoutParams lp) {
        try {
            WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(lp, 3); // ALWAYS
            WindowManager.LayoutParams.class.getMethod("setFitInsetsTypes", int.class).invoke(lp, 0);
        } catch (Exception ignored) {
            // Android 10 and older: the layout flags are enough.
        }
    }

    private void hide() {
        if (mark != null) {
            try { wm.removeViewImmediate(mark); } catch (RuntimeException ignored) { }
            mark = null;
        }
    }

    @Override public void onDisplayChanged(int id) {
        if (id != Display.DEFAULT_DISPLAY) return;
        int[] s = Store.screen(this);
        String now = s[1] + "x" + s[2] + " rotation " + s[0];
        if (now.equals(lastScreen)) return; // brightness and refresh-rate changes land here too
        lastScreen = now;
        note("screen " + now);
        briefUntil = SystemClock.uptimeMillis() + BRIEF_MS;
        update();
    }

    @Override public void onDisplayAdded(int id) { }
    @Override public void onDisplayRemoved(int id) { }

    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (!Store.LOG.equals(key)) update();
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        running = false;
        handler.removeCallbacks(refresh);
        handler.removeCallbacks(rescan);
        hide();
        ((DisplayManager) getSystemService(DISPLAY_SERVICE)).unregisterDisplayListener(this);
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onDestroy();
    }
}
