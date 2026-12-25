package com.netnegahban.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.crash.AnrWatchdog
import com.netnegahban.app.crash.CrashScrubber
import com.netnegahban.app.crash.LocalCrashHandler
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrashHandlerTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun cleanStart() {
        LocalCrashHandler.deleteReports(context)
    }

    @After
    fun cleanup() {
        LocalCrashHandler.deleteReports(context)
    }

    @Test
    fun scrubberRemovesIdentifiersAndSecrets() {
        val raw = """
            java.lang.IllegalStateException: connect to 192.168.1.20 failed
              at host 2001:db8::1 mac aa:bb:cc:dd:ee:ff user@example.com
              url https://speed.cloudflare.com/path?token=abc123
              ssid=HomeNetwork password=hunter2 token=secret
              line with normal stack frame
        """.trimIndent()
        val scrubbed = CrashScrubber.scrub(raw)
        assertFalse(scrubbed.contains("192.168.1.20"))
        assertFalse(scrubbed.contains("2001:db8::1"))
        assertFalse(scrubbed.contains("aa:bb:cc:dd:ee:ff"))
        assertFalse(scrubbed.contains("user@example.com"))
        assertFalse(scrubbed.contains("speed.cloudflare.com"))
        assertFalse(scrubbed.contains("HomeNetwork"))
        assertFalse(scrubbed.contains("hunter2"))
        assertFalse(scrubbed.contains("secret"))
        assertTrue(scrubbed.contains("normal stack frame"))
    }

    @Test
    fun forcedCrashFlowStoresScrubbedReportAndDeleteClearsIt() {
        val crash = IllegalStateException("failed host 10.0.0.7 ssid=HomeNet")
        val file = LocalCrashHandler.recordCrash(context, "main", crash, nowMs = 1_700_000_000_000L)
        assertNotNull(file)
        assertTrue(file!!.exists())
        val pending = LocalCrashHandler.pendingCrash(context)
        assertNotNull(pending)
        assertFalse(pending!!.contains("10.0.0.7"))
        assertFalse(pending.lowercase().contains("homenet"))
        assertTrue(pending.contains("IllegalStateException"))

        LocalCrashHandler.dismissPending(context)
        assertNull(LocalCrashHandler.pendingCrash(context))
        LocalCrashHandler.recordCrash(context, "main", crash, nowMs = 1_700_000_000_001L)
        assertNotNull(LocalCrashHandler.pendingCrash(context))

        LocalCrashHandler.deleteReports(context)
        assertTrue(LocalCrashHandler.reportFiles(context).isEmpty())
        assertNull(LocalCrashHandler.pendingCrash(context))
        assertFalse(LocalCrashHandler.isSafeMode(context))
    }

    @Test
    fun repeatedCrashesTriggerSafeModeUntilCleared() {
        val base = 1_700_000_100_000L
        for (i in 0 until 2) {
            LocalCrashHandler.recordCrash(context, "main", RuntimeException("boom $i"), nowMs = base + i * 1000L)
            assertFalse(LocalCrashHandler.isSafeMode(context))
        }
        LocalCrashHandler.recordCrash(context, "main", RuntimeException("boom 2"), nowMs = base + 2_000L)
        assertTrue(LocalCrashHandler.isSafeMode(context))
        LocalCrashHandler.clearSafeMode(context)
        assertFalse(LocalCrashHandler.isSafeMode(context))
        // Outside the 10-minute window, old crashes no longer count toward safe mode.
        for (i in 0 until 3) {
            LocalCrashHandler.recordCrash(
                context,
                "main",
                RuntimeException("later $i"),
                nowMs = base + 20 * 60_000L + i * 1000L,
            )
        }
        assertTrue(LocalCrashHandler.isSafeMode(context))
        LocalCrashHandler.deleteReports(context)
        assertFalse(LocalCrashHandler.isSafeMode(context))
        assertTrue(LocalCrashHandler.reportFiles(context).isEmpty())
    }

    @Test
    fun stallWatchdogThresholdIsConservativeAndLogsLocally() {
        assertFalse(AnrWatchdog.shouldRecordStall(7_999L, false))
        assertTrue(AnrWatchdog.shouldRecordStall(8_000L, false))
        assertFalse(AnrWatchdog.shouldRecordStall(9_000L, true))
        LocalCrashHandler.recordStall(context, 9_000L, nowMs = 123_456L)
        val anr = File(File(context.filesDir, "anr"), "anr-123456.txt")
        assertTrue(anr.exists())
        assertTrue(anr.readText().contains("main_thread_stall_ms=9000"))
    }
}
