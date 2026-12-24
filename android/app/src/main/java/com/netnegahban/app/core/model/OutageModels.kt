package com.netnegahban.app.core.model

data class OutageSampleData(
    val nowMs: Long,
    val transportNone: Boolean,
    val validated: Boolean,
    val captivePortal: Boolean,
    val signalPoor: Boolean,
    val foreground: Boolean,
)

data class OutageEpisodeData(
    val id: String,
    val kind: String,
    val startMs: Long,
    val endMs: Long?,
    val inferred: Boolean,
)
