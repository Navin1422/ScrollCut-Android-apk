package com.scrollcut.app.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramReelsStateMachineTest {

    private val defaultConfig = InstagramBlockerConfig(
        enabled = true,
        allowSharedReels = true
    )

    @Test
    fun reelsTab_alwaysNavigatesHome() {
        val sm = InstagramReelsStateMachine()
        val action = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.REELS_TAB),
            defaultConfig
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun reelsTab_blocksEvenRightAfterDirectMessages() {
        val sm = InstagramReelsStateMachine()
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.DIRECT_MESSAGES),
            defaultConfig
        )
        val action = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_500L, screen = InstagramScreen.REELS_TAB),
            defaultConfig
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun reelsViewerOutsideDm_navigatesHome() {
        val sm = InstagramReelsStateMachine()
        val action = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 5_000L, screen = InstagramScreen.REELS_VIEWER),
            defaultConfig
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun sharedReelFromDm_allowsWatchingSingleReel() {
        val sm = InstagramReelsStateMachine()
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.DIRECT_MESSAGES),
            defaultConfig
        )
        // Transient OTHER event during launch transition
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_400L, screen = InstagramScreen.OTHER),
            defaultConfig
        )
        val openAction = sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 1_800L,
                screen = InstagramScreen.REELS_VIEWER,
                pagerIndex = 0,
                contentFingerprint = "alice|cool clip"
            ),
            defaultConfig
        )
        assertEquals(BlockerAction.None, openAction)
        assertEquals(InstagramReelsStateMachine.Mode.ALLOWED_SINGLE_REEL, sm.mode)
    }

    @Test
    fun sharedReelFromDm_blocksScrollingAfterSettleWindow() {
        val sm = InstagramReelsStateMachine()
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.DIRECT_MESSAGES),
            defaultConfig
        )
        sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 1_500L,
                screen = InstagramScreen.REELS_VIEWER,
                pagerIndex = 0,
                contentFingerprint = "alice|cool clip"
            ),
            defaultConfig
        )

        // Layout settle scroll event within grace window is ignored.
        val settleEvent = sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 2_000L,
                screen = InstagramScreen.REELS_VIEWER,
                isReelsPagerScroll = true,
                pagerIndex = 0,
                contentFingerprint = "alice|cool clip"
            ),
            defaultConfig
        )
        assertEquals(BlockerAction.None, settleEvent)

        // Real swipe to next Reel after settle grace triggers GoBack.
        val swipeEvent = sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 3_500L,
                screen = InstagramScreen.REELS_VIEWER,
                isReelsPagerScroll = true,
                pagerIndex = 1,
                contentFingerprint = "bob|random reel"
            ),
            defaultConfig
        )
        assertTrue(swipeEvent is BlockerAction.GoBack)
        assertTrue((swipeEvent as BlockerAction.GoBack).isScrollBlock)
    }

    @Test
    fun sharedReelFromDm_preservesSessionAcrossCommentsSheet() {
        val sm = InstagramReelsStateMachine()
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.DIRECT_MESSAGES),
            defaultConfig
        )
        sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 1_500L,
                screen = InstagramScreen.REELS_VIEWER,
                pagerIndex = 0,
                contentFingerprint = "alice|cool clip"
            ),
            defaultConfig
        )
        val sheetAction = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 3_000L, screen = InstagramScreen.OVERLAY_SHEET),
            defaultConfig
        )
        assertEquals(BlockerAction.None, sheetAction)
        assertEquals(InstagramReelsStateMachine.Mode.ALLOWED_SINGLE_REEL, sm.mode)

        // Returning to the same Reel does not block.
        val returnSame = sm.onSnapshot(
            InstagramSnapshot(
                timestampMs = 5_000L,
                screen = InstagramScreen.REELS_VIEWER,
                pagerIndex = 0,
                contentFingerprint = "alice|cool clip"
            ),
            defaultConfig
        )
        assertEquals(BlockerAction.None, returnSame)
    }

    @Test
    fun sharedReelFromDm_blockedWhenAllowSharedReelsIsOff() {
        val sm = InstagramReelsStateMachine()
        val strictConfig = InstagramBlockerConfig(enabled = true, allowSharedReels = false)
        sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.DIRECT_MESSAGES),
            strictConfig
        )
        val action = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_500L, screen = InstagramScreen.REELS_VIEWER),
            strictConfig
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun disabledConfig_neverBlocksAndResetsState() {
        val sm = InstagramReelsStateMachine()
        val offConfig = InstagramBlockerConfig(enabled = false, allowSharedReels = true)
        val action = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.REELS_TAB),
            offConfig
        )
        assertEquals(BlockerAction.None, action)
        assertEquals(InstagramReelsStateMachine.Mode.IDLE, sm.mode)
    }

    @Test
    fun actionCooldown_preventsRapidDoubleBack() {
        val sm = InstagramReelsStateMachine()
        val first = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_000L, screen = InstagramScreen.REELS_TAB),
            defaultConfig
        )
        val second = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 1_400L, screen = InstagramScreen.REELS_TAB),
            defaultConfig
        )
        val third = sm.onSnapshot(
            InstagramSnapshot(timestampMs = 2_100L, screen = InstagramScreen.REELS_TAB),
            defaultConfig
        )
        assertTrue(first is BlockerAction.NavigateHome)
        assertEquals(BlockerAction.None, second)
        assertTrue(third is BlockerAction.NavigateHome)
    }
}
