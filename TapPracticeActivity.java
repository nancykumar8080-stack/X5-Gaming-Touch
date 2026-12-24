package com.x5.gamingtouch;

import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;
import java.util.Random;

/**
 * Safe in-app tap speed and reaction practice demo.
 * All touch events stay strictly inside this activity arena — zero external
 * app interaction or tap injection is performed.
 */
public class TapPracticeActivity extends AppCompatActivity {

    private static final long DEFAULT_DURATION_MS = 15_000L;

    private OverlayPrefs prefs;
    private Vibrator vibrator;
    private final Random random = new Random();

    private FrameLayout practiceArena;
    private View targetButton;
    private TextView tvTimer;
    private TextView tvTapCount;
    private TextView tvCps;
    private TextView tvAvgReaction;
    private TextView tvBestStreak;
    private TextView tvArenaPrompt;
    private MaterialButton btnStartStop;

    private CountDownTimer timer;
    private boolean running = false;
    private long sessionStartMs = 0L;
    private long lastTargetShownMs = 0L;
    private long totalReactionMs = 0L;
    private int tapCount = 0;
    private int currentStreak = 0;
    private int bestStreak = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tap_practice);

        prefs = new OverlayPrefs(this);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        practiceArena = findViewById(R.id.practiceArena);
        targetButton = findViewById(R.id.targetButton);
        tvTimer = findViewById(R.id.tvPracticeTimer);
        tvTapCount = findViewById(R.id.tvTapCount);
        tvCps = findViewById(R.id.tvCps);
        tvAvgReaction = findViewById(R.id.tvAvgReaction);
        tvBestStreak = findViewById(R.id.tvBestStreak);
        tvArenaPrompt = findViewById(R.id.tvArenaPrompt);
        btnStartStop = findViewById(R.id.btnStartStopPractice);

        findViewById(R.id.btnBackPractice).setOnClickListener(v -> finish());
        btnStartStop.setOnClickListener(v -> {
            if (running) {
                stopSession(false);
            } else {
                startSession();
            }
        });

        targetButton.setOnClickListener(v -> onTargetHit());
    }

    private void startSession() {
        running = true;
        tapCount = 0;
        currentStreak = 0;
        bestStreak = 0;
        totalReactionMs = 0L;
        sessionStartMs = SystemClock.elapsedRealtime();

        tvArenaPrompt.setVisibility(View.GONE);
        targetButton.setVisibility(View.VISIBLE);
        btnStartStop.setText(R.string.action_stop_demo);
        updateStatsUi(DEFAULT_DURATION_MS);

        practiceArena.post(this::moveTargetRandomly);

        timer = new CountDownTimer(DEFAULT_DURATION_MS, 100L) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateStatsUi(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                stopSession(true);
            }
        }.start();
    }

    private void onTargetHit() {
        if (!running) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (lastTargetShownMs > 0L) {
            totalReactionMs += Math.max(0L, now - lastTargetShownMs);
        }
        tapCount++;
        currentStreak++;
        if (currentStreak > bestStreak) {
            bestStreak = currentStreak;
        }
        triggerLightHaptic();
        moveTargetRandomly();
        updateStatsUi(Math.max(0L, DEFAULT_DURATION_MS - (now - sessionStartMs)));
    }

    private void moveTargetRandomly() {
        int arenaW = practiceArena.getWidth();
        int arenaH = practiceArena.getHeight();
        int targetW = targetButton.getWidth() > 0 ? targetButton.getWidth() : dpToPx(64);
        int targetH = targetButton.getHeight() > 0 ? targetButton.getHeight() : dpToPx(64);
        int padding = dpToPx(16);

        int maxX = Math.max(padding, arenaW - targetW - padding);
        int maxY = Math.max(padding, arenaH - targetH - padding);

        float nextX = padding + random.nextInt(Math.max(1, maxX - padding + 1));
        float nextY = padding + random.nextInt(Math.max(1, maxY - padding + 1));

        targetButton.setX(nextX);
        targetButton.setY(nextY);
        lastTargetShownMs = SystemClock.elapsedRealtime();
    }

    private void stopSession(boolean completed) {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        running = false;
        targetButton.setVisibility(View.INVISIBLE);
        tvArenaPrompt.setVisibility(View.VISIBLE);
        tvArenaPrompt.setText(completed
                ? R.string.practice_complete_prompt
                : R.string.practice_ready_prompt);
        btnStartStop.setText(R.string.action_start_demo);

        long elapsedMs = Math.max(1L, SystemClock.elapsedRealtime() - sessionStartMs);
        float cps = tapCount / (elapsedMs / 1000f);
        long avgReaction = tapCount > 0 ? totalReactionMs / tapCount : 0L;

        if (tapCount > 0) {
            prefs.recordPracticeResult(tapCount, cps, avgReaction);
        }
        updateStatsUi(completed ? 0L : DEFAULT_DURATION_MS);
    }

    private void updateStatsUi(long remainingMs) {
        tvTimer.setText(String.format(Locale.US, "%.1fs", remainingMs / 1000f));
        tvTapCount.setText(String.valueOf(tapCount));
        tvBestStreak.setText(String.valueOf(bestStreak));

        long elapsedMs = running ? Math.max(1L, SystemClock.elapsedRealtime() - sessionStartMs) : 0L;
        float cps = elapsedMs > 0 ? tapCount / (elapsedMs / 1000f) : 0f;
        tvCps.setText(String.format(Locale.US, "%.1f", cps));

        long avgReaction = tapCount > 0 ? totalReactionMs / tapCount : 0L;
        tvAvgReaction.setText(avgReaction > 0 ? avgReaction + " ms" : "—");
    }

    private void triggerLightHaptic() {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(14);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (running) {
            stopSession(false);
        }
    }

    @Override
    protected void onDestroy() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        super.onDestroy();
    }
}
