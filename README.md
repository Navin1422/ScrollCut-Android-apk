# ScrollCut for Android

**Scroll less. Live more.** — Android companion to the ScrollCut Chrome extension.

ScrollCut uses an on-device Android `AccessibilityService` (with **zero internet permission**) to block Instagram Reels while still letting you watch a single Reel shared by a friend in DMs.

## Features (v1)
- **Block Instagram Reels** — Automatically clicks Instagram's Home tab (or falls back to Back) when you open the Reels tab or full-screen Reels viewer.
- **Allow Shared Reels from DMs** — Tracks when you open a Reel from Instagram Direct so you can watch that single Reel, while blocking scrolling/swiping to the next Reel and returning you to the DM thread.
- **On-device stats** — Counts blocked Reels and stopped swipes locally.
- **View Inspector (Debug)** — Built-in log viewer to inspect Instagram's current view IDs if an Instagram update changes its layout.
- **Modular architecture** — Built around the `AppBlocker` interface so `YouTubeShortsBlocker` can be added cleanly later.

## Architecture
```
app/src/main/java/com/scrollcut/app/
├── blocker/
│   ├── AppBlocker.kt                  # Interface for per-app blockers
│   ├── BlockerAction.kt               # None / NavigateHome / GoBack
│   ├── BlockerContext.kt              # Settings, clock, and debug logger
│   ├── AccessibilityNodeHelpers.kt    # Safe bounded BFS tree traversal
│   ├── InstagramReelsStateMachine.kt  # Pure testable DM-origin & scroll-block logic
│   └── InstagramReelsBlocker.kt       # Multi-signal Instagram detector
├── data/
│   ├── ScrollCutPreferences.kt        # SharedPreferences + StateFlow store
│   └── DebugLogStore.kt               # In-memory ring buffer for Inspector logs
├── service/
│   └── ScrollCutAccessibilityService.kt
└── ui/
    ├── MainActivity.kt                # Jetpack Compose dashboard
    ├── MainViewModel.kt
    ├── theme/Theme.kt                 # ScrollCut dark palette
    └── components/                    # PermissionBanner, SettingRow, DebugInspectorSheet
```

## How to Build & Run

This machine does not have Android Studio / Android SDK installed yet. You have two options:

### Option 1: Android Studio (Easiest)
1. Install [Android Studio](https://developer.android.com/studio).
2. Open this folder (`ScrollCut - Andrioid`).
3. Let Gradle sync (it uses Gradle `8.11.1`, AGP `8.7.3`, Kotlin `2.0.21`, `compileSdk 35`, `minSdk 26`).
4. Connect your Android phone with **USB Debugging** enabled (or start an emulator) and press **Run**.

### Option 2: Command Line (Homebrew)
```bash
brew install openjdk@17 gradle
brew install --cask android-commandlinetools

export ANDROID_HOME="$HOME/Library/Android/sdk"
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"

# Generate the Gradle wrapper once, then build & run tests:
gradle wrapper --gradle-version 8.11.1
./gradlew testDebugUnitTest assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Enabling on Your Phone (Android 13+)
When sideloading an APK outside Google Play, Android marks Accessibility access as a **Restricted setting**:
1. Open ScrollCut and tap **Enable ScrollCut Service** (or open Android **Settings → Accessibility**).
2. If ScrollCut is greyed out with *"Restricted setting"*:
   - Open ScrollCut's **App Info** page (Settings → Apps → ScrollCut, or tap the link inside the app).
   - Tap the **⋮** menu (top right) → **Allow restricted settings**.
3. Return to **Settings → Accessibility → ScrollCut Reels Blocker** and turn it **On**.

## Troubleshooting Instagram Layout Updates
Instagram occasionally renames internal view IDs. If Reels stops being detected or DM shared Reels get blocked:
1. Open ScrollCut and toggle **View Inspector (Debug)** **On**.
2. Open Instagram and visit **Home**, **Direct Messages**, the **Reels tab**, and a **shared Reel**.
3. Return to ScrollCut → **Open Logs** → **Copy** and check the reported `screen`, `mode`, and view IDs.
4. Update the ID sets in `InstagramReelsBlocker.kt`.

## Adding YouTube Shorts Later
1. Create `YouTubeShortsBlocker : AppBlocker` with `targetPackage = "com.google.android.youtube"`.
2. Register it in `blockers` inside `ScrollCutAccessibilityService.kt`.
3. Append `,com.google.android.youtube` to `android:packageNames` in `res/xml/accessibility_service_config.xml`.
4. Add a `youtubeEnabled` preference and enable the row in `MainActivity.kt`.
