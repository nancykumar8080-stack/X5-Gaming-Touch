package com.x5.gamingtouch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/**
 * Primary X5 Gaming Touch dashboard displaying overlay service status,
 * permission health, quick actions, sensitivity profile, and hardware summary.
 */
public class MainActivity extends AppCompatActivity {

    private OverlayPrefs prefs;

    private TextView tvPermissionState;
    private TextView tvServiceState;
    private TextView tvBestCps;
    private TextView tvBestReaction;
    private TextView tvActivePreset;
    private TextView tvDeviceSummary;
    private MaterialButton btnToggleOverlay;
    private MaterialButton btnGrantPermission;

    private final BroadcastReceiver overlayStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (FloatingOverlayService.ACTION_OVERLAY_STATE.equals(intent.getAction())) {
                refreshDashboardState();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new OverlayPrefs(this);
        bindViews();
        populateDeviceSummary();
    }

    private void bindViews() {
        tvPermissionState = findViewById(R.id.tvPermissionState);
        tvServiceState = findViewById(R.id.tvServiceState);
        tvBestCps = findViewById(R.id.tvBestCps);
        tvBestReaction = findViewById(R.id.tvBestReaction);
        tvActivePreset = findViewById(R.id.tvActivePreset);
        tvDeviceSummary = findViewById(R.id.tvDeviceSummary);
        btnToggleOverlay = findViewById(R.id.btnToggleOverlay);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);

        btnToggleOverlay.setOnClickListener(v -> handleOverlayToggle());
        btnGrantPermission.setOnClickListener(v ->
                startActivity(new Intent(this, OverlayPermissionActivity.class))
        );

        findViewById(R.id.cardTapPractice).setOnClickListener(v ->
                startActivity(new Intent(this, TapPracticeActivity.class))
        );

        findViewById(R.id.cardSensitivityGuide).setOnClickListener(v ->
                startActivity(new Intent(this, SensitivityGuideActivity.class))
        );

        findViewById(R.id.cardPermissionSetup).setOnClickListener(v ->
                startActivity(new Intent(this, OverlayPermissionActivity.class))
        );
    }

    private void populateDeviceSummary() {
        DeviceInfoHelper.DeviceSnapshot info = DeviceInfoHelper.collect(this);
        String summary = String.format(
                Locale.US,
                "%s · Android %s · %.0f Hz · %d DPI",
                info.getDisplayName(),
                info.androidVersion,
                info.refreshRateHz,
                info.densityDpi
        );
        tvDeviceSummary.setText(summary);
    }

    private void handleOverlayToggle() {
        if (!PermissionUtils.canDrawOverlays(this)) {
            startActivity(new Intent(this, OverlayPermissionActivity.class));
            return;
        }

        if (prefs.isOverlayActive()) {
            FloatingOverlayService.stop(this);
            Toast.makeText(this, R.string.toast_overlay_stopped, Toast.LENGTH_SHORT).show();
        } else {
            FloatingOverlayService.start(this);
            Toast.makeText(this, R.string.toast_overlay_started, Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshDashboardState() {
        boolean hasOverlayPerm = PermissionUtils.canDrawOverlays(this);
        boolean overlayActive = hasOverlayPerm && prefs.isOverlayActive();

        tvPermissionState.setText(hasOverlayPerm
                ? R.string.status_permission_granted
                : R.string.status_permission_required);
        tvPermissionState.setTextColor(ContextCompat.getColor(
                this,
                hasOverlayPerm ? R.color.x5_status_ok : R.color.x5_status_warn
        ));

        tvServiceState.setText(overlayActive
                ? R.string.status_overlay_active
                : R.string.status_overlay_idle);

        btnToggleOverlay.setText(overlayActive
                ? R.string.action_stop_overlay
                : R.string.action_start_overlay);

        btnGrantPermission.setText(hasOverlayPerm
                ? R.string.action_manage_permissions
                : R.string.action_grant_permission);

        float bestCps = prefs.getBestCps();
        tvBestCps.setText(bestCps > 0 ? String.format(Locale.US, "%.1f", bestCps) : "—");

        long bestReaction = prefs.getBestReactionMs();
        tvBestReaction.setText(bestReaction > 0 ? bestReaction + " ms" : "—");

        tvActivePreset.setText(prefs.getPresetName());
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(FloatingOverlayService.ACTION_OVERLAY_STATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(overlayStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(overlayStateReceiver, filter);
        }
        refreshDashboardState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(overlayStateReceiver);
        } catch (IllegalArgumentException ignored) {
            // Receiver already unregistered
        }
    }
}
