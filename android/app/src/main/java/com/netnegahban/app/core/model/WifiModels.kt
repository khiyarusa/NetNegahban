package com.netnegahban.app.core.model

data class WifiNetworkData(
    val id: String,
    val ssid: String,
    val hidden: Boolean,
    val channel: Int,
    val frequencyMhz: Int,
    val signalDbm: Int,
    val widthMhz: Int,
    val security: String,
    val own: Boolean,
)

data class ChannelScoreData(
    val channel: Int,
    val band: String,
    val congestion: Double,
    val ownNetwork: Boolean,
)

data class WifiAnalysisData(
    val scores: List<ChannelScoreData>,
    val recommendedChannel: Int,
    val recommendedBand: String,
    val confidence: Double,
    val reason: String,
)

data class WifiSnapshot(
    val networks: List<WifiNetworkData>,
    val analysis: WifiAnalysisData,
    val lastScanMs: Long,
    val currentSsid: String?,
    val currentRssiDbm: Int?,
    val throttled: Boolean = false,
)
