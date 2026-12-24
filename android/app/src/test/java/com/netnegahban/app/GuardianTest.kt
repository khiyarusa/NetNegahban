package com.netnegahban.app

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.GuardianAlertPolicy
import com.netnegahban.app.core.data.GuardianDayPolicy
import com.netnegahban.app.core.data.GuardianHealth
import com.netnegahban.app.core.data.GuardianHealthPolicy
import com.netnegahban.app.core.data.GuardianPrefs
import com.netnegahban.app.core.data.GuardianState
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.service.GuardianController
import com.netnegahban.app.service.GuardianMode
import com.netnegahban.app.service.GuardianNotifier
import com.netnegahban.app.service.GuardianPlatformState
import com.netnegahban.app.service.GuardianTransportResolver
import com.netnegahban.app.service.OemGuidance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

class GuardianTest {
    private fun state(
        screenOn: Boolean = true,
        charging: Boolean = false,
        batterySaver: Boolean = false,
        lowBattery: Boolean = false,
        weakPhone: Boolean = false,
        roaming: Boolean = false,
    ) = GuardianState(
        screenOn = screenOn,
        charging = charging,
        batterySaver = batterySaver,
        lowBattery = lowBattery,
        weakPhone = weakPhone,
        roaming = roaming,
        saverMode = true,
        quietStartHour = 23,
        quietEndHour = 7,
        nowHour = 12,
    )

    @Test
    fun rustPolicyCapsLocalChecksAndForbidsBackgroundNetworkProbes() {
        val active = CoreFacade.computeMonitorPolicy(state(screenOn = false), "wifi", samplesToday = 3)!!
        assertEquals(30 * 60_000L, active.nextCheckMs)
        assertEquals(96, active.maxLocalSamplesPerDay)
        assertTrue(active.localSampleAllowed)
        assertEquals(0L, active.networkProbeBudgetBytes)
        assertFalse(active.alertsPaused)

        val capped = CoreFacade.computeMonitorPolicy(state(), "wifi", samplesToday = 96)!!
        assertFalse(capped.localSampleAllowed)
        assertEquals(6 * 60 * 60_000L, capped.nextCheckMs)

        val quiet = CoreFacade.computeMonitorPolicy(
            state().copy(nowHour = 1),
            "wifi",
            samplesToday = 0,
        )!!
        assertTrue(quiet.alertsPaused)
        assertTrue(quiet.localSampleAllowed)

        val saver = CoreFacade.computeMonitorPolicy(state(batterySaver = true), "mobile", samplesToday = 0)!!
        assertTrue(saver.alertsPaused)
        assertEquals(60 * 60_000L, saver.nextCheckMs)
        assertEquals(0L, saver.networkProbeBudgetBytes)
    }

    @Test
    fun healthDetectsKilledServiceFallbackAndOff() {
        val base = GuardianPrefs(enabled = true, lastHeartbeatMs = 1_000_000L)
        assertEquals(GuardianHealth.OFF, GuardianHealthPolicy.assess(base.copy(enabled = false), 1_000_000L))
        assertEquals(GuardianHealth.ACTIVE, GuardianHealthPolicy.assess(base, 1_000_000L + 60_000L))
        assertEquals(GuardianHealth.STALE, GuardianHealthPolicy.assess(base, 1_000_000L + 5 * 60 * 60 * 1000L))
        assertEquals(
            GuardianHealth.FALLBACK,
            GuardianHealthPolicy.assess(base.copy(fallbackOnly = true), 1_000_000L),
        )
    }

