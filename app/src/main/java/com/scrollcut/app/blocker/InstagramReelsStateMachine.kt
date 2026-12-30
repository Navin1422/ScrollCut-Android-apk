package com.scrollcut.app.blocker

/**
 * Coarse screen classification for Instagram.
 */
enum class InstagramScreen {
    OTHER,
    HOME_FEED,
    DIRECT_MESSAGES,
    REELS_TAB,
    REELS_VIEWER,
    OVERLAY_SHEET
}

data class InstagramSnapshot(
    val timestampMs: Long,
    val screen: InstagramScreen,
    val isReelsPagerScroll: Boolean = false,
    val pagerIndex: Int? = null,
    val contentFingerprint: String? = null
)

data class InstagramBlockerConfig(
    val enabled: Boolean,
    val allowSharedReels: Boolean
)

/**
 * Pure, framework-free state machine that decides when to block Instagram Reels.
 *
 * Rules:
 * 1. Opening the Reels tab ALWAYS navigates back to Home (even right after leaving DMs).
 * 2. Opening a full-screen Reels viewer:
 *    - If allowSharedReels is OFF -> navigate back to Home.
 *    - If allowSharedReels is ON and user came from Direct Messages within [DM_ORIGIN_WINDOW_MS]
 *      -> allow watching THAT single Reel, but block scrolling to the next Reel by going back
 *      to the DM thread.
 *    - Otherwise (e.g. from Explore, profile grid, or Home feed Reel) -> navigate back to Home.
 * 3. Opening a comments/share overlay on top of an allowed shared Reel preserves the session.
 * 4. Actions are throttled by [ACTION_COOLDOWN_MS] so back/home never double-fires.
 */
class InstagramReelsStateMachine {

    enum class Mode {
        IDLE,
        IN_DIRECT_MESSAGES,
        ALLOWED_SINGLE_REEL
    }

    var mode: Mode = Mode.IDLE
        private set

    private var lastDmTimestampMs: Long = -1L
    private var allowedEnteredAtMs: Long = -1L
    private var initialPagerIndex: Int? = null
    private var initialFingerprint: String? = null
    private var lastActionAtMs: Long = -1L

    fun onSnapshot(
        snapshot: InstagramSnapshot,
        config: InstagramBlockerConfig
    ): BlockerAction {
        if (!config.enabled) {
            reset()
            return BlockerAction.None
        }

        val now = snapshot.timestampMs

        return when (snapshot.screen) {
            InstagramScreen.DIRECT_MESSAGES -> {
                mode = Mode.IN_DIRECT_MESSAGES
                lastDmTimestampMs = now
                clearAllowedReelState()
                BlockerAction.None
            }

            InstagramScreen.HOME_FEED -> {
                mode = Mode.IDLE
                lastDmTimestampMs = -1L
                clearAllowedReelState()
                BlockerAction.None
            }

            InstagramScreen.OVERLAY_SHEET -> {
                // Keep allowed shared Reel state alive when user opens comments/share sheet.
                BlockerAction.None
            }

            InstagramScreen.REELS_TAB -> {
                mode = Mode.IDLE
                lastDmTimestampMs = -1L
                clearAllowedReelState()
                maybeAction(now) {
                    BlockerAction.NavigateHome(
                        reason = "Reels tab opened",
                        toastMessage = "Reels blocked by ScrollCut"
                    )
                }
            }

            InstagramScreen.REELS_VIEWER -> handleReelsViewer(snapshot, config)

            InstagramScreen.OTHER -> {
                // Keep DM origin timestamp alive for the short transition grace window.
                if (mode == Mode.ALLOWED_SINGLE_REEL) {
                    // Only exit allowed mode if we've been away from DM origin or viewer changed.
                    // Transient OTHER events during animations shouldn't kill the session prematurely.
                } else if (lastDmTimestampMs >= 0 && now - lastDmTimestampMs > DM_ORIGIN_WINDOW_MS) {
                    mode = Mode.IDLE
                    lastDmTimestampMs = -1L
                }
                BlockerAction.None
            }
        }
    }

