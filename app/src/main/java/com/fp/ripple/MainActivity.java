package com.fp.ripple;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 200, 48, 48);

        Button on = new Button(this);
        on.setText("1. Enable service");
        on.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        TextView label = new TextView(this);
        label.setText("2. Sensor height (right = lower)");

        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(getSharedPreferences("fx", 0).getInt("y", 86));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int val, boolean user) {
                getSharedPreferences("fx", 0).edit().putInt("y", val).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });

        Button test = new Button(this);
        test.setText("3. Preview");
        test.setOnClickListener(v -> {
            if (FxService.me != null) FxService.me.play();
            else Toast.makeText(this, "Enable the service first", Toast.LENGTH_SHORT).show();
        });

        l.addView(on);
        l.addView(label);
        l.addView(bar);
        l.addView(test);
        setContentView(l);
    }
}
