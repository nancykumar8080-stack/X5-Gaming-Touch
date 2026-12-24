package com.x5.gamingtouch;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

/**
 * Foreground service hosting the draggable circular X5 floating button and
 * its compact X5 control panel. Uses {@code TYPE_APPLICATION_OVERLAY} on
 * Android 8.0+ so it remains visible over other apps once permitted by the user.
 *
 * Strictly safe: NEVER injects touch events into external apps or games.
 */
public class FloatingOverlayService extends Service {

    public static final String ACTION_START = "com.x5.gamingtouch.action.START_OVERLAY";
    public static final String ACTION_STOP = "com.x5.gamingtouch.action.STOP_OVERLAY";
    public static final String ACTION_OVERLAY_STATE = "com.x5.gamingtouch.action.OVERLAY_STATE_CHANGED";
    public static final String EXTRA_RUNNING = "extra_running";

    private static final int NOTIFICATION_ID = 5001;

    private WindowManager windowManager;
    private OverlayPrefs prefs;

    private View bubbleView;
    private WindowManager.LayoutParams bubbleParams;

    private View panelView;
    private WindowManager.LayoutParams panelParams;
    private boolean isPanelVisible = false;

    private ValueAnimator snapAnimator;
    private int touchSlop;
    private int screenWidth;
    private int screenHeight;

    private int initialX;
    private int initialY;
    private float initialTouchX;
    private float initialTouchY;
    private boolean isDragging;

    public static void start(Context context) {
        Intent intent = new Intent(context, FloatingOverlayService.class);
        intent.setAction(ACTION_START);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stop(Context context) {
        Intent intent = new Intent(context, FloatingOverlayService.class);
        intent.setAction(ACTION_STOP);
        context.startService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new OverlayPrefs(this);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        updateScreenBounds();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;

        if (ACTION_STOP.equals(action)) {
            stopOverlayAndSelf();
            return START_NOT_STICKY;
        }

        if (!PermissionUtils.canDrawOverlays(this)) {
            prefs.setOverlayActive(false);
            broadcastState(false);
            stopSelf();
            return START_NOT_STICKY;
        }

        startForegroundNotification();
        ensureBubbleAttached();
        prefs.setOverlayActive(true);
        broadcastState(true);
        return START_STICKY;
    }

    private void startForegroundNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPending = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stopIntent = new Intent(this, FloatingOverlayService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(
                this,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, X5Application.OVERLAY_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_overlay_bubble)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_body))
                .setContentIntent(contentPending)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(R.drawable.ic_close, getString(R.string.action_stop), stopPending)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private int getOverlayWindowType() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    @SuppressLint("InflateParams")
    private void ensureBubbleAttached() {
        if (bubbleView != null || windowManager == null) {
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        bubbleView = inflater.inflate(R.layout.overlay_floating_button, null);

        int defaultX = Math.max(24, screenWidth - dpToPx(72));
        int defaultY = Math.max(180, screenHeight / 3);

        bubbleParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = clamp(prefs.getBubbleX(defaultX), 0, Math.max(0, screenWidth - dpToPx(56)));
        bubbleParams.y = clamp(prefs.getBubbleY(defaultY), dpToPx(24), Math.max(dpToPx(24), screenHeight - dpToPx(96)));

        bubbleView.setOnTouchListener(this::handleBubbleTouch);

        try {
            windowManager.addView(bubbleView, bubbleParams);
        } catch (RuntimeException ignored) {
            bubbleView = null;
            stopOverlayAndSelf();
        }
    }

    private boolean handleBubbleTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelSnapAnimation();
                initialX = bubbleParams.x;
                initialY = bubbleParams.y;
                initialTouchX = event.getRawX();
                initialTouchY = event.getRawY();
                isDragging = false;
                view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(100).start();
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - initialTouchX;
                float dy = event.getRawY() - initialTouchY;
                if (!isDragging && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                    isDragging = true;
                    hideControlPanel();
                }
                if (isDragging) {
                    int bubbleW = bubbleView.getWidth() > 0 ? bubbleView.getWidth() : dpToPx(56);
                    int bubbleH = bubbleView.getHeight() > 0 ? bubbleView.getHeight() : dpToPx(56);
                    bubbleParams.x = clamp((int) (initialX + dx), 0, Math.max(0, screenWidth - bubbleW));
                    bubbleParams.y = clamp((int) (initialY + dy), dpToPx(24), Math.max(dpToPx(24), screenHeight - bubbleH));
                    safeUpdateViewLayout(bubbleView, bubbleParams);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                if (!isDragging) {
                    view.performClick();
                    toggleControlPanel();
                } else {
                    if (prefs.isSnapToEdgeEnabled()) {
                        snapBubbleToNearestEdge();
                    } else {
                        prefs.saveBubblePosition(bubbleParams.x, bubbleParams.y);
                    }
                }
                return true;

            default:
                return false;
        }
    }

