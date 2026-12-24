package com.netnegahban.app

import com.netnegahban.app.core.ffi.ConnectionBridge
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.core.platform.ConnectionEventMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionBridgeTest {
    @Test
    fun reducerEventsMapToSnapshotAndApplyQualityBands() {
        val bridge = ConnectionBridge()
        val connected = bridge.applyTransport(
            transport = Transport.MOBILE,
            metered = true,
            vpn = false,
            captivePortal = false,
            validated = true,
        )
        assertEquals(Transport.MOBILE, connected.transport)
        assertTrue(connected.metered)
        assertEquals(SignalQuality.UNKNOWN, connected.quality)

        val withSignal = bridge.applyTelephony(
            operatorName = "Irancell",
            rat = Rat.NR_5G,
            signalDbm = -80,
            signalLevel = 4,
            roaming = false,
        )
        assertEquals("Irancell", withSignal.operatorName)
        assertEquals(Rat.NR_5G, withSignal.rat)
        assertEquals(4, withSignal.signalLevel)
        assertEquals(SignalQuality.EXCELLENT, withSignal.quality)

        val airplane = bridge.applyAirplaneMode(true)
        assertTrue(airplane.airplaneMode)
        assertEquals(Transport.NONE, airplane.transport)
        assertEquals(SignalQuality.OFFLINE, airplane.quality)
    }

    @Test
    fun vpnCaptiveAndMeteredFlagsMapFromCapabilities() {
        val wifi = ConnectionEventMapper.fromFlags(
            hasWifi = true,
            hasCellular = false,
            hasEthernet = false,
            hasVpn = false,
            notMetered = true,
            captivePortal = false,
            validated = true,
        )
        assertEquals(Transport.WIFI, wifi.transport)
        assertFalse(wifi.metered)
        assertFalse(wifi.vpn)

        val vpnCaptive = ConnectionEventMapper.fromFlags(
            hasWifi = false,
            hasCellular = true,
            hasEthernet = false,
            hasVpn = true,
            notMetered = false,
            captivePortal = true,
            validated = false,
        )
        assertEquals(Transport.MOBILE, vpnCaptive.transport)
        assertTrue(vpnCaptive.vpn)
        assertTrue(vpnCaptive.captivePortal)
        assertTrue(vpnCaptive.metered)
        assertFalse(vpnCaptive.validated)
    }

    @Test
    fun ratMappingIsHonestAcrossAndroidConstants() {
        assertEquals(Rat.LTE_4G, ConnectionEventMapper.ratFromNetworkType(13))
        assertEquals(Rat.NR_5G, ConnectionEventMapper.ratFromNetworkType(20))
        assertEquals(Rat.UMTS_3G, ConnectionEventMapper.ratFromNetworkType(3))
        assertEquals(Rat.GSM_2G, ConnectionEventMapper.ratFromNetworkType(2))
        assertEquals(Rat.UNKNOWN, ConnectionEventMapper.ratFromNetworkType(0))
    }
}
