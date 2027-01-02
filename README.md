# ScrollCut for Android

**Scroll less. Live more.**

ScrollCut is a privacy-first Android app that stops endless short-form video scrolling — automatically bouncing you out of **Instagram Reels** and **YouTube Shorts** while keeping the rest of both apps fully usable.

It runs **100% on-device with zero internet permission**: nothing you view or tap ever leaves your phone.

> Companion app to the ScrollCut Chrome extension.

---

## Why ScrollCut?

Most app blockers lock down all of Instagram or YouTube. ScrollCut takes a surgical approach:

- **Keep the good parts** — Still check DMs, follow friends, search, watch full-length YouTube videos, and browse your Home feed.
- **Cut the rabbit holes** — The moment you tap into **Reels** or **Shorts**, ScrollCut smoothly returns you to Home.
- **Watch a Reel a friend sends you (optional)** — With **Allow Shared Reels** turned on, you can watch that *single* Reel opened from Instagram Direct, and ScrollCut blocks swiping to the next one. Turn it off to block DM Reels too.
- **Zero tracking, zero servers, zero accounts** — No `INTERNET` permission in the Android manifest. Everything is processed locally on the phone.

---

## What It Includes

| Feature | What it does |
| --- | --- |
| **Instagram Reels Blocker** | Returns you to Home whenever you open the Reels tab or full-screen Reels feed (including Reels opened from Explore or Search). |
| **Allow Shared Reels (Optional)** | Lets you watch a single Reel sent in Instagram DMs while stopping you from swiping to another. |
| **YouTube Shorts Blocker** | Blocks both the Shorts bottom-nav tab and the full-screen Shorts viewer while leaving Home, Search, and regular videos untouched. |
| **On-Device Stats** | Tracks how many Reels/Shorts were blocked and how many next-reel swipes were stopped locally (resettable anytime). |
| **Monochrome Liquid Glass UI** | High-contrast black & white design with a floating **Home / Controls** dock, live status mini-player (quick pause/resume), and a full-screen **Now Protecting** control sheet. |
| **Optional Block Feedback** | Shows a brief toast notification whenever a Reel, Short, or swipe is blocked. |
| **Built-in View Inspector** | Optional local log viewer (with search, copy, and clear) to diagnose layout changes if Instagram or YouTube updates its UI. |

---

## Getting Started (For Testing)

### Requirements
- Android **8.0 (Oreo)** or newer (`minSdk 26`, built for Android 15 / `targetSdk 35`)
- Instagram and/or YouTube installed

### 1. Install the App
Install the prebuilt debug APK (`app/build/outputs/apk/debug/app-debug.apk`) on your phone directly, or via USB-C:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.scrollcut.app/.ui.MainActivity
```

### 2. Enable Accessibility Access
ScrollCut uses Android's Accessibility Service to detect when Reels or Shorts opens.

1. Open **ScrollCut** and tap **Enable ScrollCut Service** (or go to **Settings → Accessibility**).
2. **On Android 13+ (sideloaded APKs):** If ScrollCut is greyed out with *"Restricted setting"*:
   - Open **Settings → Apps → ScrollCut** (or tap **Open App Info** inside ScrollCut's setup card).
   - Tap the **⋮** menu (top right) → **Allow restricted settings**.
3. Return to **Settings → Accessibility → ScrollCut Blocker** and turn it **On**.

### 3. Using the App
- **Home** — Toggle **Instagram** and **YouTube** blockers directly from the featured cards, see your blocked counts at a glance, and check your DM/toast/privacy status.
- **Controls** — Fine-tune every toggle (`Block Instagram Reels`, `Allow Shared Reels`, `Block YouTube Shorts`, `Block Feedback Toast`, `View Inspector`), open Android system settings, or reset stats.
- **Floating Mini-Player** — Quickly pause or resume protection from any tab, or tap it to open the full-screen **Now Protecting** sheet.
- **Search / Inspector Button** — Open the local log inspector to filter, copy, or clear diagnostic events.

---

## Privacy & Security

- **No network access** — The app does not request `android.permission.INTERNET`.
- **No cloud, analytics, or ads** — Counts and preferences are stored only in local `SharedPreferences`.
- **Minimal scope** — The Accessibility Service listens only to Instagram and YouTube (configured in `res/xml/accessibility_service_config.xml`).
- **Backups disabled** — `android:allowBackup="false"` keeps app state strictly on the device.

---

## For Developers

### Project Structure
```text
app/src/main/java/com/scrollcut/app/
├── blocker/
│   ├── AppBlocker.kt                  # Per-app blocker interface (incl. clickHomeTab)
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
    ├── MainActivity.kt                # Home & Controls tabs + dock coordination
    ├── MainViewModel.kt
    ├── theme/Theme.kt                 # Monochrome OLED black & white Liquid Glass tokens
    └── components/
        ├── LiquidGlass.kt             # Glass surfaces, switches, artwork & indicators
        ├── FloatingDock.kt            # Mini-player + floating tab capsule + search circle
        ├── NowProtectingSheet.kt      # Full-screen protection control sheet
        ├── StatusBanner.kt            # Setup hero card + Android 13+ guide
        ├── SettingRow.kt              # Inset grouped list rows & section headers
        └── DebugInspectorSheet.kt     # Searchable local View Inspector modal

app/src/test/java/com/scrollcut/app/blocker/
├── InstagramReelsStateMachineTest.kt
└── YouTubeShortsStateMachineTest.kt
```

### Build & Run Tests
**Android Studio:** Open this folder, let Gradle sync (`Gradle 8.11.1`, `AGP 8.7.3`, `Kotlin 2.0.21`, `compileSdk 35`, `minSdk 26`), and press **Run**.

**Command Line** *(requires JDK 17 or 21)*:
```bash
export JAVA_HOME="/path/to/jbr-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

gradle testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Handling Instagram / YouTube Layout Updates
If an app update breaks detection or causes a false positive:
1. Open the **Inspector** (floating search button) and turn **Capture View IDs** **On**.
2. Visit the affected screen in Instagram or YouTube for ~2 seconds.
3. Return to **Inspector**, filter or **Copy** the logs, and review `ev`, `screen`, `action`, and visible IDs (preloaded off-screen nodes are tagged `[hid]`).
4. Update the view ID sets in `InstagramReelsBlocker.kt` or `YouTubeShortsBlocker.kt`.

### Adding a New App Blocker
1. Implement `AppBlocker` (including `clickHomeTab` if the app uses a bottom-nav Home tab).
2. Register it inside `blockers` in `ScrollCutAccessibilityService.kt`.
3. Add its package name to `android:packageNames` in `res/xml/accessibility_service_config.xml`.
4. Add a preference in `ScrollCutPreferences.kt`, expose it in `MainViewModel.kt`, and wire it into `MainActivity.kt`.

---

## Tech Stack
- **Language:** Kotlin `2.0.21`
- **UI:** Jetpack Compose + Material 3 (custom monochrome Liquid Glass components)
- **Architecture:** MVVM (`StateFlow` + `SharedPreferences`), modular `AppBlocker` interface
- **Testing:** JUnit 4 unit tests for state machines
- **Current Version:** `0.1.0`
