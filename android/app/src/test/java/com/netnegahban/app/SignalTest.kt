package com.netnegahban.app

import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.SignalSampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SignalTest {
    @Test
    fun verdictMatrixThroughFfi() {
        val strong = CoreFacade.analyzeSignal(SignalSampleData("LTE", null, -80, -9, 22f, 4, "MCI"))
        assertNotNull(strong)
        assertEquals("strong", strong!!.verdict)
        val congested = CoreFacade.analyzeSignal(SignalSampleData("LTE", null, -80, null, 2f, 4, "MCI"))
        assertEquals("congested", congested!!.verdict)
        val missing = CoreFacade.analyzeSignal(SignalSampleData("LTE", null, null, null, null, null, null))
        assertEquals("unknown", missing!!.verdict)
        assertEquals("unknown", missing.rsrpBand)
    }
}
