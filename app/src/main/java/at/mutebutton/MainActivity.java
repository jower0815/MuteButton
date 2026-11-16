package at.mutebutton;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private boolean waitingForOverlay;
    private boolean requestingNotifications;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        waitingForOverlay = state != null && state.getBoolean("waiting");
        requestingNotifications = state != null && state.getBoolean("notifications");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(48, 48, 48, 48);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_mute);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        float density = getResources().getDisplayMetrics().density;
        layout.addView(logo, new LinearLayout.LayoutParams(Math.round(168 * density), Math.round(112 * density)));
        TextView title = new TextView(this);
        title.setText("MuteButton");
        title.setTextSize(32);
        layout.addView(title);
        TextView instructions = new TextView(this);
        instructions.setText(R.string.start_instructions);
        instructions.setTextSize(18);
        instructions.setPadding(0, 32, 0, 32);
        layout.addView(instructions);
        Button start = new Button(this);
        start.setText(R.string.start_button);
        start.setTextSize(22);
        start.setMinHeight(Math.round(88 * getResources().getDisplayMetrics().density));
        start.setOnClickListener(v -> begin());
        layout.addView(start, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        Button settings = new Button(this);
        settings.setText(R.string.settings_button);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        layout.addView(settings, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(layout);
    }

    private void begin() {
        if (!Settings.canDrawOverlays(this)) {
            waitingForOverlay = true;
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED && !requestingNotifications) {
            requestingNotifications = true;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        startForegroundService(new Intent(this, OverlayService.class));
        finish();
    }

    @Override protected void onResume() {
        super.onResume();
        if (waitingForOverlay) {
            waitingForOverlay = false;
            if (Settings.canDrawOverlays(this)) begin();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1) begin();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("waiting", waitingForOverlay);
        state.putBoolean("notifications", requestingNotifications);
        super.onSaveInstanceState(state);
    }
}
