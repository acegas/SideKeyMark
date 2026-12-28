package dev.local.sidekeymark;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.Executor;

public class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int TWO_COLUMNS_DP = 600;
    private Ui ui;
    private TextView pill, status, log, showLog;
    private Step service, place;
    private View blocked;
    private boolean logOpen;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
        build();
    }

    private void build() {
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        getWindow().getDecorView().setSystemUiVisibility(night ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10); // dark clock and gesture bar on a light page

        LinearLayout page = ui.column();
        page.addView(header());
        boolean wide = getResources().getConfiguration().screenWidthDp >= TWO_COLUMNS_DP;
        LinearLayout body = wide ? new LinearLayout(this) : ui.column();
        body.setPadding(ui.px(14), ui.px(2), ui.px(14), ui.px(28));
        LinearLayout left = ui.column(), right = wide ? ui.column() : left;
        body.addView(left, wide ? Ui.fill() : ui.wide(0));
        if (wide) {
            LinearLayout.LayoutParams lp = Ui.fill();
            lp.leftMargin = ui.px(12);
            body.addView(right, lp);
        }
        left.addView(setup(), ui.wide(12));
        right.addView(look(), ui.wide(12));
        left.addView(when(), ui.wide(12));
        right.addView(logCard(), ui.wide(12));
        page.addView(body);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
        refresh();
    }

    private View header() {
        LinearLayout h = ui.row();
        h.setPadding(ui.px(18), ui.px(16), ui.px(18), ui.px(4));
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        h.addView(icon, new LinearLayout.LayoutParams(ui.px(48), ui.px(48)));
        LinearLayout words = ui.column();
        words.addView(ui.title("Side Key Mark", 24, R.color.ink));
        status = ui.text("", 15, 400, R.color.muted);
        words.addView(status);
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.leftMargin = lp.rightMargin = ui.px(12);
        h.addView(words, lp);
        pill = ui.text("", 14, 600, R.color.ink);
        h.addView(pill);
        return h;
    }

    // ---- cards

    private View setup() {
        LinearLayout card = ui.card("Setup");
        service = new Step(card, "1", "Turn on the service", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        blocked = blockedHelp();
        card.addView(blocked, ui.wide(4));
        place = new Step(card, "2", "Place the mark", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PlaceActivity.class));
            }
        });
        new Step(card, "3", "Test it", new View.OnClickListener() {
            @Override public void onClick(View v) { testPrompt(); }
        }).set(false, "Opens a real fingerprint prompt");
        return card;
    }

    /** Android 13 and later refuse accessibility access to apps from outside the Play Store at first. */
    private View blockedHelp() {
        LinearLayout box = ui.column();
        box.setBackground(ui.shape(R.color.neutral, 10, 0));
        box.setPadding(ui.px(14), ui.px(12), ui.px(14), ui.px(4));
        box.addView(ui.text("If Android says access was denied", 15, 600, R.color.ink));
        box.addView(ui.text("Android blocks this for apps from outside the Play Store until you allow it:\n"
                + "1. Open the app settings below\n2. Tap ⋮ at the top right, then Allow restricted settings\n"
                + "3. Come back and turn on the service", 15, 400, R.color.muted), ui.wide(4));
        box.addView(ui.button("Open app settings", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
            }
        }), ui.wide(4));
        return box;
    }

    private View look() {
        LinearLayout card = ui.card("Mark style");
        card.addView(new StylePicker(this, ui), ui.wide(8));
        return card;
    }

    private View when() {
        LinearLayout card = ui.card("When to show it");
        TextView always = ui.text("The mark always shows while a fingerprint prompt is open.", 15, 400, R.color.muted);
        card.addView(always, ui.wide(6));
        toggle(card, "After switching apps or rotating", "For 3 seconds", Store.BRIEF);
        toggle(card, "All the time", "For testing", Store.ALWAYS);
        return card;
    }

    private View logCard() {
        LinearLayout card = ui.card("Log");
        card.addView(ui.text("Helps work out why a prompt was missed. It records app and window names, "
                + "never what is written in them.", 15, 400, R.color.muted), ui.wide(6));
        LinearLayout actions = ui.row();
        showLog = ui.button("", false, new View.OnClickListener() {
            @Override public void onClick(View v) { logOpen = !logOpen; refresh(); }
        });
        actions.addView(showLog, Ui.fill());
        actions.addView(ui.button("Copy", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(
                        ClipData.newPlainText("Side Key Mark log", log.getText()));
                toast("Log copied");
            }
        }), Ui.fill());
        actions.addView(ui.button("Clear", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.prefs(MainActivity.this).edit().remove(Store.LOG).apply();
                refresh();
            }
        }), Ui.fill());
        card.addView(actions, ui.wide(6));
        log = ui.text("", 13, 400, R.color.ink);
        log.setTextIsSelectable(true);
        log.setBackground(ui.shape(R.color.neutral, 8, 0));
        log.setPadding(ui.px(10), ui.px(10), ui.px(10), ui.px(10));
        card.addView(log, ui.wide(6));
        return card;
    }

    /** A numbered setup row. The number turns into a green tick once the step is done. */
    private final class Step {
        private final TextView dot, note;
        private final String number;

        Step(LinearLayout card, String number, String name, View.OnClickListener l) {
            this.number = number;
            LinearLayout row = ui.row();
            row.setPadding(0, ui.px(10), 0, ui.px(10));
            dot = ui.text(number, 15, 700, R.color.ink);
            dot.setGravity(Gravity.CENTER);
            row.addView(dot, new LinearLayout.LayoutParams(ui.px(32), ui.px(32)));
            LinearLayout words = ui.column();
            words.addView(ui.text(name, 17, 600, R.color.ink));
            note = ui.text("", 15, 400, R.color.muted);
            words.addView(note);
            LinearLayout.LayoutParams lp = Ui.fill();
            lp.leftMargin = ui.px(12);
            row.addView(words, lp);
            TextView go = ui.text("›", 24, 400, R.color.muted);
            go.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(go);
            ui.tappable(row, null, 8, l);
            card.addView(row, ui.wide(2));
        }

        Step set(boolean done, String text) {
            dot.setText(done ? "✓" : number);
            dot.setContentDescription(done ? "Done" : "Step " + number);
            dot.setTextColor(ui.color(done ? R.color.good_fg : R.color.ink));
            dot.setBackground(ui.shape(done ? R.color.good_bg : R.color.neutral, 16, 0));
            note.setText(text);
            return this;
        }
    }

    private void toggle(LinearLayout card, String name, String note, final String key) {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.px(56));
        LinearLayout words = ui.column();
        words.addView(ui.text(name, 16, 500, R.color.ink));
        words.addView(ui.text(note, 14, 400, R.color.muted));
        row.addView(words, Ui.fill());
        final Switch s = new Switch(this);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setTrackTintList(new ColorStateList(states, new int[]{ui.color(R.color.good), ui.color(R.color.muted)}));
        s.setThumbTintList(new ColorStateList(states, new int[]{ui.color(R.color.good), ui.color(R.color.muted)}));
        s.setContentDescription(name);
        s.setChecked(Store.prefs(this).getBoolean(key, false));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton v, boolean on) {
                Store.prefs(MainActivity.this).edit().putBoolean(key, on).apply();
            }
        });
        row.addView(s);
        ui.tappable(row, null, 8, new View.OnClickListener() {
            @Override public void onClick(View v) { s.toggle(); }
        });
        card.addView(row, ui.wide(4));
    }

    // ---- keeping it current

    @Override protected void onResume() {
        super.onResume();
        Store.prefs(this).registerOnSharedPreferenceChangeListener(this);
        refresh();
    }

    @Override protected void onPause() {
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    /** The service writes to the log when it starts, so this also catches it being turned on. */
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) { refresh(); }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        ui = new Ui(this);
        build(); // folding swaps to the other screen, which may fit a different layout
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) refresh();
    }

    private void refresh() {
        int[] s = Store.screen(this);
        boolean on = MarkService.running, here = Store.placed(this, s), other = Store.needsOtherScreen(this, s);
        ui.pill(pill, on ? "● On" : "■ Off", on);
        status.setText(!on ? "Turn on the service to start" : !here ? "Next, place the mark"
                : other ? "One screen placed, one to go" : "Ready for the next fingerprint prompt");
        service.set(on, on ? "On" : "Off. Opens Accessibility settings");
        blocked.setVisibility(!on && Build.VERSION.SDK_INT >= 33 ? View.VISIBLE : View.GONE);
        place.set(here && !other, !here ? "Not placed on this screen yet"
                : other ? "Fold or unfold the phone, then tap here" : "Placed. Tap to move it");
        String lines = Store.prefs(this).getString(Store.LOG, "");
        log.setText(lines.isEmpty() ? "Nothing logged yet" : lines);
        log.setVisibility(logOpen ? View.VISIBLE : View.GONE);
        showLog.setText(logOpen ? "Hide" : "Show");
    }

    private void testPrompt() {
        final Executor main = new Executor() {
            @Override public void execute(Runnable r) { runOnUiThread(r); }
        };
        try {
            new BiometricPrompt.Builder(this)
                    .setTitle("Test prompt")
                    .setSubtitle("The mark should be flashing beside the side key")
                    .setNegativeButton("Close", main, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { }
                    })
                    .build()
                    .authenticate(new CancellationSignal(), main, new BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationError(int code, CharSequence msg) {
                            toast(String.valueOf(msg));
                        }
                        @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                            toast("Fingerprint accepted");
                        }
                    });
        } catch (RuntimeException ex) {
            toast("Could not open a prompt: " + ex.getMessage());
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
