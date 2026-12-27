package android.hardware.biometrics;

import android.content.Context;
import android.content.DialogInterface;
import android.os.CancellationSignal;
import java.util.concurrent.Executor;

/** Compile-time stand-in for the API 28 class. Never packaged; the phone supplies the real one. */
public class BiometricPrompt {
    public static class AuthenticationResult { }
    public abstract static class AuthenticationCallback {
        public void onAuthenticationError(int code, CharSequence msg) { }
        public void onAuthenticationSucceeded(AuthenticationResult r) { }
    }
    public static class Builder {
        public Builder(Context c) { }
        public Builder setTitle(CharSequence s) { return this; }
        public Builder setSubtitle(CharSequence s) { return this; }
        public Builder setNegativeButton(CharSequence s, Executor e, DialogInterface.OnClickListener l) { return this; }
        public BiometricPrompt build() { return null; }
    }
    public void authenticate(CancellationSignal c, Executor e, AuthenticationCallback cb) { }
}
