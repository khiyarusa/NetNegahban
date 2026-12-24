package com.netnegahban.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.ConnectionSnapshotCache
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.tile.GuardianTileService
import com.netnegahban.app.ui.Routes
import com.netnegahban.app.widget.TileContent
import com.netnegahban.app.widget.WidgetIntents
import com.netnegahban.app.widget.WidgetRingRenderer
import com.netnegahban.app.widget.WidgetStateMapper
import com.netnegahban.app.widget.WidgetUpdatePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class WidgetPolicyTest {
    @Test
    fun periodicScheduleHonoursSystemFloorAndEventCoalescing() {
        assertTrue(WidgetUpdatePolicy.PERIODIC_MINUTES >= 30L)
        assertTrue(WidgetUpdatePolicy.MIN_EVENT_INTERVAL_MS >= 60_000L)
        assertTrue(WidgetUpdatePolicy.shouldEmit(0L, 1_000L, force = false))
        assertTrue(WidgetUpdatePolicy.shouldEmit(1_000L, 2_000L, force = true))
        assertFalse(WidgetUpdatePolicy.shouldEmit(1_000L, 30_000L, force = false))
        assertTrue(WidgetUpdatePolicy.shouldEmit(1_000L, 1_000L + WidgetUpdatePolicy.MIN_EVENT_INTERVAL_MS, false))
        assertTrue(WidgetUpdatePolicy.shouldEmit(2_000L, 1_000L, false))
    }

    @Test
    fun stalenessLabelsOldAndMissingData() {
        assertTrue(WidgetUpdatePolicy.isStale(0L, 10_000L))
        assertFalse(WidgetUpdatePolicy.isStale(10_000L, 10_000L + 30 * 60_000L))
        assertTrue(WidgetUpdatePolicy.isStale(10_000L, 10_000L + 61 * 60_000L))
        assertEquals(15, WidgetUpdatePolicy.ageMinutes(1_000L, 1_000L + 15 * 60_000L + 30_000L))
        assertEquals(0, WidgetUpdatePolicy.ageMinutes(0L, 50_000L))
    }

    @Test
    fun ringDirectionFollowsLocaleAndClampsFraction() {
        assertEquals(180.0, WidgetRingRenderer.sweepDegrees(0.5f, rtl = false).toDouble(), 0.001)
        assertEquals(-180.0, WidgetRingRenderer.sweepDegrees(0.5f, rtl = true).toDouble(), 0.001)
        assertEquals(360.0, WidgetRingRenderer.sweepDegrees(2f, rtl = false).toDouble(), 0.001)
        assertEquals(0.0, WidgetRingRenderer.sweepDegrees(-1f, rtl = true).toDouble(), 0.001)
    }

    @Test
    fun tileNeverStartsTrafficAndReflectsOfflineGuardianAndRemaining() {
        val offline = WidgetStateMapper.tileContent(offline = true, guardianEnabled = true, remainingText = "2 GB")
        assertEquals(TileContent(active = false, subtitleRes = R.string.tile_offline), offline)
        val remaining = WidgetStateMapper.tileContent(false, true, "2 GB")
        assertTrue(remaining.active)
        assertEquals(R.string.tile_remaining, remaining.subtitleRes)
        assertEquals("2 GB", remaining.remainingArg)
        val guardian = WidgetStateMapper.tileContent(false, true, null)
        assertEquals(R.string.tile_guardian_on, guardian.subtitleRes)
        assertNull(guardian.remainingArg)
        val idle = WidgetStateMapper.tileContent(false, false, null)
        assertEquals(R.string.tile_idle, idle.subtitleRes)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetRobolectricTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun widgetDeepLinksRouteToTheRightScreens() {
        val speed = shadowOf(WidgetIntents.open(context, MainActivity.DESTINATION_SPEED, 2203)).savedIntent
        assertEquals(MainActivity.DESTINATION_SPEED, speed.getStringExtra(MainActivity.EXTRA_DESTINATION))
        val usage = shadowOf(WidgetIntents.open(context, MainActivity.DESTINATION_USAGE, 2201)).savedIntent
        assertEquals(MainActivity.DESTINATION_USAGE, usage.getStringExtra(MainActivity.EXTRA_DESTINATION))
        val plan = shadowOf(WidgetIntents.open(context, MainActivity.DESTINATION_PLAN, 2204)).savedIntent
        assertEquals(MainActivity.DESTINATION_PLAN, plan.getStringExtra(MainActivity.EXTRA_DESTINATION))

        assertEquals(Routes.SPEED, MainActivity.routeForDestination(MainActivity.DESTINATION_SPEED))
        assertEquals(Routes.USAGE, MainActivity.routeForDestination(MainActivity.DESTINATION_USAGE))
        assertEquals(Routes.PLAN, MainActivity.routeForDestination(MainActivity.DESTINATION_PLAN))
        assertEquals(Routes.SETTINGS, MainActivity.routeForDestination(MainActivity.DESTINATION_SETTINGS))
        assertEquals(Routes.HOME, MainActivity.routeForDestination(MainActivity.DESTINATION_HOME))
        assertNull(MainActivity.routeForDestination("bogus"))
        assertNull(MainActivity.routeForDestination(null))
    }

    @Test
    fun connectionSnapshotCacheRoundTripsAndRejectsEmpty() {
        context.getSharedPreferences("netnegahban_connection_cache", Context.MODE_PRIVATE)
            .edit().clear().commit()
        assertNull(ConnectionSnapshotCache.load(context))
        val snapshot = ConnectionSnapshot(
            transport = Transport.WIFI,
            operatorName = "Irancell",
            rat = Rat.LTE_4G,
            quality = SignalQuality.GOOD,
        )
        ConnectionSnapshotCache.save(context, snapshot, 123_456L)
        val loaded = ConnectionSnapshotCache.load(context)!!
        assertEquals(Transport.WIFI, loaded.transport)
        assertEquals("Irancell", loaded.operatorName)
        assertEquals(Rat.LTE_4G, loaded.rat)
        assertEquals(SignalQuality.GOOD, loaded.quality)
        assertEquals(123_456L, loaded.updatedAtMs)
    }

    @Test
    fun widgetStringSemanticsStayNonEmptyInAllLocales() {
        val locales = listOf("fa", "en", "ru")
        for (tag in locales) {
            val config = android.content.res.Configuration(context.resources.configuration)
            config.setLocale(java.util.Locale(tag))
            val localized = context.createConfigurationContext(config)
            val quality = localized.getString(WidgetStateMapper.qualityRes(SignalQuality.POOR))
            val rat = localized.getString(WidgetStateMapper.ratRes(Rat.NR_5G)!!)
            val transport = localized.getString(WidgetStateMapper.transportRes("wifi"))
            assertTrue(quality.isNotBlank())
            assertTrue(rat.isNotBlank())
            assertTrue(transport.isNotBlank())
            assertTrue(localized.getString(R.string.widget_plan_title).isNotBlank())
            assertTrue(localized.getString(R.string.tile_label).isNotBlank())
        }
        assertNull(WidgetStateMapper.ratRes(Rat.UNKNOWN))
        assertTrue(GuardianTileService::class.java.name.isNotBlank())
    }
}
