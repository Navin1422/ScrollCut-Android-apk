package com.scrollcut.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.scrollcut.app.blocker.AppBlocker
import com.scrollcut.app.blocker.BlockerAction
import com.scrollcut.app.blocker.BlockerContext
import com.scrollcut.app.blocker.InstagramReelsBlocker
import com.scrollcut.app.blocker.YouTubeShortsBlocker
import com.scrollcut.app.data.DebugLogStore
import com.scrollcut.app.data.ScrollCutPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AccessibilityService that dispatches accessibility events from supported apps
 * to registered [AppBlocker] implementations.
 *
 * v1 registers only [InstagramReelsBlocker]. To add YouTube Shorts later,
 * implement [AppBlocker] for `com.google.android.youtube`, register it in
 * [blockers], and add the package name to `accessibility_service_config.xml`.
 */
class ScrollCutAccessibilityService : AccessibilityService() {

    private lateinit var preferences: ScrollCutPreferences
    private val mainHandler = Handler(Looper.getMainLooper())

    private val blockers: Map<String, AppBlocker> = listOf<AppBlocker>(
        InstagramReelsBlocker(),
        YouTubeShortsBlocker()
    ).associateBy { it.targetPackage }

    private var activePackage: String? = null
    private var lastContentEventMs: Long = 0L
    private var lastToastMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        preferences = ScrollCutPreferences.getInstance(this)
        _isConnected.value = true
        DebugLogStore.log("SVC", "ScrollCut AccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return

        // Reset previous blocker's session when user leaves its app.
        if (pkg != activePackage) {
            activePackage?.let { prev -> blockers[prev]?.onAppLeft() }
            activePackage = pkg
        }

        val blocker = blockers[pkg] ?: return
        val settings = preferences.settings.value
        val now = SystemClock.elapsedRealtime()

        // Throttle noisy content-changed updates (e.g. video timer ticks),
        // but always process window changes and scroll events immediately.
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (now - lastContentEventMs < CONTENT_EVENT_THROTTLE_MS) return
            lastContentEventMs = now
        }

        val root = try {
            rootInActiveWindow
        } catch (_: RuntimeException) {
            null
        }

        val context = BlockerContext(
            settings = settings,
            nowMs = now,
            log = { tag, msg -> DebugLogStore.log(tag, msg) }
        )

        val action = blocker.onEvent(event, root, context)
        executeAction(blocker, action, root, settings.showBlockFeedback, now)
    }

    private fun executeAction(
        blocker: AppBlocker,
        action: BlockerAction,
        root: android.view.accessibility.AccessibilityNodeInfo?,
        showFeedback: Boolean,
        now: Long
    ) {
        when (action) {
            BlockerAction.None -> Unit

            is BlockerAction.NavigateHome -> {
                val clickedHome = blocker.clickHomeTab(root)
                if (!clickedHome) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
                preferences.incrementReelsBlocked()
                DebugLogStore.log(
                    "ACT",
                    "${action.reason} -> ${if (clickedHome) "clicked Home" else "GLOBAL_ACTION_BACK"}"
                )
                if (showFeedback) maybeShowToast(action.toastMessage, now)
            }

            is BlockerAction.GoBack -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                if (action.isScrollBlock) {
                    preferences.incrementScrollsBlocked()
                } else {
                    preferences.incrementReelsBlocked()
                }
                DebugLogStore.log("ACT", "${action.reason} -> GLOBAL_ACTION_BACK")
                if (showFeedback) maybeShowToast(action.toastMessage, now)
            }
        }
    }

    private fun maybeShowToast(message: String, now: Long) {
        if (now - lastToastMs < TOAST_COOLDOWN_MS) return
        lastToastMs = now
        mainHandler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {
        DebugLogStore.log("SVC", "ScrollCut AccessibilityService interrupted")
    }

    override fun onDestroy() {
        _isConnected.value = false
        activePackage?.let { prev -> blockers[prev]?.onAppLeft() }
        DebugLogStore.log("SVC", "ScrollCut AccessibilityService destroyed")
        super.onDestroy()
    }

    companion object {
        private const val CONTENT_EVENT_THROTTLE_MS = 140L
        private const val TOAST_COOLDOWN_MS = 1_800L

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
