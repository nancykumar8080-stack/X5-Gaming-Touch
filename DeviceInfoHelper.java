package com.x5.gamingtouch;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

import java.util.Locale;

/**
 * Reads genuine Android hardware, display, and runtime metadata without
 * requiring privileged or invasive permissions.
 */
public final class DeviceInfoHelper {

    public static class DeviceSnapshot {
        public final String manufacturer;
        public final String model;
        public final String androidVersion;
        public final int sdkInt;
        public final String resolution;
        public final int densityDpi;
        public final String densityBucket;
        public final float refreshRateHz;
        public final long totalRamMb;
        public final long availRamMb;
        public final int cpuCores;
        public final String primaryAbi;

        public DeviceSnapshot(
                String manufacturer,
                String model,
                String androidVersion,
                int sdkInt,
                String resolution,
                int densityDpi,
                String densityBucket,
                float refreshRateHz,
                long totalRamMb,
                long availRamMb,
                int cpuCores,
                String primaryAbi
        ) {
            this.manufacturer = manufacturer;
            this.model = model;
            this.androidVersion = androidVersion;
            this.sdkInt = sdkInt;
            this.resolution = resolution;
            this.densityDpi = densityDpi;
            this.densityBucket = densityBucket;
            this.refreshRateHz = refreshRateHz;
            this.totalRamMb = totalRamMb;
            this.availRamMb = availRamMb;
            this.cpuCores = cpuCores;
            this.primaryAbi = primaryAbi;
        }

        public String getDisplayName() {
            String brand = manufacturer.isEmpty() ? "" :
                    manufacturer.substring(0, 1).toUpperCase(Locale.US) + manufacturer.substring(1);
            if (model.toLowerCase(Locale.US).startsWith(brand.toLowerCase(Locale.US))) {
                return model;
            }
            return (brand + " " + model).trim();
        }
    }

    private DeviceInfoHelper() {
        // Utility class
    }

    public static DeviceSnapshot collect(Context context) {
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int width = metrics.widthPixels;
        int height = metrics.heightPixels;
        float refreshRate = 60.0f;

        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null) {
            Display display = wm.getDefaultDisplay();
            if (display != null) {
                refreshRate = display.getRefreshRate();
                DisplayMetrics realMetrics = new DisplayMetrics();
                display.getRealMetrics(realMetrics);
                width = realMetrics.widthPixels;
                height = realMetrics.heightPixels;
            }
        }

        long totalRamMb = 0L;
        long availRamMb = 0L;
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(info);
            totalRamMb = info.totalMem / (1024L * 1024L);
            availRamMb = info.availMem / (1024L * 1024L);
        }

        String primaryAbi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown";

        return new DeviceSnapshot(
                Build.MANUFACTURER != null ? Build.MANUFACTURER : "Android",
                Build.MODEL != null ? Build.MODEL : "Device",
                Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "Unknown",
                Build.VERSION.SDK_INT,
                width + " × " + height + " px",
                metrics.densityDpi,
                resolveDensityBucket(metrics.densityDpi),
                refreshRate,
                totalRamMb,
                availRamMb,
                Runtime.getRuntime().availableProcessors(),
                primaryAbi
        );
    }

    private static String resolveDensityBucket(int dpi) {
        if (dpi >= DisplayMetrics.DENSITY_XXXHIGH) return "XXXHDPI";
        if (dpi >= DisplayMetrics.DENSITY_XXHIGH) return "XXHDPI";
        if (dpi >= DisplayMetrics.DENSITY_XHIGH) return "XHDPI";
        if (dpi >= DisplayMetrics.DENSITY_HIGH) return "HDPI";
        if (dpi >= DisplayMetrics.DENSITY_MEDIUM) return "MDPI";
        return "LDPI";
    }

    public static String recommendedSmallWidthAdvice(int densityDpi) {
        if (densityDpi >= 520) {
            return "High-density panel detected. Standard sensitivity works cleanly; reduce 4× scope by 5–8 points for micro-adjustments.";
        } else if (densityDpi >= 400) {
            return "Optimal mid-high density range. Balanced preset offers consistent thumb sweep distance across most shooter titles.";
        }
        return "Standard density display. Consider raising General sensitivity by +8 to +12 points for faster 180° turns.";
    }
}
