package com.netnegahban.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.netnegahban_core.CancelToken
import uniffi.netnegahban_core.CoreConfig
import uniffi.netnegahban_core.CoreException
import uniffi.netnegahban_core.LogLevel
import uniffi.netnegahban_core.computeStatsSummary
import uniffi.netnegahban_core.coreVersion
import uniffi.netnegahban_core.engineStatus
import uniffi.netnegahban_core.ffiSchemaVersion
import uniffi.netnegahban_core.initCore
import uniffi.netnegahban_core.cancel
import uniffi.netnegahban_core.listServers
import uniffi.netnegahban_core.speedModes

/**
 * FFI smoke test: loads the host-built libnetnegahban_core.so through the generated UniFFI
 * Kotlin bindings (JNA) and exercises versioning, batched calls and typed errors.
 */
class FfiSmokeTest {
    @Test
    fun ffiVersionAndCoreVersionLoadFromNativeLibrary() {
        assertEquals(1u, ffiSchemaVersion())
        assertTrue(coreVersion().isNotEmpty())
    }

    @Test
    fun initCoreIsIdempotent() {
        val cfg = CoreConfig(
            logLevel = LogLevel.WARN,
            workerThreads = 0u,
            weakPhoneMode = false,
            dataSaver = false,
        )
        initCore(cfg)
        initCore(cfg)
    }

    @Test
    fun batchedStatsSummaryWorks() {
        val summary = computeStatsSummary(listOf(1.0, 2.0, 3.0, 4.0))
        assertEquals(4u, summary.samples)
        assertEquals(2.5, summary.median, 1e-9)
    }

    @Test
    fun typedErrorsCrossBoundary() {
        val err = try {
            engineStatus()
            null
        } catch (e: CoreException) {
            e
        }
        assertTrue(err is CoreException.Unsupported)
        val bad = try {
            computeStatsSummary(emptyList())
            null
        } catch (e: CoreException) {
            e
        }
        assertTrue(bad is CoreException.InvalidInput)
    }

    @Test
    fun speedServersAndCancelTokenWorkThroughFfi() {
        val servers = listServers()
        assertEquals(1, servers.size)
        assertEquals("cloudflare", servers[0].id)
        assertTrue(servers[0].tls)
        val token = CancelToken()
        assertTrue(!token.isCancelled())
        cancel(token)
        assertTrue(token.isCancelled())
    }

    @Test
    fun speedModesComeFromRust() {
        val modes = speedModes()
        assertEquals(3, modes.size)
        assertEquals(5_000_000uL, modes[0].dataCapBytes)
        assertNotEquals(0uL, modes[1].dataCapBytes)
    }
}
