package dev.local.sidekeymark;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Live previews of every style, and a row of colors. Tapping one saves it straight away. */
final class StylePicker extends LinearLayout {
    private static final float PREVIEW = 0.6f;
    private static final int COLUMNS = 3, ACCENT = 0xFF1565C0;
    private final float dp;

    StylePicker(Context c) {
        super(c);
        dp = getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        build();
    }

    private void build() {
        removeAllViews();
        int style = Store.style(getContext()), color = Store.color(getContext());
        LinearLayout row = null;
        for (int i = 0; i < MarkView.STYLES.length; i++) {
            if (i % COLUMNS == 0) row = row();
            row.addView(tile(i, i == style, MarkView.COLORS[color]), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        }
        row = row();
        for (int i = 0; i < MarkView.COLORS.length; i++) {
            View v = new View(getContext());
            v.setBackground(box(MarkView.COLORS[i], 24, i == color));
            choice(v, Store.COLOR, i, i == color, MarkView.COLOR_NAMES[i]);
            LayoutParams lp = new LayoutParams(px(48), px(48));
            lp.setMargins(px(4), px(8), px(8), px(8));
            row.addView(v, lp);
        }
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(getContext());
        addView(r);
        return r;
    }

    private View tile(int style, boolean chosen, int color) {
        LinearLayout tile = new LinearLayout(getContext());
        tile.setOrientation(VERTICAL);
        tile.setPadding(px(4), px(4), px(4), px(4));

        FrameLayout screen = new FrameLayout(getContext());
        screen.setBackground(box(0xFF5B6B78, 10, chosen));
        screen.setPadding(px(3), px(3), px(3), px(3));
        MarkView mark = new MarkView(getContext());
        int length = Math.round(px(MarkView.SIZE[style][0]) * PREVIEW);
        int depth = Math.round(px(MarkView.SIZE[style][1]) * PREVIEW);
        mark.set(style, color, Geometry.RIGHT, length / 2f, dp * PREVIEW);
        mark.setPulsing(true);
        screen.addView(mark, new FrameLayout.LayoutParams(depth, length, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        tile.addView(screen, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(100)));

        TextView name = new TextView(getContext());
        name.setText(MarkView.STYLES[style]);
        name.setGravity(Gravity.CENTER);
        tile.addView(name);
        choice(tile, Store.STYLE, style, chosen, MarkView.STYLES[style]);
        return tile;
    }

    private void choice(View v, final String key, final int value, boolean chosen, String name) {
        v.setContentDescription(name);
        v.setSelected(chosen);
        v.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View x) {
                Store.prefs(getContext()).edit().putInt(key, value).apply();
                build();
            }
        });
    }

    private GradientDrawable box(int fill, int radius, boolean chosen) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(px(radius));
        g.setStroke(px(chosen ? 4 : 1), chosen ? ACCENT : 0xFF9AA5AE);
        return g;
    }

    private int px(float v) { return Math.round(v * dp); }
}
