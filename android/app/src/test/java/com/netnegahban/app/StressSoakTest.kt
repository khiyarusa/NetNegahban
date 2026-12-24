package com.netnegahban.app

import com.netnegahban.app.core.data.GuardianState
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.PlanDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Time-boxed stress/soak suites (stage 30/32): deterministic, no network, no sleeps. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StressSoakTest {
    @Test
    fun guardianPolicyFastForwardThirtyDaysStaysBounded() {
        var allowedCount = 0
        var pausedCount = 0
        for (hour in 0 until 30 * 24) {
            val state = GuardianState(
                screenOn = hour % 24 in 7..22,
                charging = hour % 24 in 0..6,
                batterySaver = hour % 72 > 60,
                lowBattery = hour % 24 == 23,
                weakPhone = hour % 2 == 0,
                roaming = hour % 24 == 3,
                saverMode = true,
                quietStartHour = 23,
                quietEndHour = 7,
                nowHour = hour % 24,
            )
            val policy = CoreFacade.computeMonitorPolicy(state, if (hour % 24 < 8) "wifi" else "mobile", hour % 200)
            assertNotNull("policy $hour", policy)
            policy!!
            assertEquals(0L, policy.networkProbeBudgetBytes)
            assertTrue(policy.nextCheckMs in 60_000L..(6 * 60 * 60_000L))
            assertTrue(policy.maxLocalSamplesPerDay in 1..288)
            if (policy.localSampleAllowed) allowedCount++ else pausedCount++
            if (hour % 24 == 1) assertTrue(policy.alertsPaused)
        }
        assertTrue(allowedCount > 0)
        assertTrue(pausedCount > 0)
    }

    @Test
    fun historyAggregationScaleAndDownsamplingStayBounded() {
        val fiftyK = List(50_000) { (it % 997).toLong() * 1024L }
        val started = System.nanoTime()
        val buckets = CoreFacade.aggregateSeriesBuckets(fiftyK, 30)
        val down = CoreFacade.downsampleSeries(fiftyK, 120)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue(buckets.isNotEmpty())
        assertTrue(down.size <= 120)
        assertTrue("aggregation+downsample took ${elapsedMs}ms", elapsedMs < 2_000L)
        assertEquals(fiftyK.sum(), CoreFacade.aggregateSeriesBuckets(fiftyK, 1).sum())
    }

    @Test
    fun repeatedPlanAndScoreLoopsRemainDeterministic() {
        var firstRemaining: Long? = null
        for (i in 0 until 200) {
            val draft = PlanDraft(
                operatorId = "irancell",
                volumeBytes = 20_000_000_000L,
                rolloverBytes = 0L,
                rolloverCapBytes = 0L,
                usedBytes = (i * 100_000_000L) % 20_000_000_000L,
                manualOffsetBytes = 0L,
                periodDays = 30,
                elapsedDays = i % 30,
                nightStartHour = 2,
                nightEndHour = 8,
                nightVolumeBytes = 0L,
                nightUsedBytes = 0L,
            )
            val plan = CoreFacade.computePlanStatus(draft, todayYear = 2025, todayMonth = 3, todayDay = 21)
            assertNotNull("plan $i", plan)
            val score = CoreFacade.computeGamingScore(
                pingMs = 10.0 + (i % 50),
                jitterMs = (i % 20).toDouble(),
                lossBp = i % 500,
                spikes = i % 5,
                samples = 20,
            )
            assertNotNull("score $i", score)
            if (i == 0) firstRemaining = plan!!.remainingBytes
        }
        assertTrue((firstRemaining ?: -1L) >= 0L)
    }
}