    private fun handleReelsViewer(
        snapshot: InstagramSnapshot,
        config: InstagramBlockerConfig
    ): BlockerAction {
        val now = snapshot.timestampMs

        if (!config.allowSharedReels) {
            mode = Mode.IDLE
            clearAllowedReelState()
            return maybeAction(now) {
                BlockerAction.NavigateHome(
                    reason = "Reels viewer opened (shared Reels disallowed)",
                    toastMessage = "Reels blocked by ScrollCut"
                )
            }
        }

        // Already watching an allowed single shared Reel from DMs.
        if (mode == Mode.ALLOWED_SINGLE_REEL) {
            val withinSettleWindow = (now - allowedEnteredAtMs) < SETTLE_GRACE_MS

            if (withinSettleWindow) {
                // Capture baseline position/fingerprint while the Reel finishes rendering.
                if (initialPagerIndex == null && snapshot.pagerIndex != null) {
                    initialPagerIndex = snapshot.pagerIndex
                }
                if (initialFingerprint == null && !snapshot.contentFingerprint.isNullOrBlank()) {
                    initialFingerprint = snapshot.contentFingerprint
                }
                return BlockerAction.None
            }

            val indexChanged = snapshot.pagerIndex != null &&
                initialPagerIndex != null &&
                snapshot.pagerIndex != initialPagerIndex

            val fingerprintChanged = !snapshot.contentFingerprint.isNullOrBlank() &&
                !initialFingerprint.isNullOrBlank() &&
                snapshot.contentFingerprint != initialFingerprint

            val userScrolledToNext = snapshot.isReelsPagerScroll && (
                indexChanged || fingerprintChanged || (snapshot.pagerIndex == null && initialPagerIndex == null)
            )

            // Backfill baseline if we still didn't have one after settling and user isn't scrolling.
            if (!snapshot.isReelsPagerScroll) {
                if (initialPagerIndex == null && snapshot.pagerIndex != null) {
                    initialPagerIndex = snapshot.pagerIndex
                }
                if (initialFingerprint == null && !snapshot.contentFingerprint.isNullOrBlank()) {
                    initialFingerprint = snapshot.contentFingerprint
                }
            }

            if (indexChanged || fingerprintChanged || userScrolledToNext) {
                return maybeAction(now) {
                    BlockerAction.GoBack(
                        reason = "Scrolled past allowed shared Reel (index=$initialPagerIndex->${snapshot.pagerIndex}, fpChanged=$fingerprintChanged, scroll=${snapshot.isReelsPagerScroll})",
                        toastMessage = "Scrolling past shared Reel blocked",
                        isScrollBlock = true
                    )
                }
            }

            return BlockerAction.None
        }

        // Entering Reels viewer: allow ONLY if we just came from Direct Messages.
        val cameFromDm = lastDmTimestampMs >= 0 && (now - lastDmTimestampMs) <= DM_ORIGIN_WINDOW_MS
        if (cameFromDm) {
            mode = Mode.ALLOWED_SINGLE_REEL
            allowedEnteredAtMs = now
            initialPagerIndex = snapshot.pagerIndex
            initialFingerprint = snapshot.contentFingerprint
            return BlockerAction.None
        }

        return maybeAction(now) {
            BlockerAction.NavigateHome(
                reason = "Reels viewer opened outside DMs",
                toastMessage = "Reels blocked by ScrollCut"
            )
        }
    }

    fun reset() {
        mode = Mode.IDLE
        lastDmTimestampMs = -1L
        clearAllowedReelState()
    }

    private fun clearAllowedReelState() {
        allowedEnteredAtMs = -1L
        initialPagerIndex = null
        initialFingerprint = null
    }

    private inline fun maybeAction(now: Long, build: () -> BlockerAction): BlockerAction {
        if (lastActionAtMs >= 0 && (now - lastActionAtMs) < ACTION_COOLDOWN_MS) {
            return BlockerAction.None
        }
        lastActionAtMs = now
        return build()
    }

    companion object {
        const val DM_ORIGIN_WINDOW_MS = 4_000L
        const val SETTLE_GRACE_MS = 1_200L
        const val ACTION_COOLDOWN_MS = 950L
    }
}
