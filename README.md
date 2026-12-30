# ScrollCut for Android

**Scroll less. Live more.** — Android companion to the ScrollCut Chrome extension.

ScrollCut uses an on-device Android `AccessibilityService` (with **zero internet permission**) to block **Instagram Reels** and **YouTube Shorts** while still letting you optionally watch a single Reel shared by a friend in Instagram DMs.

## Features
- **Block Instagram Reels** — Automatically clicks Instagram's Home tab (or falls back to Back) when you open the Reels tab or full-screen Reels viewer, including Reels opened from Explore/Search.
- **Allow Shared Reels from DMs (optional)** — Tracks when you open a Reel from Instagram Direct so you can watch that single Reel while blocking swiping to the next Reel. Turn this toggle **Off** to block DM Reels too.
- **Block YouTube Shorts** — Blocks both the Shorts bottom-nav tab and the full-screen Shorts viewer (returning to Home or Back) while leaving Home/Search shelves and regular videos untouched.
- **On-device stats** — Counts blocked Reels/Shorts and stopped swipes locally.
- **View Inspector (Debug)** — Built-in log viewer to inspect Instagram and YouTube view IDs locally if an app update changes its layout. Logs screen transitions, periodic content snapshots, and marks off-screen preloaded nodes with `[hid]`.
- **Modular architecture** — Built around the `AppBlocker` interface so additional short-form video blockers can be added cleanly.

## Architecture
```
app/src/main/java/com/scrollcut/app/
├── blocker/
│   ├── AppBlocker.kt                  # Interface for per-app blockers (incl. clickHomeTab)
│   ├── BlockerAction.kt               # None / NavigateHome / GoBack
│   ├── BlockerContext.kt              # Settings, clock, and debug logger
│   ├── AccessibilityNodeHelpers.kt    # Safe bounded BFS traversal & debug summary
│   ├── InstagramReelsStateMachine.kt  # Pure testable DM-origin & scroll-block logic
│   ├── InstagramReelsBlocker.kt       # Multi-signal Instagram detector (visibility-filtered)
│   └── YouTubeShortsBlocker.kt        # Multi-signal YouTube Shorts detector + state machine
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

app/src/test/java/com/scrollcut/app/blocker/
├── InstagramReelsStateMachineTest.kt
└── YouTubeShortsStateMachineTest.kt
```

## How to Build & Run

### Option 1: Android Studio (Easiest)
1. Open this folder (`ScrollCut - Andrioid`) in [Android Studio](https://developer.android.com/studio).
2. Let Gradle sync (Gradle `8.11.1`, AGP `8.7.3`, Kotlin `2.0.21`, `compileSdk 35`, `minSdk 26`).
3. Connect your Android phone with **USB Debugging** enabled (or start an emulator) and press **Run (▶)**.

### Option 2: Command Line
Gradle `8.11.1` requires JDK 17 or 21 (JDK 25 is not supported by this Gradle version).
```bash
export JAVA_HOME="/Users/$USER/Library/Java/JavaVirtualMachines/jbr-21.0.13.1/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"

gradle testDebugUnitTest assembleDebug
```
The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Enabling on Your Phone (Android 13+)
When sideloading an APK outside Google Play, Android marks Accessibility access as a **Restricted setting**:
1. Open ScrollCut and tap **Enable ScrollCut Service** (or open Android **Settings → Accessibility**).
2. If ScrollCut is greyed out with *"Restricted setting"*:
   - Open ScrollCut's **App Info** page (Settings → Apps → ScrollCut, or tap the link inside the app).
   - Tap the **⋮** menu (top right) → **Allow restricted settings**.
3. Return to **Settings → Accessibility → ScrollCut Blocker** and turn it **On**.

## Troubleshooting App Layout Updates
Instagram and YouTube occasionally rename internal view IDs or preload off-screen tabs inside pagers (e.g., Instagram's `swipeable_tab_view_pager`). If Reels/Shorts stops being detected or a normal screen gets blocked:
1. Open ScrollCut and toggle **View Inspector (Debug)** **On**.
2. Open Instagram or YouTube and visit the affected screen for ~2 seconds.
3. Return to ScrollCut → **Open Logs** → **Copy** and check the reported `ev`, `screen`, `action`, and visible IDs (off-screen nodes are tagged `[hid]`).
4. Update the ID sets in `InstagramReelsBlocker.kt` or `YouTubeShortsBlocker.kt` (avoid adding IDs that appear preloaded on unrelated tabs).

## Adding Another App Blocker
1. Implement `AppBlocker` (including `clickHomeTab` if the app has a bottom-nav Home tab).
2. Register it in `blockers` inside `ScrollCutAccessibilityService.kt`.
3. Append its package name to `android:packageNames` in `res/xml/accessibility_service_config.xml`.
4. Add an enabled preference in `ScrollCutPreferences.kt`, expose it in `MainViewModel.kt`, and add a toggle row in `MainActivity.kt`.
