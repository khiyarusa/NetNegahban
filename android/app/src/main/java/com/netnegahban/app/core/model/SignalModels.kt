package com.netnegahban.app.core.model

data class SignalSampleData(
    val rat: String,
    val band: Int?,
    val rsrpDbm: Int?,
    val rsrqDb: Int?,
    val sinrDb: Float?,
    val level: Int?,
    val operatorName: String?,
    val dualSimNote: String? = null,
)

data class SignalAnalysisData(
    val verdict: String,
    val rsrpBand: String,
    val rsrqBand: String,
    val sinrBand: String,
    val levelBand: String,
)
