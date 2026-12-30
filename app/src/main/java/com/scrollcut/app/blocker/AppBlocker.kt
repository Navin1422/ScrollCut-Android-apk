package com.scrollcut.app.blocker

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Contract for per-app short-form video blockers.
 * v1 implements [InstagramReelsBlocker]; future modules (e.g. YouTubeShortsBlocker)
 * can implement this interface and be registered in ScrollCutAccessibilityService.
 */
interface AppBlocker {
    val targetPackage: String
    val name: String

    fun onEvent(
        event: AccessibilityEvent,
        rootNode: AccessibilityNodeInfo?,
        context: BlockerContext
    ): BlockerAction

    /** Called when the foreground window moves to a different app. */
    fun onAppLeft()

    /** Attempts to tap the app's visible Home tab node when handling [BlockerAction.NavigateHome]. */
    fun clickHomeTab(rootNode: AccessibilityNodeInfo?): Boolean = false
}
