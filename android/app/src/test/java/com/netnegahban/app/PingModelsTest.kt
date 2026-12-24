package com.netnegahban.app

import com.netnegahban.app.core.model.PingValidation
import com.netnegahban.app.core.model.PingVerdicts
import com.netnegahban.app.core.model.TargetError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.netnegahban.app.core.ffi.CoreFacade

class PingModelsTest {
    @Test
    fun customTargetValidationRejectsAbuseAndAcceptsHosts() {
        assertEquals(TargetError.EMPTY, PingValidation.validateHost("   "))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("http://1.1.1.1"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("1.1.1.1 8.8.8.8"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("1.1.1.1,8.8.8.8"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("1.1.1.1/path"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("1.1.1.1;rm"))
        assertEquals(null, PingValidation.validateHost("1.1.1.1"))
        assertEquals(null, PingValidation.validateHost("example.com"))
        assertEquals(null, PingValidation.validateHost("2001:4860:4860::8888"))
    }

    @Test
    fun presetsOnlyIncludeDetectedGateway() {
        val without = PingValidation.presets(null)
        assertTrue(without.none { it.id == "gateway" })
        assertEquals(2, without.size)
        val with = PingValidation.presets("192.168.1.1")
        assertTrue(with.any { it.id == "gateway" && it.host == "192.168.1.1" })
        assertEquals(3, with.size)
    }

    @Test
    fun verdictBandsReactToLatencyJitterAndLoss() {
        assertEquals(0, PingVerdicts.verdict(30_000, 2_000.0, 0))
        assertEquals(1, PingVerdicts.verdict(80_000, 2_000.0, 0))
        assertEquals(2, PingVerdicts.verdict(160_000, 2_000.0, 0))
        assertEquals(2, PingVerdicts.verdict(30_000, 40_000.0, 0))
        assertEquals(2, PingVerdicts.verdict(30_000, 2_000.0, 600))
    }

    @Test
    fun gamingScoreComesFromRustAndRefusesInvalidInput() {
        val s = CoreFacade.computeGamingScore(15.0, 3.0, 0, 0, 10)
        org.junit.Assert.assertNotNull(s)
        org.junit.Assert.assertEquals("excellent", s!!.band)
        org.junit.Assert.assertNull(CoreFacade.computeGamingScore(Double.NaN, 1.0, 0, 0, 10))
    }
}
