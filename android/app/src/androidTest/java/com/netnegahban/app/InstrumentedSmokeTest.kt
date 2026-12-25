package com.netnegahban.app

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.platform.WeakPhonePolicy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke suite for the CI emulator matrix (API 24 / 30 / 34 + weak 1536 MB profile).
 * Proves the real native .so loads per ABI, the app cold-starts in Persian RTL, and records
 * launch/memory measurements under log tag NN_PERF (emulator proxy numbers, labelled in PROGRESS).
 */
@RunWith(AndroidJUnit4::class)
class InstrumentedSmokeTest {
    private lateinit var context: Context

    @Before
    fun preparePersianPersistedState() {
        context = ApplicationProvider.getApplicationContext()
        runBlocking {
            val repo = SettingsRepository(context)
            repo.setLanguage(AppLanguage.PERSIAN)
            repo.setNumerals(com.netnegahban.app.core.data.NumeralStyle.PERSIAN)
            repo.completeOnboarding()
            repo.setWeakPhoneMode(WeakPhoneMode.AUTO)
        }
    }

    @Test
    fun nativeCoreLoadsWithExpectedSchemaOnEmulatorAbi() {
        assertEquals(CoreResult.Ok(1), CoreFacade.schemaVersion())
        val version = CoreFacade.coreVersion()
        assertTrue(version is CoreResult.Ok && version.value.isNotBlank())
        assertTrue(CoreFacade.initialize(weakPhoneMode = false) is CoreResult.Ok)
        assertTrue(CoreFacade.listServers().isNotEmpty())
    }

    @Test
    fun homeColdStartsInPersianRtlAndRecordsEmulatorProxyMetrics() {
        val args = InstrumentationRegistry.getArguments()
        val expectWeak = args.getString("weakProfile") == "true"
        val device = WeakPhonePolicy.detect(context)
        val weak = WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.AUTO, device)
        if (expectWeak) {
            assertTrue("weak profile emulator must auto-select weak mode", weak)
        }
        val startedAt = SystemClock.uptimeMillis()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            SystemClock.sleep(300)
            scenario.onActivity { activity ->
                val elapsed = SystemClock.uptimeMillis() - startedAt
                val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val pssKb = runCatching {
                    am.getProcessMemoryInfo(intArrayOf(Process.myPid()))?.firstOrNull()?.totalPss ?: -1
                }.getOrDefault(-1)
                Log.i(
                    "NN_PERF",
                    "launch_ms=$elapsed sdk=${Build.VERSION.SDK_INT} weak=$weak pss_kb=$pssKb " +
                        "ram_mb=${device.totalRamMb} cores=${device.cpuCores}",
                )
                assertEquals(View.LAYOUT_DIRECTION_RTL, activity.resources.configuration.layoutDirection)
                assertEquals("تست سرعت", activity.getString(R.string.home_speed_title))
                assertEquals("مصرف من", activity.getString(R.string.home_usage_title))
                assertEquals("چرا کنده؟", activity.getString(R.string.home_diagnose_title))
                assertTrue(activity.window.decorView.width > 0)
                assertTrue(activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                assertNotNull(activity.application)
                // Emulator launch time is recorded in NN_PERF as a relative proxy, not a device budget gate.
            }
        } finally {
            scenario.close()
        }
    }
}
