package com.netnegahban.app

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.OnboardingPolicy
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.data.WarningRepository
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.core.platform.SignalRepository
import com.netnegahban.app.core.platform.UsagePlatform
import com.netnegahban.app.ui.i18n.ErrorMessages
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** Stage 30 gap-fill tests: process-death restore, permission revocation and error coverage. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CriticalGapTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun persistedStateSurvivesProcessDeathRecreation() = runBlocking {
        val settings = SettingsRepository(context)
        settings.setLanguage(AppLanguage.RUSSIAN)
        settings.setNumerals(NumeralStyle.PERSIAN)
        settings.completeOnboarding()
        settings.setReduceMotion(true)
        settings.setWeakPhoneMode(WeakPhoneMode.OFF)
        val draft = PlanDraft(
            operatorId = "irancell",
            volumeBytes = 25_000_000_000L,
            rolloverBytes = 2_000_000_000L,
            usedBytes = 4_000_000_000L,
            periodDays = 30,
            elapsedDays = 5,
            nightStartHour = 2,
            nightEndHour = 8,
        )
        PlanRepository(context).save(draft)
        GuardianRepository(context).setEnabled(true)
        try {
            // Brand-new repository instances simulate a fresh process reading persisted storage.
            val restored = SettingsRepository(context).settings.first()
            assertEquals(AppLanguage.RUSSIAN, restored.language)
            assertEquals(NumeralStyle.PERSIAN, restored.numerals)
            assertEquals(false, OnboardingPolicy.shouldShowOnboarding(restored.onboardingVersion))
            assertTrue(restored.reduceMotion)
            assertEquals(WeakPhoneMode.OFF, restored.weakPhoneMode)
            val restoredPlan = PlanRepository(context).draft.first()
            assertEquals("irancell", restoredPlan.operatorId)
            assertEquals(25_000_000_000L, restoredPlan.volumeBytes)
            assertEquals(4_000_000_000L, restoredPlan.usedBytes)
            assertTrue(GuardianRepository(context).current().enabled)
        } finally {
            settings.clear()
            PlanRepository(context).clear()
            WarningRepository(context).clear()
            GuardianRepository(context).clear()
        }
    }

    @Test
    fun revokedPermissionsDegradeHonestlyWithoutCrashing() {
        // Simulate the user revoking usage access and runtime location/notification permissions.
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        Shadows.shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
            AppOpsManager.MODE_IGNORED,
        )
        val snapshot = PermissionPlatform.snapshot(context)
        assertFalse(snapshot.usageAccess)
        assertFalse(snapshot.location)
        val usage = UsagePlatform.query(context, periodDays = 30)
        assertFalse(usage.permissionGranted)
        assertEquals(0L, usage.mobileBytes)
        assertEquals(0L, usage.wifiBytes)
        assertTrue(usage.apps.isEmpty())
        // Signal reader must return a typed degraded sample rather than throw when radio is absent.
        val signal = SignalRepository.read(context)
        assertNotNull(signal.rat)
    }

    @Test
    fun guardianEnableDisableLifecyclePersistsCleanly() = runBlocking {
        val repo = GuardianRepository(context)
        try {
            repo.setEnabled(true)
            assertTrue(GuardianRepository(context).current().enabled)
            repo.setSaverMode(true)
            repo.setQuietHours(23, 7)
            val prefs = GuardianRepository(context).current()
            assertEquals(23, prefs.quietStartHour)
            assertEquals(7, prefs.quietEndHour)
            assertTrue(prefs.saverMode)
            repo.setEnabled(false)
            assertFalse(GuardianRepository(context).current().enabled)
        } finally {
            repo.clear()
        }
    }

    @Test
    fun everyCoreErrorCodeAndKeyMapsToNonBlankPlainMessage() {
        val codes = (1000..1014) + 1099
        for (code in codes) {
            val res = ErrorMessages.stringResForCode(code)
            assertTrue("code $code has no string", res != 0)
            assertTrue("code $code text blank", context.getString(res).isNotBlank())
        }
        assertEquals(R.string.speed_error_unknown, ErrorMessages.stringResForCode(1099))
        val keys = listOf(
            "error.native_load", "error.no_network", "error.dns_failure", "error.timeout",
            "error.server_unreachable", "error.server_refused", "error.captive_portal",
            "error.permission_missing", "error.unsupported", "error.rate_limited_local",
            "error.import_not_bundle", "error.import_newer_version", "error.import_corrupt",
            "error.import_too_large", "error.cancelled",
        )
        for (key in keys) {
            val res = ErrorMessages.stringResForKey(key)
            assertTrue("key $key has no string", res != 0)
            assertTrue("key $key text blank", context.getString(res).isNotBlank())
        }
        assertEquals(R.string.speed_error_unknown, ErrorMessages.stringResForKey("error.unknown_future"))
    }
}
