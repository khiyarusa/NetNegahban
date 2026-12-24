package com.netnegahban.app

import com.netnegahban.app.core.data.OutageCodec
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.OutageSampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutageTest {
    @Test
    fun codecAndRustEpisodeDetection() {
        val samples = listOf(
            OutageSampleData(0, false, true, false, false, true),
            OutageSampleData(1_000, true, false, false, false, true),
            OutageSampleData(61_000, false, true, false, false, true),
        )
        val encoded = OutageCodec.encode(samples[1])
        assertEquals(samples[1], OutageCodec.decode(encoded))
        val eps = CoreFacade.detectOutageEpisodes(samples)
        assertEquals(1, eps.size)
        assertEquals("transport_loss", eps[0].kind)
        assertTrue(eps[0].inferred)
    }
}
