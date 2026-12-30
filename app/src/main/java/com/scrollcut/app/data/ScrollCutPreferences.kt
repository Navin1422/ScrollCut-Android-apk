package com.scrollcut.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScrollCutSettings(
    val instagramEnabled: Boolean = true,
    val youtubeEnabled: Boolean = true,
    val allowSharedReels: Boolean = true,
    val showBlockFeedback: Boolean = true,
    val debugInspectorEnabled: Boolean = false,
    val reelsBlockedCount: Int = 0,
    val scrollsBlockedCount: Int = 0
)

/**
 * Lightweight SharedPreferences-backed store shared between the UI and the
 * AccessibilityService. Uses a listener so toggles take effect immediately
 * without restarting the service.
 */
class ScrollCutPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<ScrollCutSettings> = _settings.asStateFlow()

    private val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(changeListener)
    }

    private fun readSettings(): ScrollCutSettings = ScrollCutSettings(
        instagramEnabled = prefs.getBoolean(KEY_INSTAGRAM_ENABLED, true),
        youtubeEnabled = prefs.getBoolean(KEY_YOUTUBE_ENABLED, true),
        allowSharedReels = prefs.getBoolean(KEY_ALLOW_SHARED_REELS, true),
        showBlockFeedback = prefs.getBoolean(KEY_SHOW_BLOCK_FEEDBACK, true),
        debugInspectorEnabled = prefs.getBoolean(KEY_DEBUG_INSPECTOR, false),
        reelsBlockedCount = prefs.getInt(KEY_REELS_BLOCKED_COUNT, 0),
        scrollsBlockedCount = prefs.getInt(KEY_SCROLLS_BLOCKED_COUNT, 0)
    )

    fun setInstagramEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INSTAGRAM_ENABLED, enabled).apply()
    }

    fun setYoutubeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_YOUTUBE_ENABLED, enabled).apply()
    }

    fun setAllowSharedReels(allow: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_SHARED_REELS, allow).apply()
    }

    fun setShowBlockFeedback(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_BLOCK_FEEDBACK, show).apply()
    }

    fun setDebugInspectorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEBUG_INSPECTOR, enabled).apply()
    }

    fun incrementReelsBlocked() {
        val next = prefs.getInt(KEY_REELS_BLOCKED_COUNT, 0) + 1
        prefs.edit().putInt(KEY_REELS_BLOCKED_COUNT, next).apply()
    }

    fun incrementScrollsBlocked() {
        val next = prefs.getInt(KEY_SCROLLS_BLOCKED_COUNT, 0) + 1
        prefs.edit().putInt(KEY_SCROLLS_BLOCKED_COUNT, next).apply()
    }

    fun resetStats() {
        prefs.edit()
            .putInt(KEY_REELS_BLOCKED_COUNT, 0)
            .putInt(KEY_SCROLLS_BLOCKED_COUNT, 0)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "scrollcut_prefs"
        private const val KEY_INSTAGRAM_ENABLED = "instagram_enabled"
        private const val KEY_YOUTUBE_ENABLED = "youtube_enabled"
        private const val KEY_ALLOW_SHARED_REELS = "allow_shared_reels"
        private const val KEY_SHOW_BLOCK_FEEDBACK = "show_block_feedback"
        private const val KEY_DEBUG_INSPECTOR = "debug_inspector_enabled"
        private const val KEY_REELS_BLOCKED_COUNT = "reels_blocked_count"
        private const val KEY_SCROLLS_BLOCKED_COUNT = "scrolls_blocked_count"

        @Volatile
        private var instance: ScrollCutPreferences? = null

        fun getInstance(context: Context): ScrollCutPreferences {
            return instance ?: synchronized(this) {
                instance ?: ScrollCutPreferences(context).also { instance = it }
            }
        }
    }
}
