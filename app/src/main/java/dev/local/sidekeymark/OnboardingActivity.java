package dev.local.sidekeymark;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The first-run walkthrough: what it does, turn it on, place the mark, pick a look, try it. */
public class OnboardingActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int WELCOME = 0, SERVICE = 1, PLACE = 2, LOOK = 3, TEST = 4, STEPS = 5;
    private static final int MAX_WIDTH_DP = 480;
    private Ui ui;
    private int step;
    private boolean tested;
    private String shown = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        step = Math.max(0, Math.min(STEPS - 1, Store.step(this)));
        build();
    }

    private void go(int to) {
        if (to >= STEPS) { finishSetup(); return; }
        step = to;
        Store.setStep(this, to);
        build();
    }

    private void finishSetup() {
        Store.finishOnboarding(this);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    // ---- the page

    private void build() {
        ui = new Ui(this);
        ui.lightBars(this);
        shown = state();
        LinearLayout page = ui.column();
        page.setPadding(ui.px(22), ui.px(18), ui.px(22), ui.px(24));
        page.addView(progress());
        switch (step) {
            case SERVICE: service(page); break;
            case PLACE: place(page); break;
            case LOOK: look(page); break;
            case TEST: test(page); break;
            default: welcome(page);
        }
        FrameLayout middle = new FrameLayout(this);
        int width = Math.min(getResources().getConfiguration().screenWidthDp, MAX_WIDTH_DP);
        middle.addView(page, new FrameLayout.LayoutParams(ui.px(width),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(middle);
        setContentView(scroll);
    }

    private View progress() {
        LinearLayout row = ui.row();
        for (int i = 0; i < STEPS; i++) {
            View bar = new View(this);
            bar.setBackground(ui.shape(i <= step ? R.color.brand : R.color.track, 2, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.px(4), 1);
            if (i > 0) lp.leftMargin = ui.px(6);
            row.addView(bar, lp);
        }
        row.setContentDescription("Step " + (step + 1) + " of " + STEPS);
        return row;
    }

    private void words(LinearLayout page, String title, String text) {
        page.addView(ui.title(title, 28, R.color.ink), ui.wide(24));
        page.addView(ui.text(text, 17, 400, R.color.muted), ui.wide(8));
    }

    private void actions(LinearLayout page, String main, View.OnClickListener onMain,
                         String quiet, View.OnClickListener onQuiet) {
        page.addView(ui.button(main, true, onMain), ui.wide(24));
        if (quiet != null) page.addView(ui.button(quiet, false, onQuiet), ui.wide(4));
    }

    private View.OnClickListener to(final int next) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { go(next); }
        };
    }

    private View.OnClickListener open(final Intent i) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(i); }
        };
    }

    // ---- the steps

    private void welcome(LinearLayout page) {
        page.addView(phone(), ui.wide(28));
        words(page, "Find the fingerprint key", "When an app asks for your fingerprint, a mark shows on the screen "
                + "right beside the side key. It follows the key when you fold or rotate the phone.");
        actions(page, "Set it up", to(SERVICE), "Skip setup", to(STEPS));
    }

    /** A small phone with its side key and the mark flashing beside it. */
    private View phone() {
        FrameLayout stage = new FrameLayout(this);
        stage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        int w = ui.px(150), h = ui.px(210), key = ui.px(6);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w + 2 * key, h, Gravity.CENTER);
        FrameLayout phone = new FrameLayout(this);
        View side = new View(this);
        side.setBackground(ui.shape(R.color.muted, 3, 0));
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(2 * key, ui.px(56), Gravity.RIGHT);
        at.topMargin = ui.px(50);
        phone.addView(side, at);
        FrameLayout screen = new FrameLayout(this);
        GradientDrawable glass = ui.shape(R.color.preview, 18, 0);
        glass.setStroke(ui.px(5), ui.color(R.color.dark));
        screen.setBackground(glass);
        phone.addView(screen, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        MarkView mark = new MarkView(this);
        int[] size = MarkView.SIZE[MarkView.PILL];
        int length = ui.px(size[0]), depth = ui.px(size[1]);
        mark.set(MarkView.PILL, MarkView.COLORS[0], Geometry.RIGHT, length / 2f,
                getResources().getDisplayMetrics().density);
        mark.setPulsing(true);
        FrameLayout.LayoutParams m = new FrameLayout.LayoutParams(depth, length, Gravity.RIGHT);
        m.topMargin = ui.px(50) + ui.px(28) - length / 2;
        m.rightMargin = ui.px(6);
        screen.addView(mark, m);
        stage.addView(phone, lp);
        return stage;
    }

    private void service(LinearLayout page) {
        boolean on = MarkService.running;
        words(page, on ? "The service is on" : "Turn on the service", on
                ? "Side Key Mark can now notice fingerprint prompts."
                : "The app uses Android's accessibility access to notice a fingerprint prompt and draw the mark. "
                + "It never sees your fingerprint, and it has no internet access.\n\n"
                + "On the next screen, find Side Key Mark and switch it on. On Samsung phones it is under "
                + "Installed apps. Then come back here.");
        if (!on && Build.VERSION.SDK_INT >= 33) page.addView(ui.blockedHelp(), ui.wide(16));
        if (on) actions(page, "Next", to(PLACE), null, null);
        else actions(page, "Open Accessibility settings", open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
                "Do this later", to(PLACE));
    }

    private void place(LinearLayout page) {
        int[] s = Store.screen(this);
        boolean here = Store.placed(this, s), other = Store.needsOtherScreen(this, s);
        View.OnClickListener open = open(new Intent(this, PlaceActivity.class));
        if (!here) {
            words(page, "Show it where the key is", "Drag the mark until it sits right beside the side key. "
                    + "If your phone folds, you do this once for each screen.");
            actions(page, "Place the mark", open, "Do this later", to(LOOK));
        } else if (other) {
            words(page, "One screen done", "Fold or unfold the phone to place the mark on its other screen, "
                    + "or carry on and do it later.");
            actions(page, "Next", to(LOOK), "Move the mark again", open);
        } else {
            words(page, "The mark is in place", "It will sit beside the key however you hold the phone.");
            actions(page, "Next", to(LOOK), "Move the mark again", open);
        }
    }

    private void look(LinearLayout page) {
        words(page, "Pick a look", "Choose what is easiest for you to spot. You can change it at any time.");
        page.addView(new StylePicker(this, ui), ui.wide(16));
        actions(page, "Next", to(TEST), null, null);
    }

    private void test(LinearLayout page) {
        if (tested) {
            words(page, "You're all set", "The mark will show whenever an app asks for your fingerprint. "
                    + "You can close this app now.");
            actions(page, "Done", to(STEPS), null, null);
            return;
        }
        if (!MarkService.running) {
            words(page, "Almost there", "The service is still off, so the mark cannot show yet.");
            actions(page, "Turn on the service", to(SERVICE), "Finish anyway", to(STEPS));
            return;
        }
        words(page, "Try it", "This opens a real fingerprint prompt. Look for the mark, then touch the side key.");
        actions(page, "Show a prompt", new View.OnClickListener() {
            @Override public void onClick(View v) {
                TestPrompt.show(OnboardingActivity.this, new Runnable() {
                    @Override public void run() { tested = true; build(); }
                });
            }
        }, "Finish without trying it", to(STEPS));
    }

    // ---- keeping it current

    /** Everything the current step's wording depends on, so it is only redrawn when that changes. */
    private String state() {
        int[] s = Store.screen(this);
        return step + " " + MarkService.running + Store.placed(this, s) + Store.needsOtherScreen(this, s);
    }

    private void refresh() { if (!state().equals(shown)) build(); }

    @Override protected void onResume() {
        super.onResume();
        Store.prefs(this).registerOnSharedPreferenceChangeListener(this);
        refresh();
    }

    @Override protected void onPause() {
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) { refresh(); }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) refresh();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        build();
    }

    @Override public void onBackPressed() {
        if (step > 0) go(step - 1); else super.onBackPressed();
    }
}
