# Android 20-20-20 Eye Timer

This package contains:
- `AndroidApp/`: native Android Studio project source for the background timer.
- `MobileBrowserPWA/`: installable browser-based timer that works offline after first load.

## Native Android app (recommended)
This is Android Studio source, not a prebuilt APK. Build an APK:
1. Install Android Studio (current stable) on a computer.
2. Open the `AndroidApp` folder in Android Studio.
3. Let Gradle sync and install the Android SDK Platform 35 if prompted.
4. Choose Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Install the generated APK on your Android phone.

First-time setup on the phone:
1. Open the app once and allow notifications.
2. Enable "Start automatically after phone restart".
3. Tap "Start background timer".
4. For reliable background operation, open Android Settings > Apps > Eye Timer > Battery and choose Unrestricted / Don't optimize if your phone offers it.
5. Some brands (Xiaomi, Oppo, Vivo, Realme, OnePlus, etc.) have a separate Auto-start permission; enable it if available.

The timer starts after reboot only after it has been started once and Android permits the boot receiver. Android may restrict background startup on some manufacturers; if it does, open the app after reboot.

## Screen lock
The optional "Lock phone during the 20-second break" setting is OFF by default. When enabled, the app locks the phone at break start, keeps the CPU awake for the 20-second interval, wakes the display at the end, and automatically starts the next 20-minute focus cycle. Android still requires the user to unlock the secure lock screen. To use it, tap "Enable screen-lock permission" and approve Android's Device Administrator prompt. You can revoke it later in Android Settings > Security > Device admin apps.

## Browser PWA
Serve `MobileBrowserPWA` from localhost or an HTTPS static host, then open it in Chrome and choose Install app / Add to Home screen. It is offline-capable after first load. Browser timers are not reliable after Chrome is closed or the phone aggressively suspends it; use the native app for true background timing.

## Notes and limitations
- The native service keeps an ongoing notification while active.
- Media pause is best-effort; Android media sessions vary by app and manufacturer.
- Lo-fi ambience is generated locally as soft tones, no audio downloads or network.
- This project does not use cloud APIs.
- Android versions and manufacturer battery policies differ. Test the timer while awake before relying on automatic start.
- The native app currently uses a foreground service; Android may show a persistent notification by design.


## Automatic break cycle update
The native Android service repeats automatically: 20 minutes focus, then a 20-second locked-screen break, then display wake and a fresh 20-minute cycle. Screen wake behavior can vary by Android version and manufacturer power policies. The secure lock screen is not bypassed; unlock the phone normally after it wakes.


## Build the APK with GitHub Actions (no Android Studio needed)
1. Create a GitHub account and a new repository.
2. Extract this ZIP on your PC.
3. Open the extracted `2020_Eye_Timer_Android` folder. Upload its contents (including the hidden `.github` folder) to the repository's `main` branch. The `.github/workflows/build-apk.yml` file must be at the repository root under `.github/workflows/`.
4. On GitHub, open the repository's **Actions** tab.
5. If prompted, allow GitHub Actions for the repository. Select **Build Android APK** and click **Run workflow**. A push to `main` or `master` also starts a build automatically.
6. When the run finishes successfully, open that run, scroll to **Artifacts**, and download `20-20-20-eye-timer-apk`.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Transfer it to your Android phone and install it. Android may ask you to allow installation from the app you used to open the APK.

The workflow builds the native `AndroidApp` project using Java 17 and Gradle 8.9. GitHub Actions stores the APK artifact for 14 days. The APK is unsigned debug output, suitable for personal testing; it is not a Play Store release build.
