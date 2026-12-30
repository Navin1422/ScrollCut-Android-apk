package com.scrollcut.app.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeShortsStateMachineTest {

    @Test
    fun shortsTab_navigatesHome() {
        val sm = YouTubeShortsStateMachine()
        val action = sm.onSnapshot(
            YouTubeSnapshot(timestampMs = 1_000L, screen = YouTubeScreen.SHORTS_TAB),
            enabled = true
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun shortsViewer_navigatesHome() {
        val sm = YouTubeShortsStateMachine()
        val action = sm.onSnapshot(
            YouTubeSnapshot(timestampMs = 1_000L, screen = YouTubeScreen.SHORTS_VIEWER),
            enabled = true
        )
        assertTrue(action is BlockerAction.NavigateHome)
    }

    @Test
    fun homeFeedAndOther_doNotBlock() {
        val sm = YouTubeShortsStateMachine()
        assertEquals(
            BlockerAction.None,
            sm.onSnapshot(YouTubeSnapshot(1_000L, YouTubeScreen.HOME_FEED), enabled = true)
        )
        assertEquals(
            BlockerAction.None,
            sm.onSnapshot(YouTubeSnapshot(1_500L, YouTubeScreen.OTHER), enabled = true)
        )
    }

    @Test
    fun disabled_neverBlocks() {
        val sm = YouTubeShortsStateMachine()
        val action = sm.onSnapshot(
            YouTubeSnapshot(timestampMs = 1_000L, screen = YouTubeScreen.SHORTS_TAB),
            enabled = false
        )
        assertEquals(BlockerAction.None, action)
    }

    @Test
    fun actionCooldown_preventsRapidDoubleBack() {
        val sm = YouTubeShortsStateMachine()
        val first = sm.onSnapshot(YouTubeSnapshot(1_000L, YouTubeScreen.SHORTS_VIEWER), enabled = true)
        val second = sm.onSnapshot(YouTubeSnapshot(1_400L, YouTubeScreen.SHORTS_VIEWER), enabled = true)
        val third = sm.onSnapshot(YouTubeSnapshot(2_100L, YouTubeScreen.SHORTS_VIEWER), enabled = true)

        assertTrue(first is BlockerAction.NavigateHome)
        assertEquals(BlockerAction.None, second)
        assertTrue(third is BlockerAction.NavigateHome)
    }
}
