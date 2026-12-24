package com.netnegahban.app

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.DiagnosisHistoryStore
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.OnboardingPolicy
import com.netnegahban.app.core.data.OutageArchiveStore
import com.netnegahban.app.core.data.OutageStore
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.data.SpeedHistorySkeleton
import com.netnegahban.app.core.data.UsageDayRecord
import com.netnegahban.app.core.data.UsageHistoryStore
import com.netnegahban.app.core.data.WarningRepository
import com.netnegahban.app.core.data.WipeInventory
import com.netnegahban.app.core.data.WipeManager
import com.netnegahban.app.core.model.ExportDiagnosisData
import com.netnegahban.app.core.model.OutageEpisodeData
import com.netnegahban.app.core.model.OutageSampleData
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun manifestPermissionSnapshotMatchesAuditedList() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val actual = (info.requestedPermissions ?: emptyArray()).toSet()
        val expected = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.PACKAGE_USAGE_STATS",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.WAKE_LOCK",
            "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
        )
        assertEquals(expected, actual)
        assertFalse(actual.contains("android.permission.ACCESS_BACKGROUND_LOCATION"))
        assertFalse(actual.contains("android.permission.READ_SMS"))
        assertFalse(actual.contains("android.permission.CAMERA"))
        assertFalse(actual.contains("android.permission.RECORD_AUDIO"))
    }

    @Test
    fun seededDataWipesToEmptyAndResetsOnboarding() = runBlocking {
        val settings = SettingsRepository(context)
        settings.setLanguage(AppLanguage.ENGLISH)
        settings.setNumerals(NumeralStyle.PERSIAN)
        settings.completeOnboarding()
        settings.setReduceMotion(true)
        PlanRepository(context).save(
            PlanDraft(operatorId = "irancell", volumeBytes = 20_000_000_000L, usedBytes = 5_000_000_000L, periodDays = 30, elapsedDays = 4),
        )
        WarningRepository(context).setEnabled(false)
        SpeedHistorySkeleton(context).append(
            SpeedResult(
                serverId = "cloudflare",
                serverCity = "تهران",
                downloadBps = 42_000_000L,
                samples = 12,
                bytesUsed = 5_000_000L,
                durationMs = 8_000L,
                confidence = ResultConfidence.HIGH,
                connectionsPeak = 4,
            ),
        )
        UsageHistoryStore(context).record(UsageDayRecord(20_000L, 1_000_000L, 2_000_000L))
        OutageStore(context).append(OutageSampleData(1_000L, true, false, false, false, true))
        DiagnosisHistoryStore(context).append(ExportDiagnosisData(2_000L, false, "packet_loss", listOf("packet_loss"), "wifi"))
        OutageArchiveStore(context).replaceAll(listOf(OutageEpisodeData("e1", "internet_loss", 100L, 200L, false)))
        val guardian = GuardianRepository(context)
        guardian.setEnabled(true)
        guardian.recordLocalCheck(3_000L)

        val before = WipeManager.inventory(context)
        assertTrue(before.tests >= 1)
        assertTrue(before.usageDays >= 1)
        assertTrue(before.planConfigured)
        assertTrue(before.outages >= 1)
        assertTrue(before.diagnoses >= 1)
        assertTrue(before.guardianEnabled)
        assertFalse(before.warningsEnabled)
        assertTrue(before.customLanguage)

        val result = WipeManager.wipe(context)
        assertNotNull(result)
        val after = WipeManager.inventory(context)
        assertTrue(after.isEmpty)
        assertEquals(WipeInventory(), after)

        val clearedSettings = SettingsRepository(context).settings.first()
        assertEquals(AppLanguage.SYSTEM, clearedSettings.language)
        assertEquals(NumeralStyle.LATIN, clearedSettings.numerals)
        assertTrue(OnboardingPolicy.shouldShowOnboarding(clearedSettings.onboardingVersion))
        assertFalse(clearedSettings.reduceMotion)
        assertFalse(dataWipeGuardianEnabled())
    }

    private suspend fun dataWipeGuardianEnabled(): Boolean =
        GuardianRepository(context).current().enabled

    @Test
    fun freshInventoryIsAlreadyEmpty() {
        val fresh = WipeInventory()
        assertTrue(fresh.isEmpty)
    }
}

