package com.scrollcut.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DebugLogEntry(
    val timestamp: String,
    val tag: String,
    val message: String
)

/**
 * In-memory ring buffer for the optional View Inspector sheet.
 * Helps inspect Instagram's current view IDs and state transitions on-device
 * if Instagram updates its layout hierarchy.
 */
object DebugLogStore {
    private const val MAX_ENTRIES = 120
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _entries = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val entries: StateFlow<List<DebugLogEntry>> = _entries.asStateFlow()

    @Synchronized
    fun log(tag: String, message: String) {
        val entry = DebugLogEntry(
            timestamp = timeFormat.format(Date()),
            tag = tag,
            message = message
        )
        val updated = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
        _entries.value = updated
    }

    @Synchronized
    fun clear() {
        _entries.value = emptyList()
    }

    fun exportText(): String = _entries.value.joinToString("\n") {
        "[${it.timestamp}] ${it.tag}: ${it.message}"
    }
}
