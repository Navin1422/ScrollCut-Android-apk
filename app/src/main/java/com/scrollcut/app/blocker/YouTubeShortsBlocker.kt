package com.scrollcut.app.blocker

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Coarse screen classification for YouTube.
 */
enum class YouTubeScreen {
    OTHER,
    HOME_FEED,
    SHORTS_TAB,
    SHORTS_VIEWER
}

data class YouTubeSnapshot(
    val timestampMs: Long,
    val screen: YouTubeScreen
)

/**
 * Pure, framework-free state machine that throttles YouTube Shorts blocking actions.
 */
class YouTubeShortsStateMachine {
    private var lastActionAtMs: Long = -1L

    fun onSnapshot(snapshot: YouTubeSnapshot, enabled: Boolean): BlockerAction {
        if (!enabled) {
            reset()
            return BlockerAction.None
        }

        return when (snapshot.screen) {
            YouTubeScreen.SHORTS_TAB -> maybeBlock(snapshot.timestampMs, "YouTube Shorts tab opened")
            YouTubeScreen.SHORTS_VIEWER -> maybeBlock(snapshot.timestampMs, "YouTube Shorts viewer opened")
            YouTubeScreen.HOME_FEED,
            YouTubeScreen.OTHER -> BlockerAction.None
        }
    }

    fun reset() {
        lastActionAtMs = -1L
    }

    private fun maybeBlock(now: Long, reason: String): BlockerAction {
        if (lastActionAtMs >= 0 && (now - lastActionAtMs) < ACTION_COOLDOWN_MS) {
            return BlockerAction.None
        }
        lastActionAtMs = now
        return BlockerAction.NavigateHome(
            reason = reason,
            toastMessage = "Shorts blocked by ScrollCut"
        )
    }

    companion object {
        const val ACTION_COOLDOWN_MS = 950L
    }
}

/**
 * Multi-signal YouTube Shorts detector.
 *
 * Combines known YouTube Shorts player/overlay resource IDs, bottom-nav (`pivot_bar`)
 * Shorts tab selection, and activity/fragment class hints while avoiding false positives
 * on Home/Search Shorts shelves or regular video playback.
 */
