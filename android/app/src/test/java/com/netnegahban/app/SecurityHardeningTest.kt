package com.netnegahban.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.model.ExportSettingsData
import com.netnegahban.app.core.model.PingValidation
import com.netnegahban.app.core.model.TargetError
import com.netnegahban.app.service.BootReceiver
import com.netnegahban.app.ui.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun routeForDestinationAllowlistsOnlyKnownDestinations() {
        assertEquals(Routes.SPEED, MainActivity.routeForDestination(MainActivity.DESTINATION_SPEED))
        assertEquals(Routes.USAGE, MainActivity.routeForDestination(MainActivity.DESTINATION_USAGE))
        assertEquals(Routes.PLAN, MainActivity.routeForDestination(MainActivity.DESTINATION_PLAN))
        assertEquals(Routes.SETTINGS, MainActivity.routeForDestination(MainActivity.DESTINATION_SETTINGS))
        assertEquals(Routes.EXPORT, MainActivity.routeForDestination(MainActivity.DESTINATION_EXPORT))
        assertEquals(Routes.HOME, MainActivity.routeForDestination(MainActivity.DESTINATION_HOME))
        assertNull(MainActivity.routeForDestination(null))
        assertNull(MainActivity.routeForDestination(""))
        assertNull(MainActivity.routeForDestination("../speed"))
        assertNull(MainActivity.routeForDestination("speed?run=true"))
        assertNull(MainActivity.routeForDestination("arbitrary.route"))
        assertNull(MainActivity.routeForDestination("home\n"))
        assertNull(MainActivity.routeForDestination("speed".repeat(100)))
    }

    @Test
    fun exportedComponentsMatchAuditedAllowlist() {
        val pm = context.packageManager
        val pkg = context.packageName
        val activityInfo = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
        val activities = activityInfo.activities ?: emptyArray()
        val exportedActivities = activities.filter { it.exported }.map { it.name }.toSet()
        assertEquals(setOf(MainActivity::class.java.name), exportedActivities)

        val services = pm.getPackageInfo(pkg, PackageManager.GET_SERVICES).services ?: emptyArray()
        val exportedServices = services.filter { it.exported }.map { it.name }.toSet()
        assertEquals(setOf("com.netnegahban.app.tile.GuardianTileService"), exportedServices)
        val tile = services.first { it.name.endsWith("GuardianTileService") }
        assertEquals("android.permission.BIND_QUICK_SETTINGS_TILE", tile.permission)

        val receivers = pm.getPackageInfo(pkg, PackageManager.GET_RECEIVERS).receivers ?: emptyArray()
        val exportedReceivers = receivers.filter { it.exported }.map { it.name }.toSet()
        assertEquals(setOf("com.netnegahban.app.service.BootReceiver"), exportedReceivers)
        val boot = receivers.first { it.name.endsWith("BootReceiver") }
        assertEquals(android.Manifest.permission.RECEIVE_BOOT_COMPLETED, boot.permission)
        assertTrue(receivers.filter { it.name.contains("Widget") }.none { it.exported })

        val providers = pm.getPackageInfo(pkg, PackageManager.GET_PROVIDERS).providers ?: emptyArray()
        assertTrue(providers.none { it.exported })
    }

    @Test
    fun bootReceiverIgnoresUnexpectedBroadcastActionsWithoutCrashing() {
        val receiver = BootReceiver()
        receiver.onReceive(context, Intent("com.attacker.START_GUARDIAN"))
        receiver.onReceive(context, Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        receiver.onReceive(context, Intent())
    }

    @Test
    fun craftedPingHostsAreRejectedKindlyAndLanTargetsAllowed() {
        assertNull(PingValidation.validateHost("192.168.1.1"))
        assertNull(PingValidation.validateHost("2001:db8::1"))
        assertEquals(TargetError.EMPTY, PingValidation.validateHost("   "))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("user@host"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("host; rm -rf /"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("a".repeat(254)))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("--leading.example"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("bad..host"))
        assertEquals(TargetError.INVALID, PingValidation.validateHost("host\n1.1.1.1"))
    }

    @Test
    fun maliciousImportStringsAreRejectedWithTypedErrors() {
        val settings = ExportSettingsData("PERSIAN", "LATIN", true, listOf(80), true, 23, 7)
        val current = com.netnegahban.app.core.model.ExportBundleData(
            exportedAtMs = 1L,
            tests = emptyList(),
            usageDays = emptyList(),
            plan = null,
            outages = emptyList(),
            diagnoses = emptyList(),
            settings = settings,
        )
        val deep = "[".repeat(2000) + "]".repeat(2000)
        val hugeNumber = "{\"schema\":\"netnegahban.export\",\"version\":1,\"speed_tests\":[{\"timestamp_ms\":999999999999999999999999999999}],\"usage_days\":[],\"outages\":[],\"diagnoses\":[]}"
        val notBundle = "{\"hello\":\"world\"}"
        val oversized = " ".repeat(10 * 1024 * 1024 + 1)
        for (candidate in listOf("", "not json", deep, hugeNumber, notBundle, oversized)) {
            val result = CoreFacade.importBundleJson(candidate, current)
            assertTrue("expected typed error for ${candidate.take(20)}", result is CoreResult.Err)
            assertFalse(result is CoreResult.Ok)
        }
    }
}
