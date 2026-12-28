package dev.local.sidekeymark;

import android.app.Activity;
import android.content.DialogInterface;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.widget.Toast;
import java.util.concurrent.Executor;

/** A real fingerprint prompt, to check that the mark shows. */
final class TestPrompt {
    private TestPrompt() {}

    static void show(final Activity a, final Runnable accepted) {
        final Executor main = new Executor() {
            @Override public void execute(Runnable r) { a.runOnUiThread(r); }
        };
        try {
            new BiometricPrompt.Builder(a)
                    .setTitle("Test prompt")
                    .setSubtitle("The mark should be flashing beside the side key")
                    .setNegativeButton("Close", main, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { }
                    })
                    .build()
                    .authenticate(new CancellationSignal(), main, new BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationError(int code, CharSequence msg) {
                            toast(a, String.valueOf(msg));
                        }
                        @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                            toast(a, "Fingerprint accepted");
                            if (accepted != null) accepted.run();
                        }
                    });
        } catch (RuntimeException ex) {
            toast(a, "Could not open a prompt: " + ex.getMessage());
        }
    }

    private static void toast(Activity a, String s) { Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); }
}