class YouTubeShortsBlocker(
    private val stateMachine: YouTubeShortsStateMachine = YouTubeShortsStateMachine()
) : AppBlocker {

    override val targetPackage: String = YOUTUBE_PACKAGE
    override val name: String = "YouTube Shorts"

    private var lastDebugLogMs: Long = 0L
    private var lastDebugScreen: YouTubeScreen? = null

    override fun onEvent(
        event: AccessibilityEvent,
        rootNode: AccessibilityNodeInfo?,
        context: BlockerContext
    ): BlockerAction {
        val scan = scanHierarchy(rootNode)
        var viewerViaFallback = false
        val effectiveScan = if (!scan.hasShortsViewer && !scan.hasShortsTabSelected &&
            findVisibleShortsViewerById(rootNode)
        ) {
            viewerViaFallback = true
            scan.copy(hasShortsViewer = true)
        } else {
            scan
        }

        val eventClassName = event.className?.toString().orEmpty()
        val screen = classifyYouTubeScreen(effectiveScan, eventClassName)
        val action = stateMachine.onSnapshot(
            snapshot = YouTubeSnapshot(timestampMs = context.nowMs, screen = screen),
            enabled = context.settings.youtubeEnabled
        )

        if (context.settings.debugInspectorEnabled) {
            val isImportant = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                action !is BlockerAction.None ||
                screen != lastDebugScreen
            val periodicElapsed = (context.nowMs - lastDebugLogMs) >= DEBUG_PERIODIC_LOG_MS
            if (isImportant || periodicElapsed) {
                lastDebugLogMs = context.nowMs
                lastDebugScreen = screen
                val evTag = when (event.eventType) {
                    AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WIN"
                    AccessibilityEvent.TYPE_VIEW_SCROLLED -> "SCR"
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> "CHG"
                    else -> "EVT${event.eventType}"
                }
                val summary = AccessibilityNodeHelpers.collectDebugSummary(rootNode)
                context.log(
                    "YT",
                    "ev=$evTag screen=$screen cls=${eventClassName.substringAfterLast('.')} " +
                        "homeSel=${effectiveScan.hasHomeTabSelected} " +
                        "shortsSel=${effectiveScan.hasShortsTabSelected} " +
                        "viewer=${effectiveScan.hasShortsViewer} " +
                        "fb=$viewerViaFallback " +
                        "action=${action::class.simpleName} | $summary"
                )
            }
        }

        return action
    }

    override fun onAppLeft() {
        lastDebugScreen = null
        stateMachine.reset()
    }

    /** Attempts to tap YouTube's visible Home tab inside `pivot_bar`. */
    override fun clickHomeTab(rootNode: AccessibilityNodeInfo?): Boolean {
        var homeNode: AccessibilityNodeInfo? = null
        AccessibilityNodeHelpers.traverse(rootNode) { node, shortId ->
            if (!node.isVisibleToUser) return@traverse false
            val label = (node.contentDescription ?: node.text)?.toString()?.trim()
            val isHomeLabel = label != null && label.equals("Home", ignoreCase = true)
            val isHomeId = shortId == "pivot_home" || shortId == "bottom_bar_home"
            if ((isHomeId || isHomeLabel) &&
                !isNodeOrParentSelected(node) &&
                isInsideBottomBar(node)
            ) {
                homeNode = node
                return@traverse true
            }
            false
        }
        return AccessibilityNodeHelpers.clickSelfOrAncestor(homeNode)
    }

    private fun scanHierarchy(root: AccessibilityNodeInfo?): YouTubeHierarchyScan {
        var hasShortsViewer = false
        var hasShortsTabSelected = false
        var hasHomeTabSelected = false

        AccessibilityNodeHelpers.traverse(root) { node, shortId ->
            if (!node.isVisibleToUser) return@traverse false

            if (shortId != null) {
                if (shortId in SHORTS_VIEWER_IDS) {
                    hasShortsViewer = true
                }
                if (shortId in SHORTS_TAB_IDS && isNodeOrParentSelected(node)) {
                    hasShortsTabSelected = true
                }
                if (shortId in HOME_TAB_IDS && isNodeOrParentSelected(node)) {
                    hasHomeTabSelected = true
                }
            }

            // Bottom-nav label fallback (scoped to pivot_bar/bottom_bar so Search chips
            // and channel "Shorts" tabs never trigger false positives).
            val label = (node.contentDescription ?: node.text)?.toString()?.trim()
            if (label != null && isNodeOrParentSelected(node) && isInsideBottomBar(node)) {
                if (label.equals("Shorts", ignoreCase = true)) {
                    hasShortsTabSelected = true
                } else if (label.equals("Home", ignoreCase = true)) {
                    hasHomeTabSelected = true
                }
            }

            false
        }

        return YouTubeHierarchyScan(
            hasShortsViewer = hasShortsViewer,
            hasShortsTabSelected = hasShortsTabSelected,
            hasHomeTabSelected = hasHomeTabSelected
        )
    }

    /**
     * Native view-ID lookup fallback for cases where the bounded BFS misses a
     * full-screen Shorts viewer node buried beneath a large attached Home feed tree.
     */
    private fun findVisibleShortsViewerById(root: AccessibilityNodeInfo?): Boolean {
        root ?: return false
        for (shortId in SHORTS_DIRECT_LOOKUP_IDS) {
            val matches = try {
                root.findAccessibilityNodeInfosByViewId("$YOUTUBE_PACKAGE:id/$shortId")
            } catch (_: RuntimeException) {
                continue
            }
            if (matches != null && matches.any { it.isVisibleToUser }) {
                return true
            }
        }
        return false
    }

    private fun isNodeOrParentSelected(node: AccessibilityNodeInfo): Boolean {
        if (node.isSelected) return true
        return node.parent?.isSelected == true
    }

    private fun isInsideBottomBar(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 6) {
            val id = AccessibilityNodeHelpers.shortViewId(current)
            if (id != null && id in BOTTOM_BAR_IDS) {
                return true
            }
            current = current.parent
            hops++
        }
        return false
    }

    companion object {
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val DEBUG_PERIODIC_LOG_MS = 1_200L

        private val BOTTOM_BAR_IDS = setOf(
            "pivot_bar",
            "bottom_bar",
            "navigation_bar"
        )

        private val SHORTS_TAB_IDS = setOf(
            "pivot_shorts",
            "bottom_bar_shorts"
        )

        private val HOME_TAB_IDS = setOf(
            "pivot_home",
            "bottom_bar_home"
        )

        // Full-screen Shorts player/overlay IDs only (avoid shelf/thumbnail IDs
        // such as shorts_shelf or reel_item so Home/Search browsing stays normal).
        private val SHORTS_VIEWER_IDS = setOf(
            "reel_player_page_container",
            "reel_player_container",
            "reel_recycler",
            "reel_watch_fragment_root",
            "reel_watch_fragment_in_pager",
            "reel_watch_root",
            "reel_watch_player",
            "reel_player_overlay_root",
            "reel_player_overlay_container",
            "reel_player_header",
            "reel_player_info_panel",
            "reel_multi_format_link",
            "reel_player_underlay",
            "reel_progress_bar",
            "reel_action_bar",
            "reel_dyn_remix_button",
            "shorts_player_view_container",
            "shorts_container"
        )

        private val SHORTS_DIRECT_LOOKUP_IDS = listOf(
            "reel_player_page_container",
            "reel_recycler",
            "reel_watch_fragment_root",
            "reel_watch_fragment_in_pager",
            "reel_watch_player",
            "reel_player_overlay_root",
            "reel_player_overlay_container",
            "shorts_player_view_container"
        )
    }
}

internal data class YouTubeHierarchyScan(
    val hasShortsViewer: Boolean = false,
    val hasShortsTabSelected: Boolean = false,
    val hasHomeTabSelected: Boolean = false
)

internal fun classifyYouTubeScreen(
    scan: YouTubeHierarchyScan,
    eventClassName: String = ""
): YouTubeScreen {
    if (scan.hasShortsTabSelected) {
        return YouTubeScreen.SHORTS_TAB
    }

    // Do not suppress a visible full-screen Shorts viewer when Home remains
    // selected in pivot_bar (e.g. when a Short is opened from the Home feed shelf).
    if (scan.hasShortsViewer) {
        return YouTubeScreen.SHORTS_VIEWER
    }

    if (eventClassName.contains("ReelWatch", ignoreCase = true) ||
        eventClassName.contains("ShortsActivity", ignoreCase = true)
    ) {
        return YouTubeScreen.SHORTS_VIEWER
    }

    if (scan.hasHomeTabSelected) {
        return YouTubeScreen.HOME_FEED
    }

    return YouTubeScreen.OTHER
}
