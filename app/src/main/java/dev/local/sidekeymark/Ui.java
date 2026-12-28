package dev.local.sidekeymark;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The building blocks both screens share: type, cards, pills and buttons. */
final class Ui {
    private static Typeface font;
    final Context c;
    private final float dp;

    Ui(Context c) {
        this.c = c;
        dp = c.getResources().getDisplayMetrics().density;
        if (font == null) font = Typeface.createFromAsset(c.getAssets(), "fonts/instrument_sans.ttf");
    }

    int px(float v) { return Math.round(v * dp); }

    int color(int id) { return c.getResources().getColor(id); }

    TextView text(String s, float size, int weight, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color(color));
        weight(t, weight, 100);
        return t;
    }

    /** One variable font holds every weight. Reflection: the setting arrived in API 26. */
    void weight(TextView t, int weight, int width) {
        t.setTypeface(font);
        try {
            TextView.class.getMethod("setFontVariationSettings", String.class)
                    .invoke(t, "'wght' " + weight + ", 'wdth' " + width);
        } catch (Exception ex) {
            if (weight >= 600) t.setTypeface(font, Typeface.BOLD);
        }
    }

    /** The big, slightly narrow title. */
    TextView title(String s, float size, int color) {
        TextView t = text(s, size, 700, color);
        weight(t, 700, 88);
        return t;
    }

    TextView eyebrow(String s) {
        TextView t = text(s.toUpperCase(java.util.Locale.ROOT), 13, 560, R.color.muted);
        t.setLetterSpacing(0.03f);
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout card(String eyebrow) {
        LinearLayout l = column();
        l.setBackground(shape(R.color.card, 14, R.color.border));
        l.setPadding(px(14), px(14), px(14), px(14));
        if (eyebrow != null) l.addView(eyebrow(eyebrow));
        return l;
    }

    GradientDrawable shape(int fill, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color(fill));
        g.setCornerRadius(px(radius));
        if (stroke != 0) g.setStroke(px(1), color(stroke));
        return g;
    }

    /** Touch feedback on top of any background. */
    void tappable(View v, GradientDrawable back, float radius, View.OnClickListener l) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(px(radius));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33808890), back, mask));
        v.setOnClickListener(l);
        v.setFocusable(true);
    }

    void pill(TextView t, String s, boolean good) {
        t.setText(s);
        t.setTextColor(color(good ? R.color.good_fg : R.color.watch_fg));
        t.setBackground(shape(good ? R.color.good_bg : R.color.watch_bg, 50, 0));
        t.setPadding(px(11), px(5), px(11), px(5));
    }

    /** A filled button for the main action, or a quiet one. */
    TextView button(String s, boolean main, View.OnClickListener l) {
        TextView t = text(s, 16, 650, main ? R.color.dark : R.color.link);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(px(48));
        t.setPadding(px(14), px(8), px(14), px(8));
        tappable(t, main ? shape(R.color.brand, 10, 0) : null, 10, l);
        return t;
    }

    /** Android 13 and later refuse accessibility access to apps from outside the Play Store at first. */
    View blockedHelp() {
        LinearLayout box = column();
        box.setBackground(shape(R.color.neutral, 10, 0));
        box.setPadding(px(14), px(12), px(14), px(4));
        box.addView(text("If Android says access was denied", 15, 600, R.color.ink));
        box.addView(text("Android blocks this for apps from outside the Play Store until you allow it:\n"
                + "1. Open the app settings below\n2. Tap ⋮ at the top right, then Allow restricted settings\n"
                + "3. Come back and turn on the service", 15, 400, R.color.muted), wide(4));
        box.addView(button("Open app settings", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", c.getPackageName(), null)));
            }
        }), wide(4));
        return box;
    }

    /** Dark clock and gesture bar on a light page. */
    void lightBars(Activity a) {
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        a.getWindow().getDecorView().setSystemUiVisibility(night ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10); // 0x10: light navigation bar, API 26
    }

    LinearLayout.LayoutParams wide(float top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(top);
        return lp;
    }

    static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    }
}
