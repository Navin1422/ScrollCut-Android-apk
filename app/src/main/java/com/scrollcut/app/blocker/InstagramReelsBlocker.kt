package com.scrollcut.app.blocker

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Multi-signal Instagram Reels detector.
 *
 * Combines known Instagram resource IDs with accessibility metadata (selected tab
 * content descriptions, composer placeholders, and ViewPager scroll events) so
 * blocking stays resilient across Instagram updates.
 */
class InstagramReelsBlocker(
    private val stateMachine: InstagramReelsStateMachine = InstagramReelsStateMachine()
) : AppBlocker {

    override val targetPackage: String = INSTAGRAM_PACKAGE
    override val name: String = "Instagram Reels"

    private var lastDebugLogMs: Long = 0L
    private var lastDebugScreen: InstagramScreen? = null

    override fun onEvent(
        event: AccessibilityEvent,
        rootNode: AccessibilityNodeInfo?,
        context: BlockerContext
    ): BlockerAction {
        val config = InstagramBlockerConfig(
            enabled = context.settings.instagramEnabled,
            allowSharedReels = context.settings.allowSharedReels
        )

        val scan = scanHierarchy(rootNode)
        val isReelsScroll = isReelsPagerScrollEvent(event, scan)
        val pagerIndex = extractPagerIndex(event, scan)

        val screen = classifyScreen(scan, event)
        val snapshot = InstagramSnapshot(
            timestampMs = context.nowMs,
            screen = screen,
            isReelsPagerScroll = isReelsScroll,
            pagerIndex = pagerIndex,
            contentFingerprint = scan.reelFingerprint
        )

        val action = stateMachine.onSnapshot(snapshot, config)

        if (context.settings.debugInspectorEnabled) {
            val isImportant = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                isReelsScroll ||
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
                    "IG",
                    "ev=$evTag screen=$screen mode=${stateMachine.mode} scroll=$isReelsScroll idx=$pagerIndex action=${action::class.simpleName} | $summary"
                )
            }
        }

        return action
    }

    override fun onAppLeft() {
        lastDebugScreen = null
        stateMachine.reset()
    }

    /** Attempts to tap Instagram's visible bottom-nav Home tab node. */
    override fun clickHomeTab(rootNode: AccessibilityNodeInfo?): Boolean {
        var homeNode: AccessibilityNodeInfo? = null
        AccessibilityNodeHelpers.traverse(rootNode) { node, shortId ->
            if (!node.isVisibleToUser) return@traverse false
            val desc = node.contentDescription?.toString()?.trim()
            val matchesId = shortId == "feed_tab"
            val matchesDesc = desc != null && desc.equals("Home", ignoreCase = true) && !node.isSelected
            if (matchesId || matchesDesc) {
                homeNode = node
                return@traverse true
            }
            false
        }
        return AccessibilityNodeHelpers.clickSelfOrAncestor(homeNode)
    }

    private data class HierarchyScan(
        var hasClipsViewer: Boolean = false,
        var hasClipsTabSelected: Boolean = false,
        var hasFeedTabSelected: Boolean = false,
        var hasBottomNav: Boolean = false,
        var hasDirectIndicator: Boolean = false,
        var hasBottomSheetOverlay: Boolean = false,
        var hasClipsPagerNode: Boolean = false,
        var reelFingerprint: String? = null
    )

    private fun scanHierarchy(root: AccessibilityNodeInfo?): HierarchyScan {
        val scan = HierarchyScan()
        val fingerprintParts = mutableListOf<String>()

        AccessibilityNodeHelpers.traverse(root) { node, shortId ->
            // Ignore preloaded off-screen pages inside Instagram's swipeable_tab_view_pager.
            if (!node.isVisibleToUser) return@traverse false

            if (shortId != null) {
                if (shortId in CLIPS_VIEWER_IDS) {
                    scan.hasClipsViewer = true
                }
                if (shortId in CLIPS_PAGER_IDS) {
                    scan.hasClipsPagerNode = true
                    scan.hasClipsViewer = true
                }
                if (shortId == "clips_tab") {
                    scan.hasBottomNav = true
                    if (node.isSelected) {
                        scan.hasClipsTabSelected = true
                    }
                }
                if (shortId == "feed_tab") {
                    scan.hasBottomNav = true
                    if (node.isSelected) {
                        scan.hasFeedTabSelected = true
                    }
                }
                if (shortId in DIRECT_IDS) {
                    scan.hasDirectIndicator = true
                }
                if (shortId in OVERLAY_SHEET_IDS) {
                    scan.hasBottomSheetOverlay = true
                }
                if (shortId in REEL_FINGERPRINT_IDS && fingerprintParts.size < 2) {
                    val sample = (node.text ?: node.contentDescription)?.toString()?.trim()
                    if (!sample.isNullOrEmpty()) {
                        fingerprintParts.add(sample.take(40))
                    }
                }
            }

            // Accessibility description fallbacks for obfuscated or renamed IDs.
            val desc = node.contentDescription?.toString()?.trim()
            if (desc != null) {
                if (desc.equals("Reels", ignoreCase = true) && node.isSelected) {
                    scan.hasClipsTabSelected = true
                    scan.hasBottomNav = true
                } else if (desc.equals("Home", ignoreCase = true) && node.isSelected) {
                    scan.hasFeedTabSelected = true
                    scan.hasBottomNav = true
                }
            }

            // Composer hint fallback inside a Direct thread.
            val hint = node.hintText?.toString()?.trim()
            if (hint != null && hint.startsWith("Message", ignoreCase = true) &&
                node.className?.contains("EditText") == true
            ) {
                scan.hasDirectIndicator = true
            }

            false
        }

        if (fingerprintParts.isNotEmpty()) {
            scan.reelFingerprint = fingerprintParts.joinToString("|")
        }

        return scan
    }

    private fun classifyScreen(scan: HierarchyScan, event: AccessibilityEvent): InstagramScreen {
        // Explicit Reels tab always takes highest priority so users can't bypass it via DMs.
        if (scan.hasClipsTabSelected) {
            return InstagramScreen.REELS_TAB
        }

        // Comments/share bottom sheets opened on top of a Reel or DM.
        if (scan.hasBottomSheetOverlay && scan.hasClipsViewer) {
            return InstagramScreen.OVERLAY_SHEET
        }

        // Full-screen Reels viewer (e.g. opened from DM, Explore, profile, or link).
        if (scan.hasClipsViewer && !scan.hasFeedTabSelected) {
            return InstagramScreen.REELS_VIEWER
        }

        // Direct Messages inbox or thread.
        if (scan.hasDirectIndicator) {
            return InstagramScreen.DIRECT_MESSAGES
        }

        // Regular Home feed (even if an inline Reel preview card is visible).
        if (scan.hasFeedTabSelected) {
            return InstagramScreen.HOME_FEED
        }

        // Window class hint fallback for Direct activity/fragment transitions.
        val cls = event.className?.toString().orEmpty()
        if (cls.contains("Direct", ignoreCase = true) || cls.contains("Thread", ignoreCase = true)) {
            return InstagramScreen.DIRECT_MESSAGES
        }

        return InstagramScreen.OTHER
    }

    private fun isReelsPagerScrollEvent(event: AccessibilityEvent, scan: HierarchyScan): Boolean {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return false
        if (!scan.hasClipsViewer && !scan.hasClipsPagerNode) return false

        val className = event.className?.toString().orEmpty()
        val isPagerClass = className.contains("ViewPager", ignoreCase = true) ||
            className.contains("ClipsViewer", ignoreCase = true) ||
            className.contains("ReelsPager", ignoreCase = true)

        val sourceId = try {
            AccessibilityNodeHelpers.shortViewId(event.source)
        } catch (_: SecurityException) {
            null
        }
        val isPagerId = sourceId != null && sourceId in CLIPS_PAGER_IDS

        // Ignore comment list RecyclerViews or horizontal carousels.
        if (sourceId != null && (
                sourceId.contains("comment", ignoreCase = true) ||
                    sourceId.contains("share", ignoreCase = true) ||
                    sourceId.contains("sheet", ignoreCase = true)
                )
        ) {
            return false
        }

        // Fallback: vertical page jump with small item count (typical ViewPager2 adapter).
        val looksLikeSingleItemJump = event.fromIndex >= 0 &&
            event.toIndex >= 0 &&
            event.itemCount > 1 &&
            kotlin.math.abs(event.toIndex - event.fromIndex) <= 1 &&
            className.contains("RecyclerView", ignoreCase = true) &&
            !scan.hasBottomSheetOverlay &&
            scan.hasClipsPagerNode

        return isPagerClass || isPagerId || looksLikeSingleItemJump
    }

    private fun extractPagerIndex(event: AccessibilityEvent, scan: HierarchyScan): Int? {
        if (!scan.hasClipsViewer && !scan.hasClipsPagerNode) return null
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED && event.fromIndex >= 0) {
            val className = event.className?.toString().orEmpty()
            val isPagerLike = className.contains("ViewPager", ignoreCase = true) ||
                className.contains("Clips", ignoreCase = true) ||
                event.itemCount > 0
            if (isPagerLike) {
                return event.fromIndex
            }
        }
        return null
    }

    companion object {
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        private const val DEBUG_PERIODIC_LOG_MS = 1_200L

        private val CLIPS_PAGER_IDS = setOf(
            "clips_viewer_view_pager",
            "clips_viewer_pager",
            "clips_swipe_refresh_layout",
            "clips_swipe_refresh_container",
            "reels_viewer_view_pager"
        )

        // Note: Do NOT add root_clips_layout, clips_linear_layout_container, or
        // clips_footer_mask_container here — Instagram preloads those inside
        // swipeable_tab_view_pager even on the Explore/Search tab.
        private val CLIPS_VIEWER_IDS = setOf(
            "clips_viewer_root",
            "clips_viewer_container",
            "clips_viewer_debug_container",
            "clips_viewer_fragment_container",
            "clips_viewer_action_bar",
            "clips_viewer_action_bar_title",
            "clips_viewer_action_bar_title_container",
            "clips_video_container",
            "clips_viewer_video_layout",
            "clips_media_info_container",
            "clips_media_component",
            "clips_ufi_component",
            "clips_tab_container"
        )

        private val DIRECT_IDS = setOf(
            "direct_thread_list_container",
            "direct_inbox_recycler_view",
            "direct_inbox_fragment_container",
            "thread_fragment_container",
            "row_thread_composer_edittext",
            "direct_thread_header",
            "message_list",
            "direct_message_list_container",
            "direct_thread_content_view"
        )

        private val OVERLAY_SHEET_IDS = setOf(
            "bottom_sheet_container",
            "layout_comment_thread_edittext",
            "comment_composer_edit_text",
            "direct_share_sheet_grid_view_pager",
            "share_sheet_recycler_view"
        )

        private val REEL_FINGERPRINT_IDS = setOf(
            "clips_author_username",
            "clips_caption_text",
            "clips_media_info_caption",
            "clips_video_title"
        )
    }
}
