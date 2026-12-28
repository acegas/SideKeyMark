package dev.local.sidekeymark;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Live previews of every style, and a row of colors. Tapping one saves it straight away. */
final class StylePicker extends LinearLayout {
    private static final float PREVIEW = 0.6f;
    private static final int COLUMNS = 3, RADIUS = 12;
    private final Ui ui;

    StylePicker(Context c, Ui ui) {
        super(c);
        this.ui = ui;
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
            v.setBackground(swatch(MarkView.COLORS[i], i == color));
            choice(v, Store.COLOR, i, i == color, MarkView.COLOR_NAMES[i]);
            LayoutParams lp = new LayoutParams(px(48), px(48));
            lp.setMargins(0, px(10), px(8), 0);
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
        tile.setPadding(px(4), px(4), px(4), px(6));

        FrameLayout screen = new FrameLayout(getContext());
        screen.setBackground(box(ui.color(R.color.preview), RADIUS, chosen));
        screen.setPadding(px(3), px(3), px(3), px(3));
        MarkView mark = new MarkView(getContext());
        int length = Math.round(px(MarkView.SIZE[style][0]) * PREVIEW);
        int depth = Math.round(px(MarkView.SIZE[style][1]) * PREVIEW);
        mark.set(style, color, Geometry.RIGHT, length / 2f, getResources().getDisplayMetrics().density * PREVIEW);
        mark.setPulsing(true);
        screen.addView(mark, new FrameLayout.LayoutParams(depth, length, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        tile.addView(screen, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(92)));

        TextView name = ui.text(MarkView.STYLES[style], 14, chosen ? 650 : 500, chosen ? R.color.link : R.color.ink);
        name.setPadding(0, px(4), 0, 0);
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
        g.setStroke(px(chosen ? 3 : 1), ui.color(chosen ? R.color.link : R.color.border));
        return g;
    }

    /** A color dot, with a ring around it when chosen. */
    private Drawable swatch(int color, boolean chosen) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        dot.setStroke(px(1), ui.color(R.color.track));
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(0);
        if (chosen) ring.setStroke(px(3), ui.color(R.color.link));
        LayerDrawable both = new LayerDrawable(new Drawable[]{ring, dot});
        both.setLayerInset(1, px(6), px(6), px(6), px(6));
        return both;
    }

    private int px(float v) { return ui.px(v); }
}
