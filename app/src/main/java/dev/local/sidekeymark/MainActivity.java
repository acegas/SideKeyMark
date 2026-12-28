package dev.local.sidekeymark;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.Executor;

public class MainActivity extends Activity {
    private TextView status, log;
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(pad, pad, pad, pad);

        status = text("", 17);
        button("1. Turn the service on or off", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        button("2. Place the mark on this screen", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PlaceActivity.class));
            }
        });
        button("3. Test with a fingerprint prompt", new View.OnClickListener() {
            @Override public void onClick(View v) { testPrompt(); }
        });
        text("\nHow the mark looks", 17);
        list.addView(new StylePicker(this));
        check("Also show for 3 seconds after switching apps or rotating", Store.BRIEF);
        check("Always show (for testing)", Store.ALWAYS);

        text("\nLog, newest first. It records app and window names, never what is written in them.", 14);
        button("Copy log", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(
                        ClipData.newPlainText("Side Key Mark log", log.getText()));
                toast("Log copied");
            }
        });
        button("Refresh log", new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        });
        button("Clear log", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.prefs(MainActivity.this).edit().remove(Store.LOG).apply();
                refresh();
            }
        });
        log = text("", 12);
        log.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) refresh();
    }

    private void refresh() {
        int[] s = Store.screen(this);
        status.setText((MarkService.running ? "Service: ON" : "Service: OFF")
                + (Store.placed(this, s) ? "\nThis screen: mark placed" : "\nThis screen: mark not placed yet") + "\n");
        log.setText(Store.prefs(this).getString(Store.LOG, ""));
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

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        list.addView(t);
        return t;
    }

    private void button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        list.addView(b);
    }

    private void check(String s, final String key) {
        CheckBox c = new CheckBox(this);
        c.setText(s);
        c.setChecked(Store.prefs(this).getBoolean(key, false));
        c.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton v, boolean on) {
                Store.prefs(MainActivity.this).edit().putBoolean(key, on).apply();
            }
        });
        list.addView(c);
    }
}
