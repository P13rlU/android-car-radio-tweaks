package it.radio.statusbar;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

/** Launcher icon that dismisses every clearable notification, like "Clear all" in the shade. */
public class ClearActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        VoltageService listener = VoltageService.connected;
        if (listener != null) {
            listener.cancelAllNotifications(); // ongoing ones, like the voltage, stay
        } else {
            Toast.makeText(this, R.string.not_enabled, Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
