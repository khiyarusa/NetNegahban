package com.netnegahban.app.core.model

data class RankedAppData(
    val packageName: String,
    val totalBytes: Long,
    val foregroundBytes: Long,
    val backgroundBytes: Long,
    val shareBp: Int,
    val rank: Int,
    val spike: Boolean,
)

data class UsageSummaryData(
    val appsTotalBytes: Long,
    val deviceTotalBytes: Long,
    val reconciliationDiffBytes: Long,
    val ranked: List<RankedAppData>,
)
