# BootLaunch Lite

Ultra-lightweight Android 11 (SDK 30) boot launcher designed for resource-constrained Android TV boxes (including Allwinner `sun50iw12p1`).

## Key Design Choices
- **Zero external libraries**: Pure native Android framework (`android.app.Activity`, `BroadcastReceiver`, `SharedPreferences`). No AppCompat, Leanback, or third-party dependencies.
- **Zero persistent background RAM**: No foreground or sticky `Service`. `BootReceiver` wakes briefly on `BOOT_COMPLETED`, launches your chosen app (with optional 0–10s delay via `goAsync()`), and exits.
- **Android 11 (SDK 30) ready**: Includes `<queries>` package visibility for Leanback + standard apps and `SYSTEM_ALERT_WINDOW` background-launch handling.

## Build via GitHub Actions
Push this folder to a GitHub repository. The included workflow `.github/workflows/build-apk.yml` compiles `BootLaunchLite-android11.apk` with Android SDK 30 and attaches it directly to **Releases**.

## Install & Grant Permission on `sun50iw12p1` (Android 11)
```bash
adb install BootLaunchLite-android11.apk
```
If Android TV Settings hides the "Display over other apps" toggle on your box:
```bash
adb shell appops set tv.bootlaunch.lite SYSTEM_ALERT_WINDOW allow
```