    private void snapBubbleToNearestEdge() {
        int bubbleW = bubbleView != null && bubbleView.getWidth() > 0 ? bubbleView.getWidth() : dpToPx(56);
        int margin = dpToPx(12);
        int targetX = (bubbleParams.x + bubbleW / 2) < (screenWidth / 2)
                ? margin
                : Math.max(margin, screenWidth - bubbleW - margin);

        cancelSnapAnimation();
        snapAnimator = ValueAnimator.ofInt(bubbleParams.x, targetX);
        snapAnimator.setDuration(180);
        snapAnimator.setInterpolator(new DecelerateInterpolator());
        snapAnimator.addUpdateListener(animation -> {
            if (bubbleView != null && bubbleParams != null) {
                bubbleParams.x = (int) animation.getAnimatedValue();
                safeUpdateViewLayout(bubbleView, bubbleParams);
            }
        });
        snapAnimator.start();
        prefs.saveBubblePosition(targetX, bubbleParams.y);
    }

    @SuppressLint("InflateParams")
    private void toggleControlPanel() {
        if (isPanelVisible) {
            hideControlPanel();
            return;
        }

        if (windowManager == null || bubbleParams == null) {
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        panelView = inflater.inflate(R.layout.overlay_control_panel, null);

        bindPanelActions(panelView);

        int panelWidth = dpToPx(248);
        int panelX = (bubbleParams.x < screenWidth / 2)
                ? clamp(bubbleParams.x + dpToPx(64), dpToPx(12), Math.max(dpToPx(12), screenWidth - panelWidth - dpToPx(12)))
                : clamp(bubbleParams.x - panelWidth - dpToPx(8), dpToPx(12), Math.max(dpToPx(12), screenWidth - panelWidth - dpToPx(12)));
        int panelY = clamp(bubbleParams.y - dpToPx(36), dpToPx(40), Math.max(dpToPx(40), screenHeight - dpToPx(290)));

        panelParams = new WindowManager.LayoutParams(
                panelWidth,
                WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        panelParams.gravity = Gravity.TOP | Gravity.START;
        panelParams.x = panelX;
        panelParams.y = panelY;

        panelView.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_OUTSIDE) {
                hideControlPanel();
                return true;
            }
            return false;
        });

        try {
            windowManager.addView(panelView, panelParams);
            isPanelVisible = true;
            panelView.setAlpha(0f);
            panelView.setScaleX(0.95f);
            panelView.setScaleY(0.95f);
            panelView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140).start();
        } catch (RuntimeException ignored) {
            panelView = null;
            isPanelVisible = false;
        }
    }

    private void bindPanelActions(View root) {
        TextView presetLabel = root.findViewById(R.id.tvPanelPreset);
        TextView bestCpsLabel = root.findViewById(R.id.tvPanelBestCps);

        presetLabel.setText(prefs.getPresetName());
        float bestCps = prefs.getBestCps();
        bestCpsLabel.setText(bestCps > 0 ? String.format("%.1f CPS", bestCps) : "No runs");

        root.findViewById(R.id.btnPanelClose).setOnClickListener(v -> hideControlPanel());

        root.findViewById(R.id.btnPanelPractice).setOnClickListener(v -> {
            hideControlPanel();
            Intent intent = new Intent(this, TapPracticeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        root.findViewById(R.id.btnPanelPreset).setOnClickListener(v -> {
            String nextPreset = prefs.cyclePreset();
            presetLabel.setText(nextPreset);
        });

        root.findViewById(R.id.btnPanelDashboard).setOnClickListener(v -> {
            hideControlPanel();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        root.findViewById(R.id.btnPanelStop).setOnClickListener(v -> stopOverlayAndSelf());
    }

    private void hideControlPanel() {
        if (panelView != null && windowManager != null) {
            try {
                windowManager.removeView(panelView);
            } catch (IllegalArgumentException ignored) {
                // View already detached
            }
        }
        panelView = null;
        isPanelVisible = false;
    }

    private void removeBubbleView() {
        if (bubbleView != null && windowManager != null) {
            try {
                windowManager.removeView(bubbleView);
            } catch (IllegalArgumentException ignored) {
                // View already detached
            }
        }
        bubbleView = null;
    }

    private void safeUpdateViewLayout(View view, WindowManager.LayoutParams params) {
        if (view != null && windowManager != null) {
            try {
                windowManager.updateViewLayout(view, params);
            } catch (IllegalArgumentException ignored) {
                // View detached during orientation or shutdown
            }
        }
    }

    private void cancelSnapAnimation() {
        if (snapAnimator != null) {
            snapAnimator.cancel();
            snapAnimator = null;
        }
    }

    private void updateScreenBounds() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        screenWidth = metrics.widthPixels;
        screenHeight = metrics.heightPixels;
    }

    private void stopOverlayAndSelf() {
        cancelSnapAnimation();
        hideControlPanel();
        removeBubbleView();
        prefs.setOverlayActive(false);
        broadcastState(false);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void broadcastState(boolean running) {
        Intent update = new Intent(ACTION_OVERLAY_STATE);
        update.setPackage(getPackageName());
        update.putExtra(EXTRA_RUNNING, running);
        sendBroadcast(update);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateScreenBounds();
        hideControlPanel();
        if (bubbleView != null && bubbleParams != null) {
            bubbleParams.x = clamp(bubbleParams.x, 0, Math.max(0, screenWidth - dpToPx(56)));
            bubbleParams.y = clamp(bubbleParams.y, dpToPx(24), Math.max(dpToPx(24), screenHeight - dpToPx(96)));
            safeUpdateViewLayout(bubbleView, bubbleParams);
        }
    }

    @Override
    public void onDestroy() {
        cancelSnapAnimation();
        hideControlPanel();
        removeBubbleView();
        prefs.setOverlayActive(false);
        broadcastState(false);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
