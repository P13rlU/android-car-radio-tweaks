package it.radio.statusbar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.service.notification.NotificationListenerService;

/**
 * Shows the car battery voltage, as measured by the head unit's MCU, as a status-bar icon.
 * iMotor firmware only: it reads android.mcu.IMcuManager (service "im_mcu_service").
 * Being a NotificationListenerService keeps it running after every reboot, and lets
 * {@link ClearActivity} dismiss notifications on firmwares whose notification shade does not open.
 * Enabled with: cmd notification allow_listener it.radio.statusbar/it.radio.statusbar.VoltageService
 */
public class VoltageService extends NotificationListenerService {

    /** The connected listener, for ClearActivity; null while Android has not bound it. */
    static VoltageService connected;

    private static final String TOKEN = "android.mcu.IMcuManager";
    private static final int TX_GET_POWER_VOLTAGE = 32; // millivolts; from the decompiled Stub of android.mcu.jar
    private static final int NOTIFICATION_ID = 1;
    private static final long PERIOD_MS = 5000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private NotificationManager nm;
    private String shown;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    @Override
    public void onListenerConnected() {
        nm = getSystemService(NotificationManager.class);
        // LOW, not MIN: MIN would hide the status-bar icon, which is the whole point
        nm.createNotificationChannel(new NotificationChannel("voltage", getString(R.string.app_name),
                NotificationManager.IMPORTANCE_LOW));
        shown = null;
        handler.removeCallbacks(tick);
        handler.post(tick);
        connected = this;
    }

    @Override
    public void onListenerDisconnected() {
        connected = null;
        handler.removeCallbacks(tick);
    }

    private void update() {
        String volts = format(readMillivolts());
        if (volts.equals(shown)) return;
        shown = volts;
        nm.notify(NOTIFICATION_ID, new Notification.Builder(this, "voltage")
                .setSmallIcon(Icon.createWithBitmap(icon(volts + "V")))
                .setContentTitle(getString(R.string.title, volts))
                .setOngoing(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build());
    }

    /** Battery voltage in mV, or -1 when the MCU service is missing or refuses the call. */
    static int readMillivolts() {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            IBinder mcu = (IBinder) Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, "im_mcu_service");
            if (mcu == null) return -1;
            data.writeInterfaceToken(TOKEN);
            mcu.transact(TX_GET_POWER_VOLTAGE, data, reply, 0);
            reply.readException();
            return reply.readInt();
        } catch (Exception e) {
            return -1;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /** "12.7" for 12738 mV; "--" when there is no reading (the service returns -3 without an MCU). */
    static String format(int millivolts) {
        if (millivolts <= 0) return "--";
        int tenths = (millivolts + 50) / 100; // integer rounding: a float turns 9950 into "9.9"
        return tenths / 10 + "." + tenths % 10;
    }

    /**
     * The text as tall as the icon, squeezed sideways to fit: SystemUI scales the bitmap to fit its
     * square 32 px status-bar icon (a wider bitmap only comes out smaller) and tints it.
     */
    private static Bitmap icon(String text) {
        int size = 96;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFFFFFFFF);
        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size * 1.05f); // digits are ~70% of the text size
        paint.setTextScaleX(Math.min(1f, 0.98f * size / Math.max(paint.measureText(text), 1f)));
        Rect bounds = new Rect();
        paint.getTextBounds(text, 0, text.length(), bounds);
        new Canvas(bitmap).drawText(text, size / 2f, (size - bounds.top - bounds.bottom) / 2f, paint);
        return bitmap;
    }
}
