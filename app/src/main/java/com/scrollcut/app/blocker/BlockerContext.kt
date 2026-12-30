package com.scrollcut.app.blocker

import com.scrollcut.app.data.ScrollCutSettings

data class BlockerContext(
    val settings: ScrollCutSettings,
    val nowMs: Long,
    val log: (tag: String, message: String) -> Unit
)
