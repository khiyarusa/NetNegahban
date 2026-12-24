package com.netnegahban.app.core.model

enum class Transport {
    WIFI,
    MOBILE,
    ETHERNET,
    NONE,
    UNKNOWN,
}

enum class Rat {
    GSM_2G,
    UMTS_3G,
    LTE_4G,
    NR_5G,
    UNKNOWN,
}

enum class SignalQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    POOR,
    UNKNOWN,
    OFFLINE,
}

/**
 * UI-facing immutable snapshot of the live connection. Produced only by the Rust reducer
 * (through core.ffi.ConnectionBridge); UI never computes quality or smoothing.
 */
data class ConnectionSnapshot(
    val transport: Transport = Transport.NONE,
    val operatorName: String? = null,
    val rat: Rat = Rat.UNKNOWN,
    val signalDbm: Int? = null,
    val signalLevel: Int = 0,
    val metered: Boolean = false,
    val roaming: Boolean = false,
    val vpn: Boolean = false,
    val captivePortal: Boolean = false,
    val validated: Boolean = false,
    val airplaneMode: Boolean = false,
    val quality: SignalQuality = SignalQuality.OFFLINE,
)
