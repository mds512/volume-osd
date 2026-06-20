package app.volumeosd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * Foreground service that listens for media-volume changes and flashes a small
 * "Volume NN%" overlay on top of whatever is on screen (games included),
 * then hides it after a short delay.
 */
public class VolumeService extends Service {

    // Hidden-but-stable system broadcast fired on every volume change.
    private static final String VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION";
    private static final String EXTRA_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE";

    private static final int HIDE_AFTER_MS = 1500;
    private static final String CHANNEL_ID = "volosd";

    private WindowManager wm;
    private AudioManager am;
    private TextView overlay;
    private WindowManager.LayoutParams lp;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean shown = false;

    private final Runnable hide = () -> {
        if (shown && overlay != null) {
            try { wm.removeView(overlay); } catch (Exception ignored) {}
            shown = false;
        }
    };

    private final BroadcastReceiver volumeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int stream = intent.getIntExtra(EXTRA_STREAM_TYPE, -1);
            if (stream == AudioManager.STREAM_MUSIC) {
                showVolume();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        buildOverlayView();

        IntentFilter filter = new IntentFilter(VOLUME_CHANGED_ACTION);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(volumeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(volumeReceiver, filter);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, buildNotification());
        showVolume(); // confirm it works the moment you start it
        return START_STICKY; // restart if the system kills it
    }

    private void buildOverlayView() {
        float d = getResources().getDisplayMetrics().density;

        overlay = new TextView(this);
        overlay.setTextColor(Color.WHITE);
        overlay.setTextSize(22);
        overlay.setGravity(Gravity.CENTER);
        int px = (int) (16 * d), py = (int) (10 * d);
        overlay.setPadding(px, py, px, py);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#CC000000")); // ~80% black, OLED-friendly
        bg.setCornerRadius(12 * d);
        overlay.setBackground(bg);

        int type = (Build.VERSION.SDK_INT >= 26)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                // NOT_FOCUSABLE + NOT_TOUCHABLE => never steals input from the game
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = (int) (90 * d);
    }

    private void showVolume() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;

        int vol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (max <= 0) return;
        int pct = Math.round(vol * 100f / max);

        overlay.setText("Volume " + pct + "%");
        if (!shown) {
            try { wm.addView(overlay, lp); shown = true; } catch (Exception ignored) {}
        }
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, HIDE_AFTER_MS);
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Volume OSD", NotificationManager.IMPORTANCE_MIN);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle("Volume OSD running")
                .setContentText("Shows volume % when you change it")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(volumeReceiver); } catch (Exception ignored) {}
        handler.removeCallbacks(hide);
        if (shown) {
            try { wm.removeView(overlay); } catch (Exception ignored) {}
            shown = false;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
