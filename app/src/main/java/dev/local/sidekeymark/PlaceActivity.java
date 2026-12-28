package dev.local.sidekeymark;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Drag anywhere; the mark snaps to the nearest edge. Saved separately for each screen, so a foldable
 * is walked through both: place, fold or unfold, place again.
 */
public class PlaceActivity extends Activity {
    private static final String CONFIRMED = "confirmed";
    private Pad pad;
    private TextView step, title, text, main, later, again;
    private String confirmed; // the screen just finished, while waiting for the other one

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) confirmed = b.getString(CONFIRMED);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        MarkService.useWholeScreen(lp);
        getWindow().setAttributes(lp);

        Ui ui = new Ui(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(ui.color(R.color.dark));
        pad = new Pad(this);
        root.addView(pad);

        LinearLayout box = ui.card(null);
        box.setPadding(ui.px(20), ui.px(18), ui.px(20), ui.px(12));
        step = ui.eyebrow("");
        box.addView(step);
        title = ui.title("", 24, R.color.ink);
        box.addView(title, ui.wide(4));
        text = ui.text("", 16, 400, R.color.muted);
        box.addView(text, ui.wide(6));
        main = ui.button("Done", true, new View.OnClickListener() {
            @Override public void onClick(View v) { next(); }
        });
        box.addView(main, ui.wide(16));
        later = ui.button("Do the other screen later", false, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        box.addView(later, ui.wide(12));
        again = ui.button("Move the mark again", false, new View.OnClickListener() {
            @Override public void onClick(View v) { confirmed = null; refresh(); }
        });
        box.addView(again, ui.wide(0));
        root.addView(box, new FrameLayout.LayoutParams(ui.px(290),
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(root);
        refresh();
    }

    /** True once this screen is done and the phone has not been folded or unfolded yet. */
    private boolean waiting() { return Store.key(Store.screen(this)).equals(confirmed); }

    private void next() {
        int[] s = Store.screen(this);
        Store.keep(this, s);
        if (Store.needsOtherScreen(this, s)) {
            confirmed = Store.key(s);
            refresh();
        } else {
            Toast.makeText(this, "Mark placed", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void refresh() {
        boolean waiting = waiting();
        step.setText(waiting ? "SCREEN 1 OF 2 DONE" : confirmed != null ? "SCREEN 2 OF 2"
                : Store.needsOtherScreen(this, Store.screen(this)) ? "SCREEN 1 OF 2" : "THIS SCREEN");
        title.setText(waiting ? "Now fold or unfold" : "Drag the mark to the key");
        text.setText(waiting ? "The other screen needs its own spot. If the phone locks, unlock it and open "
                + "Side Key Mark again." : "Put it right beside the side key. If you rotate the phone, it should stay there.");
        main.setVisibility(waiting ? View.GONE : View.VISIBLE);
        later.setVisibility(waiting ? View.VISIBLE : View.GONE);
        again.setVisibility(waiting ? View.VISIBLE : View.GONE);
        pad.setEnabled(!waiting);
        pad.invalidate();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString(CONFIRMED, confirmed);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        refresh();
    }

    private static final class Pad extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] at = new int[2];

        Pad(Context c) { super(c); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (!isEnabled()) return true;
            int[] s = Store.screen(getContext());
            float[] spot = Geometry.snap(e.getRawX(), e.getRawY(), s[0], s[1], s[2]);
            Store.save(getContext(), s, (int) spot[0], spot[1]);
            invalidate();
            return true;
        }

        @Override protected void onDraw(Canvas canvas) {
            int[] r = Store.layout(getContext(), Store.screen(getContext()));
            getLocationOnScreen(at);
            canvas.translate(r[0] - at[0], r[1] - at[1]);
            MarkView.draw(canvas, paint, Store.style(getContext()), MarkView.COLORS[Store.color(getContext())],
                    r[4], r[5], r[2], r[3], getResources().getDisplayMetrics().density, 1f);
        }
    }
}
