package com.netnegahban.app

import com.netnegahban.app.core.data.SpeedHistoryCodec
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedResult
import com.netnegahban.app.ui.speed.SpeedVerdict
import com.netnegahban.app.ui.speed.UseVerdict
import com.netnegahban.app.ui.speed.SpeedVerdicts
import com.netnegahban.app.ui.speed.gaugeFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.netnegahban.app.core.ffi.CoreFacade

class SpeedModelTest {
    @Test
    fun verdictThresholdsArePlainAndMonotonic() {
        assertEquals(SpeedVerdict.SIMPLE_TASKS, SpeedVerdicts.verdictForBps(1_000_000))
        assertEquals(SpeedVerdict.SIMPLE_TASKS, SpeedVerdicts.verdictForBps(4_999_999))
        assertEquals(SpeedVerdict.HD_VIDEO, SpeedVerdicts.verdictForBps(5_000_000))
        assertEquals(SpeedVerdict.HD_VIDEO, SpeedVerdicts.verdictForBps(19_000_000))
        assertEquals(SpeedVerdict.FOUR_K_GAMING, SpeedVerdicts.verdictForBps(20_000_000))
        assertEquals(SpeedVerdict.FOUR_K_GAMING, SpeedVerdicts.verdictForBps(49_000_000))
        assertEquals(SpeedVerdict.EXCELLENT, SpeedVerdicts.verdictForBps(50_000_000))
        assertEquals(SpeedVerdict.EXCELLENT, SpeedVerdicts.verdictForBps(500_000_000))
    }

    @Test
    fun gaugeFractionAdaptsLogarithmicallyAndStaysInRange() {
        assertEquals(0f, gaugeFraction(0))
        val slow = gaugeFraction(500_000)
        val medium = gaugeFraction(25_000_000)
        val fast = gaugeFraction(800_000_000)
        assertTrue(slow > 0f && slow < medium)
        assertTrue(medium < fast)
        assertTrue(fast <= 1f)
    }

    @Test
    fun useVerdictsNameLimitingFactorsHonestly() {
        assertEquals(UseVerdict.GOOD, SpeedVerdicts.streamingVerdict(25_000_000))
        assertEquals(UseVerdict.OK, SpeedVerdicts.streamingVerdict(8_000_000))
        assertEquals(UseVerdict.NOT, SpeedVerdicts.streamingVerdict(2_000_000))
        assertEquals(UseVerdict.GOOD, SpeedVerdicts.callVerdict(25_000_000, 5_000_000, 40_000))
        assertEquals(UseVerdict.NOT, SpeedVerdicts.callVerdict(25_000_000, 500_000, 40_000))
        assertEquals(UseVerdict.OK, SpeedVerdicts.callVerdict(10_000_000, 2_000_000, 200_000))
        assertEquals(UseVerdict.GOOD, SpeedVerdicts.gamingVerdict(25_000_000, 40_000))
        assertEquals(UseVerdict.NOT, SpeedVerdicts.gamingVerdict(25_000_000, 220_000))
    }

    @Test
    fun historyCodecRoundTripsAndRejectsGarbage() {
        val result = SpeedResult(
            serverId = "cloudflare",
            serverCity = "Anycast (Global)",
            downloadBps = 25_500_000,
            samples = 12,
            bytesUsed = 5_000_000,
            durationMs = 2400,
            confidence = ResultConfidence.MEDIUM,
            connectionsPeak = 4,
        )
        val line = SpeedHistoryCodec.encode(result, 1_700_000_000_000)
        val decoded = SpeedHistoryCodec.decode(line)
        assertNotNull(decoded)
        val round = decoded!!
        assertEquals(1_700_000_000_000, round.first.toLong())
        assertEquals(result.downloadBps, round.second.downloadBps)
        assertEquals(result.confidence, round.second.confidence)
        assertEquals(null, SpeedHistoryCodec.decode("garbage"))
        assertEquals(null, SpeedHistoryCodec.decode("NNSPEED1|a|b"))
    }

    @Test
    fun readinessScoresComeFromRust() {
        val good = CoreFacade.computeReadinessScores(30_000_000, 5_000_000, 30.0, 8.0, 0)
        org.junit.Assert.assertEquals(5, good.size)
        org.junit.Assert.assertEquals("ready", good.first().verdict)
        val bad = CoreFacade.computeReadinessScores(1_000_000, 200_000, 300.0, 90.0, 500)
        org.junit.Assert.assertEquals("not_ready", bad.first().verdict)
        org.junit.Assert.assertNotEquals("none", bad.first().limitingFactor)
    }
}
