package com.netnegahban.app

import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.WifiNetworkData
import com.netnegahban.app.core.platform.WifiRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiTest {
    @Test
    fun channelScoringRecommendsCleanChannelThroughFfi() {
        val nets = listOf(
            WifiNetworkData("own", "Home", false, 6, 2437, -55, 20, "WPA2", true),
            WifiNetworkData("a", "A", false, 6, 2437, -50, 20, "WPA2", false),
            WifiNetworkData("b", "B", false, 5, 2432, -65, 20, "WPA2", false),
        )
        val analysis = CoreFacade.analyzeWifiChannels(nets)
        assertNotNull(analysis)
        assertEquals(11, analysis!!.recommendedChannel)
        assertTrue(analysis.scores.any { it.ownNetwork && it.channel == 6 })
        assertTrue(analysis.confidence in 0.5..0.96)
    }

    @Test
    fun frequencyToChannelMapping() {
        assertEquals(1, WifiRepository.frequencyToChannel(2412))
        assertEquals(6, WifiRepository.frequencyToChannel(2437))
        assertEquals(11, WifiRepository.frequencyToChannel(2462))
        assertEquals(36, WifiRepository.frequencyToChannel(5180))
    }
}
