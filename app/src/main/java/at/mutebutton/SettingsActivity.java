package at.mutebutton;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

public class SettingsActivity extends Activity {
    static final String TRANSPARENCY = "transparency";
    static final int MAX_TRANSPARENCY = 80;
    static int transparency(SharedPreferences preferences) {
        return Math.max(0, Math.min(MAX_TRANSPARENCY, preferences.getInt(TRANSPARENCY, 0)));
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences preferences = getSharedPreferences("overlay", MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(dp(24), dp(32), dp(24), dp(24));
        scroll.addView(layout);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("Settings");
        title.setTextSize(30);
        layout.addView(title);

        TextView description = new TextView(this);
        description.setText("Transparenz des Buttons\nDie Änderung wird sofort übernommen und gespeichert.");
        description.setTextSize(18);
        description.setPadding(0, dp(24), 0, dp(24));
        layout.addView(description);

        ImageView preview = new MediaButtonView(this);
        preview.setImageResource(R.drawable.button_sound_on);
        preview.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        layout.addView(preview, new LinearLayout.LayoutParams(dp(64), dp(64)));

        TextView value = new TextView(this);
        value.setTextSize(18);
        value.setPadding(0, dp(24), 0, dp(8));
        layout.addView(value);

        SeekBar slider = new SeekBar(this);
        slider.setMax(MAX_TRANSPARENCY);
        slider.setProgress(transparency(preferences));
        slider.setContentDescription("Button-Transparenz in Prozent");
        layout.addView(slider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
        value.setText(slider.getProgress() + " % transparent");
        preview.setAlpha(1f - slider.getProgress() / 100f);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                value.setText(progress + " % transparent");
                preview.setAlpha(1f - progress / 100f);
                preferences.edit().putInt(TRANSPARENCY, progress).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        TextView hint = new TextView(this);
        hint.setText("0 % = vollständig sichtbar\n80 % = stark transparent\nDer Button bleibt immer etwas sichtbar und bedienbar.");
        hint.setPadding(0, dp(8), 0, dp(24));
        layout.addView(hint);

        Button back = new Button(this);
        back.setText("Zurück");
        back.setOnClickListener(v -> finish());
        layout.addView(back);
        setContentView(scroll);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