    @Test
    fun dailyCountersRollOverAtTehranMidnight() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val morning = Calendar.getInstance(tz).apply {
            set(2025, Calendar.MARCH, 21, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val nextMorning = morning + 24 * 60 * 60 * 1000L
        val prefs = GuardianPrefs(
            enabled = true,
            dayKey = GuardianHealthPolicy.dayKey(morning),
            wakeCount = 12,
            localChecks = 10,
        )
        val sameDay = GuardianDayPolicy.counters(prefs, morning + 60_000L)
        assertEquals(12, sameDay.wakeCount)
        assertEquals(10, sameDay.localChecks)
        assertEquals(10, GuardianDayPolicy.samplesToday(prefs, morning + 60_000L))

        val rolled = GuardianDayPolicy.counters(prefs, nextMorning)
        assertEquals(0, rolled.wakeCount)
        assertEquals(0, rolled.localChecks)
        assertEquals(0, GuardianDayPolicy.samplesToday(prefs, nextMorning))
    }

    @Test
    fun alertPolicyHonoursCooldownAndQuietPause() {
        assertTrue(GuardianAlertPolicy.shouldQualityAlert(true, false, false, 0L, 10_000L))
        assertTrue(GuardianAlertPolicy.shouldQualityAlert(true, false, true, 0L, 10_000L))
        assertFalse(GuardianAlertPolicy.shouldQualityAlert(true, true, false, 0L, 10_000L))
        assertFalse(GuardianAlertPolicy.shouldQualityAlert(false, false, false, 0L, 10_000L))
        assertFalse(GuardianAlertPolicy.shouldQualityAlert(true, false, false, 10_000L, 10_000L + 60_000L))
        assertTrue(
            GuardianAlertPolicy.shouldQualityAlert(
                true,
                false,
                false,
                10_000L,
                10_000L + GuardianAlertPolicy.QUALITY_ALERT_COOLDOWN_MS,
            ),
        )
        assertTrue(GuardianAlertPolicy.shouldDailySummary(true, false, 0L, 500L, 8))
        assertFalse(GuardianAlertPolicy.shouldDailySummary(true, true, 0L, 500L, 8))
        assertFalse(GuardianAlertPolicy.shouldDailySummary(true, false, 500L, 500L, 8))
        assertFalse(GuardianAlertPolicy.shouldDailySummary(true, false, 0L, 500L, 7))
    }

    @Test
    fun controllerRoutesBootOnAndroid15ToFallbackNotForeground() {
        val prefs = GuardianPrefs(enabled = true)
        val modern = GuardianPlatformState(
            screenOn = true,
            charging = false,
            batterySaver = false,
            lowBattery = false,
            weakPhone = false,
            roaming = false,
            transport = "wifi",
            foregroundAllowed = true,
            bootForegroundAllowed = false,
        )
        assertEquals(GuardianMode.FOREGROUND, GuardianController.mode(prefs, modern))
        assertEquals(GuardianMode.FALLBACK, GuardianController.mode(prefs, modern, fromBoot = true))
        assertEquals(
            GuardianMode.FALLBACK,
            GuardianController.mode(prefs.copy(fallbackOnly = true), modern),
        )
        assertEquals(
            GuardianMode.OFF,
            GuardianController.mode(prefs.copy(enabled = false), modern),
        )
        assertEquals(
            GuardianMode.FALLBACK,
            GuardianController.mode(prefs, modern.copy(foregroundAllowed = false)),
        )
    }

    @Test
    fun transportResolverOemBrandAndOutageMappingAreHonest() {
        assertEquals("none", GuardianTransportResolver.fromCapabilities(false, false, false, false))
        assertEquals("wifi", GuardianTransportResolver.fromCapabilities(true, true, true, false))
        assertEquals("mobile", GuardianTransportResolver.fromCapabilities(true, false, true, false))
        assertEquals("ethernet", GuardianTransportResolver.fromCapabilities(true, false, false, true))
        assertEquals("unknown", GuardianTransportResolver.fromCapabilities(true, false, false, false))

        assertEquals("xiaomi", OemGuidance.brand("Xiaomi"))
        assertEquals("xiaomi", OemGuidance.brand("POCO"))
        assertEquals("samsung", OemGuidance.brand("samsung"))
        assertEquals("huawei", OemGuidance.brand("HONOR"))
        assertEquals("generic", OemGuidance.brand("Google"))

        val lost = com.netnegahban.app.service.GuardianConnectivity.toOutageSample(
            com.netnegahban.app.service.GuardianLocalNetState(false, "none", false, false),
            1_000L,
        )
        assertTrue(lost.transportNone)
        assertFalse(lost.foreground)
        val captive = com.netnegahban.app.service.GuardianConnectivity.toOutageSample(
            com.netnegahban.app.service.GuardianLocalNetState(true, "wifi", false, true),
            2_000L,
        )
        assertFalse(captive.transportNone)
        assertTrue(captive.captivePortal)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR")
class GuardianNotificationTest {
    @Test
    fun persistentStatusNotificationIsQuietAndUsesPlanRemaining() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val body = "باقی‌مانده بسته: ۲ گیگابایت"
        val notification = GuardianNotifier.status(context, running = true, body = body)
        assertEquals(
            context.getString(R.string.guardian_notification_title),
            notification.extras.getString(Notification.EXTRA_TITLE),
        )
        assertEquals(body, notification.extras.getString(Notification.EXTRA_TEXT))
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(GuardianNotifier.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_MIN, channel.importance)
        assertFalse(channel.canShowBadge())
        assertNotNull(manager.getNotificationChannel(GuardianNotifier.CHANNEL_ALERTS))
    }
}
