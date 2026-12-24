package com.x5.gamingtouch;

import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Displays editable sensitivity reference sliders saved to SharedPreferences
 * alongside genuine Android device display and hardware details.
 */
public class SensitivityGuideActivity extends AppCompatActivity {

    private OverlayPrefs prefs;

    private TextView tvCurrentPreset;
    private TextView tvGeneralValue;
    private TextView tvRedDotValue;
    private TextView tvScope2xValue;
    private TextView tvScope4xValue;
    private TextView tvGyroValue;
    private TextView tvDeviceDetails;
    private TextView tvDpiAdvice;

    private SeekBar sbGeneral;
    private SeekBar sbRedDot;
    private SeekBar sbScope2x;
    private SeekBar sbScope4x;
    private SeekBar sbGyro;

    private boolean isApplyingPreset = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sensitivity_guide);

        prefs = new OverlayPrefs(this);
        bindViews();
        loadSavedValues();
        populateDeviceInfo();
    }

    private void bindViews() {
        tvCurrentPreset = findViewById(R.id.tvCurrentPreset);
        tvGeneralValue = findViewById(R.id.tvGeneralValue);
        tvRedDotValue = findViewById(R.id.tvRedDotValue);
        tvScope2xValue = findViewById(R.id.tvScope2xValue);
        tvScope4xValue = findViewById(R.id.tvScope4xValue);
        tvGyroValue = findViewById(R.id.tvGyroValue);
        tvDeviceDetails = findViewById(R.id.tvDeviceDetails);
        tvDpiAdvice = findViewById(R.id.tvDpiAdvice);

        sbGeneral = findViewById(R.id.sbGeneral);
        sbRedDot = findViewById(R.id.sbRedDot);
        sbScope2x = findViewById(R.id.sbScope2x);
        sbScope4x = findViewById(R.id.sbScope4x);
        sbGyro = findViewById(R.id.sbGyro);

        findViewById(R.id.btnBackSensitivity).setOnClickListener(v -> finish());

        findViewById(R.id.btnPresetBalanced).setOnClickListener(v -> applyPreset(OverlayPrefs.PRESET_BALANCED));
        findViewById(R.id.btnPresetFast).setOnClickListener(v -> applyPreset(OverlayPrefs.PRESET_FAST_FLICK));
        findViewById(R.id.btnPresetPrecision).setOnClickListener(v -> applyPreset(OverlayPrefs.PRESET_PRECISION));

        attachSliderListener(sbGeneral, tvGeneralValue);
        attachSliderListener(sbRedDot, tvRedDotValue);
        attachSliderListener(sbScope2x, tvScope2xValue);
        attachSliderListener(sbScope4x, tvScope4xValue);
        attachSliderListener(sbGyro, tvGyroValue);

        findViewById(R.id.btnSaveSensitivity).setOnClickListener(v -> {
            prefs.saveSensitivityProfile(
                    tvCurrentPreset.getText().toString(),
                    sbGeneral.getProgress(),
                    sbRedDot.getProgress(),
                    sbScope2x.getProgress(),
                    sbScope4x.getProgress(),
                    sbGyro.getProgress()
            );
            Toast.makeText(this, R.string.toast_sensitivity_saved, Toast.LENGTH_SHORT).show();
        });
    }

    private void attachSliderListener(SeekBar seekBar, TextView label) {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                label.setText(String.valueOf(progress));
                if (fromUser && !isApplyingPreset) {
                    tvCurrentPreset.setText(OverlayPrefs.PRESET_CUSTOM);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
    }

    private void applyPreset(String preset) {
        prefs.applyNamedPreset(preset);
        loadSavedValues();
    }

    private void loadSavedValues() {
        isApplyingPreset = true;
        tvCurrentPreset.setText(prefs.getPresetName());

        sbGeneral.setProgress(prefs.getGeneralSensitivity());
        sbRedDot.setProgress(prefs.getRedDotSensitivity());
        sbScope2x.setProgress(prefs.getScope2xSensitivity());
        sbScope4x.setProgress(prefs.getScope4xSensitivity());
        sbGyro.setProgress(prefs.getGyroSensitivity());

        tvGeneralValue.setText(String.valueOf(sbGeneral.getProgress()));
        tvRedDotValue.setText(String.valueOf(sbRedDot.getProgress()));
        tvScope2xValue.setText(String.valueOf(sbScope2x.getProgress()));
        tvScope4xValue.setText(String.valueOf(sbScope4x.getProgress()));
        tvGyroValue.setText(String.valueOf(sbGyro.getProgress()));
        isApplyingPreset = false;
    }

    private void populateDeviceInfo() {
        DeviceInfoHelper.DeviceSnapshot info = DeviceInfoHelper.collect(this);
        String details = String.format(
                Locale.US,
                "Device: %s\nAndroid: %s (API %d)\nDisplay: %s @ %.0f Hz\nDensity: %d DPI (%s)\nMemory: %d MB avail / %d MB total\nCPU: %d cores (%s)",
                info.getDisplayName(),
                info.androidVersion,
                info.sdkInt,
                info.resolution,
                info.refreshRateHz,
                info.densityDpi,
                info.densityBucket,
                info.availRamMb,
                info.totalRamMb,
                info.cpuCores,
                info.primaryAbi
        );
        tvDeviceDetails.setText(details);
        tvDpiAdvice.setText(DeviceInfoHelper.recommendedSmallWidthAdvice(info.densityDpi));
    }
}
