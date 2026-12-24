package com.x5.gamingtouch;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persistent preference wrapper for floating overlay coordinates, service state,
 * tap practice best stats, and user sensitivity guide profiles.
 */
public class OverlayPrefs {

    private static final String PREFS_NAME = "x5_gaming_touch_prefs";

    private static final String KEY_OVERLAY_ACTIVE = "overlay_active";
    private static final String KEY_BUBBLE_X = "bubble_x";
    private static final String KEY_BUBBLE_Y = "bubble_y";
    private static final String KEY_SNAP_TO_EDGE = "snap_to_edge";
    private static final String KEY_PRESET_NAME = "sensitivity_preset";
    private static final String KEY_GENERAL_SENS = "sens_general";
    private static final String KEY_RED_DOT_SENS = "sens_red_dot";
    private static final String KEY_SCOPE_2X_SENS = "sens_scope_2x";
    private static final String KEY_SCOPE_4X_SENS = "sens_scope_4x";
    private static final String KEY_GYRO_SENS = "sens_gyro";
    private static final String KEY_BEST_CPS = "best_cps";
    private static final String KEY_BEST_REACTION = "best_reaction_ms";
    private static final String KEY_LAST_TAPS = "last_session_taps";

    public static final String PRESET_BALANCED = "Balanced";
    public static final String PRESET_FAST_FLICK = "Fast Flick";
    public static final String PRESET_PRECISION = "Precision Aim";
    public static final String PRESET_CUSTOM = "Custom";

    private final SharedPreferences prefs;

    public OverlayPrefs(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isOverlayActive() {
        return prefs.getBoolean(KEY_OVERLAY_ACTIVE, false);
    }

    public void setOverlayActive(boolean active) {
        prefs.edit().putBoolean(KEY_OVERLAY_ACTIVE, active).apply();
    }

    public int getBubbleX(int fallback) {
        return prefs.getInt(KEY_BUBBLE_X, fallback);
    }

    public int getBubbleY(int fallback) {
        return prefs.getInt(KEY_BUBBLE_Y, fallback);
    }

    public void saveBubblePosition(int x, int y) {
        prefs.edit().putInt(KEY_BUBBLE_X, x).putInt(KEY_BUBBLE_Y, y).apply();
    }

    public boolean isSnapToEdgeEnabled() {
        return prefs.getBoolean(KEY_SNAP_TO_EDGE, true);
    }

    public void setSnapToEdgeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SNAP_TO_EDGE, enabled).apply();
    }

    public String getPresetName() {
        return prefs.getString(KEY_PRESET_NAME, PRESET_BALANCED);
    }

    public void saveSensitivityProfile(
            String preset,
            int general,
            int redDot,
            int scope2x,
            int scope4x,
            int gyro
    ) {
        prefs.edit()
                .putString(KEY_PRESET_NAME, preset)
                .putInt(KEY_GENERAL_SENS, general)
                .putInt(KEY_RED_DOT_SENS, redDot)
                .putInt(KEY_SCOPE_2X_SENS, scope2x)
                .putInt(KEY_SCOPE_4X_SENS, scope4x)
                .putInt(KEY_GYRO_SENS, gyro)
                .apply();
    }

    public void applyNamedPreset(String preset) {
        switch (preset) {
            case PRESET_FAST_FLICK:
                saveSensitivityProfile(PRESET_FAST_FLICK, 112, 102, 86, 68, 125);
                break;
            case PRESET_PRECISION:
                saveSensitivityProfile(PRESET_PRECISION, 78, 72, 58, 42, 85);
                break;
            case PRESET_BALANCED:
            default:
                saveSensitivityProfile(PRESET_BALANCED, 95, 88, 72, 55, 105);
                break;
        }
    }

    public String cyclePreset() {
        String current = getPresetName();
        String next;
        if (PRESET_BALANCED.equals(current)) {
            next = PRESET_FAST_FLICK;
        } else if (PRESET_FAST_FLICK.equals(current)) {
            next = PRESET_PRECISION;
        } else {
            next = PRESET_BALANCED;
        }
        applyNamedPreset(next);
        return next;
    }

    public int getGeneralSensitivity() {
        return prefs.getInt(KEY_GENERAL_SENS, 95);
    }

    public int getRedDotSensitivity() {
        return prefs.getInt(KEY_RED_DOT_SENS, 88);
    }

    public int getScope2xSensitivity() {
        return prefs.getInt(KEY_SCOPE_2X_SENS, 72);
    }

    public int getScope4xSensitivity() {
        return prefs.getInt(KEY_SCOPE_4X_SENS, 55);
    }

    public int getGyroSensitivity() {
        return prefs.getInt(KEY_GYRO_SENS, 105);
    }

    public float getBestCps() {
        return prefs.getFloat(KEY_BEST_CPS, 0f);
    }

    public long getBestReactionMs() {
        return prefs.getLong(KEY_BEST_REACTION, 0L);
    }

    public int getLastSessionTaps() {
        return prefs.getInt(KEY_LAST_TAPS, 0);
    }

    public void recordPracticeResult(int totalTaps, float cps, long avgReactionMs) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_LAST_TAPS, totalTaps);
        if (cps > getBestCps()) {
            editor.putFloat(KEY_BEST_CPS, cps);
        }
        long currentBestReaction = getBestReactionMs();
        if (avgReactionMs > 0 && (currentBestReaction == 0L || avgReactionMs < currentBestReaction)) {
            editor.putLong(KEY_BEST_REACTION, avgReactionMs);
        }
        editor.apply();
    }
}
