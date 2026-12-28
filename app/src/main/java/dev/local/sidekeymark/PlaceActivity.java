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
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Drag anywhere; the mark snaps to the nearest edge. Saved separately for each screen. */
public class PlaceActivity extends Activity {
    private Pad pad;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        MarkService.useWholeScreen(lp);
        getWindow().setAttributes(lp);

        float dp = getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF1F2933);
        pad = new Pad(this);
        root.addView(pad);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText("Drag until the mark sits beside the side key.\n\n"
                + "Then rotate the phone: the mark should stay beside the key.\n\n"
                + "Do this once folded and once unfolded.");
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(17);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        Button done = new Button(this);
        done.setText("Done");
        done.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        box.addView(done);
        root.addView(box, new FrameLayout.LayoutParams(Math.round(260 * dp),
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(root);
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
        pad.invalidate();
    }

    private static final class Pad extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] at = new int[2];

        Pad(Context c) { super(c); }

        @Override public boolean onTouchEvent(MotionEvent e) {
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
