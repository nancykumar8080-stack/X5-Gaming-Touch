# X5 Gaming Touch (Android Studio Java Project)

- **Package Name**: `com.x5.gamingtouch`
- **Language**: Java 17
- **Min SDK**: API 24 (Android 7.0)
- **Target / Compile SDK**: API 35 (Android 15)

## Key Features
1. **Black & Blue Gaming Dashboard (`MainActivity`)**: Live overlay permission check, floating overlay service toggle, quick-launch cards for Tap Practice and Sensitivity Guide, and hardware summary.
2. **Overlay Permission Flow (`OverlayPermissionActivity`)**: Safe, policy-compliant walkthrough for `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` and Android 13+ notification permission (`POST_NOTIFICATIONS`).
3. **Draggable Floating Overlay Service (`FloatingOverlayService`)**: Persistent circular X5 button rendered via `WindowManager` (`TYPE_APPLICATION_OVERLAY`) inside a `specialUse` foreground service so it stays visible over other apps. Includes touch-slop detection, smooth edge snapping, and proper lifecycle cleanup.
4. **Compact X5 Control Panel**: Tapping the floating button opens a compact overlay panel with shortcuts to Open Dashboard, Start In-App Tap Practice, cycle Sensitivity Presets, or Stop Overlay.
5. **In-App Tap Practice Demo (`TapPracticeActivity`)**: Safe local tap arena with Start/Stop controls, configurable duration (10s / 15s / 30s), real CPS, hit count, reaction time (ms), streak tracking, and haptic feedback.
6. **Sensitivity Guide & Device Info (`SensitivityGuideActivity`, `DeviceInfoHelper`)**: Editable sensitivity sliders (`SharedPreferences`), DPI scaling advice, and live device telemetry (`Build`, `DisplayMetrics`, refresh rate, RAM).

## Safety Guarantee
This project does **not** use `AccessibilityService`, `INJECT_EVENTS`, root commands, or any form of touch injection into other apps or games. All tap practice interaction happens strictly inside `TapPracticeActivity`.

## Opening in Android Studio
1. Extract the project folder.
2. Open the root folder (`X5GamingTouch`) in Android Studio Ladybug or newer.
3. Wait for Gradle Sync (JDK 17 required).
4. Connect an Android device (API 24+) or emulator and press **Run**.
5. On first launch, tap **Grant Permission** to enable **Display over other apps** for X5 Gaming Touch.
