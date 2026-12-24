package com.netnegahban.app

import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.DiagnosisInputData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosisTest {
    @Test
    fun diagnosisRulesRankWithEvidenceAndFixes() {
        val report = CoreFacade.diagnoseNetwork(
            DiagnosisInputData(
                transport = "wifi",
                validated = true,
                captivePortal = false,
                vpn = false,
                roaming = false,
                signalPoor = true,
                wifiCongested = true,
                dnsFailing = true,
                packetLossBp = 350,
            ),
        )
        assertFalse(report!!.healthy)
        assertEquals("packet_loss", report.causes[0].causeId)
        assertTrue(report.causes[0].evidence.isNotEmpty())
        assertTrue(report.causes[0].fixStepIds.isNotEmpty())
        val healthy = CoreFacade.diagnoseNetwork(
            DiagnosisInputData("wifi", true, false, false, false),
        )
        assertTrue(healthy!!.healthy)
        val recs = CoreFacade.recommendNetwork(
            DiagnosisInputData("wifi", true, false, false, false, wifiCongested = true, signalPoor = true, dnsFailing = true, packetLossBp = 300),
        )
        assertEquals(3, recs!!.primary.size)
        assertTrue(recs.primary.first().stepIds.isNotEmpty())
    }
}
