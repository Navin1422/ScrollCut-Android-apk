package com.scrollcut.app.ui

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import com.scrollcut.app.data.DebugLogEntry
import com.scrollcut.app.data.DebugLogStore
import com.scrollcut.app.data.ScrollCutPreferences
import com.scrollcut.app.data.ScrollCutSettings
import com.scrollcut.app.service.ScrollCutAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = ScrollCutPreferences.getInstance(application)

    val settings: StateFlow<ScrollCutSettings> = prefs.settings
    val serviceConnected: StateFlow<Boolean> = ScrollCutAccessibilityService.isConnected
    val debugLogs: StateFlow<List<DebugLogEntry>> = DebugLogStore.entries

    private val _isAccessibilityEnabledInSettings = MutableStateFlow(false)
    val isAccessibilityEnabledInSettings: StateFlow<Boolean> =
        _isAccessibilityEnabledInSettings.asStateFlow()

    init {
        refreshAccessibilityState()
    }

    fun refreshAccessibilityState() {
        val ctx = getApplication<Application>()
        val expected = ComponentName(ctx, ScrollCutAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        var enabled = false
        if (!enabledServices.isNullOrEmpty()) {
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val component = splitter.next()
                if (component.equals(expected, ignoreCase = true)) {
                    enabled = true
                    break
                }
            }
        }
        _isAccessibilityEnabledInSettings.value = enabled
    }

    fun setInstagramEnabled(enabled: Boolean) = prefs.setInstagramEnabled(enabled)
    fun setYoutubeEnabled(enabled: Boolean) = prefs.setYoutubeEnabled(enabled)
    fun setAllowSharedReels(allow: Boolean) = prefs.setAllowSharedReels(allow)
    fun setShowBlockFeedback(show: Boolean) = prefs.setShowBlockFeedback(show)
    fun setDebugInspectorEnabled(enabled: Boolean) = prefs.setDebugInspectorEnabled(enabled)
    fun resetStats() = prefs.resetStats()
    fun clearLogs() = DebugLogStore.clear()
    fun exportLogs(): String = DebugLogStore.exportText()
}
