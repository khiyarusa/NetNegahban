package com.netnegahban.app

import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.notify.WarningText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanWarningTest {
    private val draft = PlanDraft(
        operatorId = "irancell",
        volumeBytes = 10_000_000_000,
        usedBytes = 8_500_000_000,
        periodDays = 30,
        elapsedDays = 10,
    )

    @Test
    fun combinedThresholdAndDedupThroughFfi() {
        val out = CoreFacade.evaluatePlanWarnings(
            draft, 2025, 3, 21, "p1", true, listOf(50, 80, 90, 100),
            true, 23, 7, emptyList(), true, 12,
        )
        assertNotNull(out)
        assertEquals(1, out!!.events.size)
        assertEquals(80, out.events[0].thresholdPercent)
        assertEquals(listOf(50, 80), out.newThresholds)
        val again = CoreFacade.evaluatePlanWarnings(
            draft, 2025, 3, 21, "p1", true, listOf(50, 80, 90, 100),
            true, 23, 7, listOf(50, 80), true, 12,
        )!!
        assertTrue(again.events.isEmpty())
    }

    @Test
    fun quietHoursSuppressNonCriticalButNotCritical() {
        val lowDraft = draft.copy(usedBytes = 5_500_000_000)
        val low = CoreFacade.evaluatePlanWarnings(
            lowDraft, 2025, 3, 21, "p1", true, listOf(50, 80, 90, 100),
            false, 23, 7, emptyList(), true, 23,
        )!!
        assertTrue(low.events[0].quietSuppressed)
        assertFalse(low.events[0].deliverNotification)
        val highDraft = draft.copy(usedBytes = 9_500_000_000)
        val high = CoreFacade.evaluatePlanWarnings(
            highDraft, 2025, 3, 21, "p1", true, listOf(50, 80, 90, 100),
            false, 23, 7, emptyList(), true, 2,
        )!!
        assertTrue(high.events[0].deliverNotification)
        assertTrue(high.events[0].critical)
    }

    @Test
    fun paceWarningFiresOnceAndFormattingIsStable() {
        val paceDraft = draft.copy(usedBytes = 5_000_000_000)
        val out = CoreFacade.evaluatePlanWarnings(
            paceDraft, 2025, 3, 21, "p1", true, listOf(50, 80, 90, 100),
            true, 23, 7, listOf(50), false, 12,
        )!!
        assertTrue(out.paceFired)
        assertTrue(out.events.any { it.kind == "pace" })
        assertEquals("80%", WarningText.percentPhrase(80))
    }
}
