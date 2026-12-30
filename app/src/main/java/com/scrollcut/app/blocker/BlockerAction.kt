package com.scrollcut.app.blocker

/**
 * Action requested by an [AppBlocker] for the AccessibilityService to execute.
 */
sealed interface BlockerAction {
    data object None : BlockerAction

    /** Try clicking the app's Home tab; fall back to GLOBAL_ACTION_BACK if unavailable. */
    data class NavigateHome(
        val reason: String,
        val toastMessage: String
    ) : BlockerAction

    /** Perform GLOBAL_ACTION_BACK (used to return to DMs when scrolling past a shared Reel). */
    data class GoBack(
        val reason: String,
        val toastMessage: String,
        val isScrollBlock: Boolean = false
    ) : BlockerAction
}
