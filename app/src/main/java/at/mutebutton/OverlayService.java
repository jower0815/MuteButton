package at.mutebutton;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;

public class OverlayService extends Service {
    private static final String CHANNEL = "overlay";
    private static final String STOP = "at.mutebutton.STOP";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private AudioManager audio;
    private SharedPreferences preferences;
    private ImageView button;
    private WindowManager.LayoutParams params;
    private boolean attached;
    private boolean moving;
    private boolean held;
    private float downX, downY;
    private int originalX, originalY;
    private Boolean lastMuted;
    private final SharedPreferences.OnSharedPreferenceChangeListener settingsListener = (prefs, key) -> {
        if (SettingsActivity.TRANSPARENCY.equals(key)) updateTransparency();
    };

    private final Runnable longPress = () -> {
        held = true;
        if (button != null) button.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        stopSelf();
    };
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (!Settings.canDrawOverlays(OverlayService.this)) {
                stopSelf();
                return;
            }
            updateAppearance();
            handler.postDelayed(this, 500);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        windows = getSystemService(WindowManager.class);
        audio = getSystemService(AudioManager.class);
        preferences = getSharedPreferences("overlay", MODE_PRIVATE);
        preferences.registerOnSharedPreferenceChangeListener(settingsListener);
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Schwebender Medienbutton", NotificationManager.IMPORTANCE_LOW));
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, notification());
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (button == null) showButton();
        return START_NOT_STICKY;
    }

    private Notification notification() {
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, OverlayService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(at.mutebutton.R.drawable.ic_volume)
                .setContentTitle("MuteButton ist aktiv")
                .setContentText("Tippen: Ton umschalten · 1 Sekunde halten: beenden")
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Beenden", stop).build())
                .build();
    }

    private void showButton() {
        button = new MediaButtonView(this);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        button.setOnClickListener(v -> toggleMedia());
        button.setOnLongClickListener(v -> { stopSelf(); return true; });
        params = new WindowManager.LayoutParams(dp(64), dp(64),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = preferences.getInt("x", dp(16));
        params.y = preferences.getInt("y", dp(160));
        updateTransparency();
        clampPosition();
        button.setOnTouchListener(this::onTouch);
        try {
            windows.addView(button, params);
            attached = true;
            handler.post(refresh);
        } catch (RuntimeException error) {
            Toast.makeText(this, "Der schwebende Button konnte nicht angezeigt werden.", Toast.LENGTH_LONG).show();
            stopSelf();
        }
    }

    private boolean onTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX(); downY = event.getRawY();
                originalX = params.x; originalY = params.y;
                moving = false; held = false;
                handler.postDelayed(longPress, 1000);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                if (!moving && Math.hypot(dx, dy) > ViewConfiguration.get(this).getScaledTouchSlop()) {
                    moving = true;
                    handler.removeCallbacks(longPress);
                }
                if (moving && !held) {
                    params.x = originalX + Math.round(dx);
                    params.y = originalY + Math.round(dy);
                    clampPosition();
                    if (attached) windows.updateViewLayout(button, params);
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPress);
                if (!moving && !held) view.performClick();
                savePosition();
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                savePosition();
                return true;
            default:
                return true;
        }
    }

    private void toggleMedia() {
        if (audio.isVolumeFixed()) {
            Toast.makeText(this, "Dieses Gerät erlaubt keine Änderung der Medienlautstärke.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            boolean muted = audio.isStreamMute(AudioManager.STREAM_MUSIC);
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    muted ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE, 0);
            // Android preserves the pre-mute volume. Track only mutes owned by this app.
            preferences.edit().putBoolean("mutedByApp", !muted
                    && audio.isStreamMute(AudioManager.STREAM_MUSIC)).apply();
            updateAppearance();
        } catch (SecurityException error) {
            Toast.makeText(this, "Android blockiert gerade die Änderung der Medienlautstärke.", Toast.LENGTH_LONG).show();
        }
    }

    private void updateAppearance() {
        boolean muted = audio.isStreamMute(AudioManager.STREAM_MUSIC);
        if (!muted && preferences.getBoolean("mutedByApp", false)) {
            preferences.edit().putBoolean("mutedByApp", false).apply();
        }
        if (lastMuted != null && lastMuted == muted) return;
        lastMuted = muted;
        button.setImageResource(muted ? R.drawable.button_muted : R.drawable.button_sound_on);
        button.setContentDescription(muted ? "Medienton aktivieren" : "Medienton stummschalten");
    }

    private void updateTransparency() {
        if (button == null) return;
        // Keep window opacity at 1: Android may discard touches to low-opacity
        // windows. Fade only the content so dragging and long press still work.
        button.setAlpha(1f - SettingsActivity.transparency(preferences) / 100f);
    }

    private void clampPosition() {
        int width, height;
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowMetrics metrics = windows.getCurrentWindowMetrics();
            Rect bounds = metrics.getBounds();
            android.graphics.Insets insets = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            width = bounds.width() - insets.left - insets.right;
            height = bounds.height() - insets.top - insets.bottom;
        } else {
            android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
            windows.getDefaultDisplay().getMetrics(metrics);
            width = metrics.widthPixels;
            height = metrics.heightPixels - dp(24);
        }
        params.x = Math.max(0, Math.min(params.x, width - params.width));
        params.y = Math.max(0, Math.min(params.y, height - params.height));
    }

    private void savePosition() {
        if (params != null) preferences.edit().putInt("x", params.x).putInt("y", params.y).apply();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (attached) {
            handler.removeCallbacks(longPress);
            clampPosition();
            windows.updateViewLayout(button, params);
            savePosition();
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        preferences.unregisterOnSharedPreferenceChangeListener(settingsListener);
        savePosition();
        if (attached) { windows.removeView(button); attached = false; }
        if (preferences.getBoolean("mutedByApp", false)) {
            try {
                if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0);
                }
                preferences.edit().putBoolean("mutedByApp", false).apply();
            } catch (SecurityException ignored) {
                // Keep ownership so a later normal shutdown can retry restoring audio.
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
