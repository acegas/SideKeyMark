package dev.local.sidekeymark;

import java.util.Locale;

/** Decides whether a fingerprint prompt is open. No Android classes, so it can be unit tested. */
final class PromptTracker {
    static final long EVENT_ONLY_MS = 20000;  // prompt announced, but its window can't be seen
    static final long MAX_MS = 60000;         // never leave the mark up longer than this
    private static final long SETTLE_MS = 600;

    private boolean open, sawWindow, suppressed;
    private long since;

    static boolean matches(String pkg, String cls, String title, String text) {
        String p = low(pkg), c = low(cls), t = low(title), x = low(text);
        if (p.contains("biometric") || c.contains("biometric") || t.contains("biometric")) return true;
        if (c.contains("authcontainer") || c.contains("fingerprintdialog")) return true;
        boolean mentions = x.contains("fingerprint") || x.contains("huella");
        return mentions && (p.equals("com.android.systemui") || c.contains("dialog"));
    }

    private static String low(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT); }

    /** A window announced itself. "neutral" ones (keyboard, our own app's overlay) never close a prompt. */
    void onWindowState(long now, boolean match, boolean neutral) {
        if (match) {
            if (!open && !suppressed) { open = true; sawWindow = false; since = now; }
        } else if (open && !sawWindow && !neutral && now - since > SETTLE_MS) {
            open = false;
        }
    }

    /** The list of windows on screen was rescanned. */
    void onWindows(long now, boolean anyMatch) {
        if (anyMatch) {
            if (suppressed) return;
            if (!open) { open = true; since = now; }
            sawWindow = true;
        } else {
            suppressed = false;
            if (open && sawWindow) open = false;
        }
    }

    void tick(long now) {
        if (!open) return;
        if (sawWindow && now - since >= MAX_MS) { open = false; suppressed = true; }
        else if (!sawWindow && now - since >= EVENT_ONLY_MS) open = false;
    }

    void reset() { open = false; suppressed = false; sawWindow = false; }

    boolean isOpen() { return open; }

    long deadline() { return since + (sawWindow ? MAX_MS : EVENT_ONLY_MS); }
}
