package com.netnegahban.app.core.ffi

import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import uniffi.netnegahban_core.ConnectionEventFfi
import uniffi.netnegahban_core.ConnectionReducer
import uniffi.netnegahban_core.ConnectionStateFfi
import uniffi.netnegahban_core.ConnectionTransportFfi
import uniffi.netnegahban_core.QualityBandFfi
import uniffi.netnegahban_core.RatFfi

/** Maps platform events into the Rust connection reducer (hysteresis + quality bands in Rust). */
class ConnectionBridge {
    private val reducer = ConnectionReducer(2u.toUByte(), 3_000uL)
    private val startNanos = System.nanoTime()

    private fun nowMicros(): ULong {
        val elapsed = ((System.nanoTime() - startNanos) / 1_000L).coerceAtLeast(0L)
        return elapsed.toULong()
    }

    fun current(): ConnectionSnapshot =
        runCatching { reducer.state() }.fold(::mapState) { ConnectionSnapshot() }

    fun reset(): ConnectionSnapshot =
        runCatching { reducer.reset() }.fold(::mapState) { ConnectionSnapshot() }

    fun applyTransport(
        transport: Transport,
        metered: Boolean,
        vpn: Boolean,
        captivePortal: Boolean,
        validated: Boolean,
    ): ConnectionSnapshot {
        val event = ConnectionEventFfi.Transport(
            transport = transport.toFfi(),
            metered = metered,
            vpn = vpn,
            captivePortal = captivePortal,
            validated = validated,
        )
        return apply(event)
    }

    fun applyTelephony(
        operatorName: String?,
        rat: Rat,
        signalDbm: Int?,
        signalLevel: Int,
        roaming: Boolean,
    ): ConnectionSnapshot {
        val event = ConnectionEventFfi.Telephony(
            operatorName = operatorName,
            rat = rat.toFfi(),
            signalDbm = signalDbm,
            signalLevel = signalLevel.coerceIn(0, 4).toUByte(),
            roaming = roaming,
        )
        return apply(event)
    }

    fun applyAirplaneMode(enabled: Boolean): ConnectionSnapshot =
        apply(ConnectionEventFfi.AirplaneMode(enabled = enabled))

    private fun apply(event: ConnectionEventFfi): ConnectionSnapshot =
        runCatching { reducer.apply(event, nowMicros()) }
            .fold(::mapState) { ConnectionSnapshot() }

    private fun mapState(s: ConnectionStateFfi): ConnectionSnapshot = ConnectionSnapshot(
        transport = when (s.transport) {
            ConnectionTransportFfi.WIFI -> Transport.WIFI
            ConnectionTransportFfi.MOBILE -> Transport.MOBILE
            ConnectionTransportFfi.ETHERNET -> Transport.ETHERNET
            ConnectionTransportFfi.NONE -> Transport.NONE
            ConnectionTransportFfi.UNKNOWN -> Transport.UNKNOWN
        },
        operatorName = s.operatorName,
        rat = when (s.rat) {
            RatFfi.GSM2G -> Rat.GSM_2G
            RatFfi.UMTS3G -> Rat.UMTS_3G
            RatFfi.LTE4G -> Rat.LTE_4G
            RatFfi.NR5G -> Rat.NR_5G
            RatFfi.UNKNOWN -> Rat.UNKNOWN
        },
        signalDbm = s.signalDbm,
        signalLevel = s.signalLevel.toInt(),
        metered = s.metered,
        roaming = s.roaming,
        vpn = s.vpn,
        captivePortal = s.captivePortal,
        validated = s.validated,
        airplaneMode = s.airplaneMode,
        quality = when (s.quality) {
            QualityBandFfi.EXCELLENT -> SignalQuality.EXCELLENT
            QualityBandFfi.GOOD -> SignalQuality.GOOD
            QualityBandFfi.FAIR -> SignalQuality.FAIR
            QualityBandFfi.POOR -> SignalQuality.POOR
            QualityBandFfi.UNKNOWN -> SignalQuality.UNKNOWN
            QualityBandFfi.OFFLINE -> SignalQuality.OFFLINE
        },
    )

    private fun Transport.toFfi(): ConnectionTransportFfi = when (this) {
        Transport.WIFI -> ConnectionTransportFfi.WIFI
        Transport.MOBILE -> ConnectionTransportFfi.MOBILE
        Transport.ETHERNET -> ConnectionTransportFfi.ETHERNET
        Transport.NONE -> ConnectionTransportFfi.NONE
        Transport.UNKNOWN -> ConnectionTransportFfi.UNKNOWN
    }

    private fun Rat.toFfi(): RatFfi = when (this) {
        Rat.GSM_2G -> RatFfi.GSM2G
        Rat.UMTS_3G -> RatFfi.UMTS3G
        Rat.LTE_4G -> RatFfi.LTE4G
        Rat.NR_5G -> RatFfi.NR5G
        Rat.UNKNOWN -> RatFfi.UNKNOWN
    }
}
