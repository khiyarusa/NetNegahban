package com.netnegahban.app.service

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.telephony.TelephonyManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.netnegahban.app.core.data.GuardianHealth
import com.netnegahban.app.core.data.GuardianHealthPolicy
import com.netnegahban.app.core.data.GuardianPrefs
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.GuardianState
import com.netnegahban.app.core.data.MonitorPolicyData
import com.netnegahban.app.core.ffi.CoreFacade
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class GuardianPlatformState(
    val screenOn: Boolean,
    val charging: Boolean,
    val batterySaver: Boolean,
    val lowBattery: Boolean,
    val weakPhone: Boolean,
    val roaming: Boolean,
    val transport: String,
    val foregroundAllowed: Boolean,
    /** Android 15 blocks dataSync FGS launches from BOOT_COMPLETED; use WorkManager instead. */
    val bootForegroundAllowed: Boolean = true,
)

/** Small injectable platform seam: service and fallback scheduling are unit-testable. */
interface GuardianPlatform {
    fun snapshot(): GuardianPlatformState
}

object GuardianTransportResolver {
    fun fromCapabilities(
        hasNetwork: Boolean,
        hasWifi: Boolean,
        hasCellular: Boolean,
        hasEthernet: Boolean,
    ): String = when {
        !hasNetwork -> "none"
        hasWifi -> "wifi"
        hasCellular -> "mobile"
        hasEthernet -> "ethernet"
        else -> "unknown"
    }
}

class AndroidGuardianPlatform(private val context: Context) : GuardianPlatform {
    override fun snapshot(): GuardianPlatformState {
        val power = context.getSystemService(PowerManager::class.java)
        val battery = context.getSystemService(BatteryManager::class.java)
        val activity = context.getSystemService(ActivityManager::class.java)
        val telephony = context.getSystemService(TelephonyManager::class.java)
        val connectivity = context.getSystemService(ConnectivityManager::class.java)

        val screenOn = runCatching { power?.isInteractive == true }.getOrDefault(true)
        val charging = runCatching { battery?.isCharging == true }.getOrDefault(false)
        val batterySaver = runCatching { power?.isPowerSaveMode == true }.getOrDefault(false)
        val level = runCatching {
            battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        }.getOrDefault(-1)
        val lowBattery = level in 0..15
        val weakPhone = runCatching { activity?.isLowRamDevice == true }.getOrDefault(false)
        val roaming = runCatching { telephony?.isNetworkRoaming == true }.getOrDefault(false)
        val transport = runCatching {
            val active = connectivity?.activeNetwork
            val caps = active?.let { connectivity.getNetworkCapabilities(it) }
            GuardianTransportResolver.fromCapabilities(
                hasNetwork = caps != null,
                hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
                hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
            )
        }.getOrDefault("unknown")

        return GuardianPlatformState(
            screenOn = screenOn,
            charging = charging,
            batterySaver = batterySaver,
            lowBattery = lowBattery,
            weakPhone = weakPhone,
            roaming = roaming,
            transport = transport,
            foregroundAllowed = true,
            bootForegroundAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM,
        )
    }
}

enum class GuardianMode {
    OFF,
    FOREGROUND,
    FALLBACK,
}

/** Pure check results used by local checks; kept separate so alert thresholds are testable. */
data class GuardianLocalNetState(
    val connected: Boolean,
    val transport: String,
    val validated: Boolean,
    val captivePortal: Boolean,
)

object GuardianController {
    const val FALLBACK_WORK_NAME = "guardian_fallback_periodic"

    fun policy(
        prefs: GuardianPrefs,
        platform: GuardianPlatformState,
        nowHour: Int,
        samplesToday: Int,
    ): MonitorPolicyData? = CoreFacade.computeMonitorPolicy(
        input = GuardianState(
            screenOn = platform.screenOn,
            charging = platform.charging,
            batterySaver = platform.batterySaver,
            lowBattery = platform.lowBattery,
            weakPhone = platform.weakPhone,
            roaming = platform.roaming,
            saverMode = prefs.saverMode,
            quietStartHour = prefs.quietStartHour,
            quietEndHour = prefs.quietEndHour,
            nowHour = nowHour,
        ),
        transport = platform.transport,
        samplesToday = samplesToday,
    )

    /** Pure routing decision: Android 15 boot avoids dataSync FGS and uses WorkManager. */
    fun mode(
        prefs: GuardianPrefs,
        platform: GuardianPlatformState,
        fromBoot: Boolean = false,
    ): GuardianMode = when {
        !prefs.enabled -> GuardianMode.OFF
        prefs.fallbackOnly -> GuardianMode.FALLBACK
        !platform.foregroundAllowed -> GuardianMode.FALLBACK
        fromBoot && !platform.bootForegroundAllowed -> GuardianMode.FALLBACK
        else -> GuardianMode.FOREGROUND
    }

    fun shouldUseForeground(prefs: GuardianPrefs, platform: GuardianPlatformState): Boolean =
        mode(prefs, platform) == GuardianMode.FOREGROUND

    fun health(prefs: GuardianPrefs, nowMs: Long): GuardianHealth =
        GuardianHealthPolicy.assess(prefs, nowMs)

    /**
     * Syncs the OS-side runner with the user's opt-in. Returns the effective mode so the
     * caller can persist fallback state when a start was refused by the platform.
     */
    fun sync(
        context: Context,
        prefs: GuardianPrefs,
        platform: GuardianPlatformState,
        fromBoot: Boolean = false,
    ): GuardianMode = when (mode(prefs, platform, fromBoot)) {
        GuardianMode.OFF -> {
            runCatching { GuardianService.stop(context) }
            cancelFallback(context)
            GuardianMode.OFF
        }
        GuardianMode.FOREGROUND -> {
            if (GuardianService.start(context)) {
                cancelFallback(context)
                GuardianMode.FOREGROUND
            } else {
                scheduleFallback(context)
                GuardianMode.FALLBACK
            }
        }
        GuardianMode.FALLBACK -> {
            runCatching { GuardianService.stop(context) }
            scheduleFallback(context)
            GuardianMode.FALLBACK
        }
    }

    /** Called when the app opens or at boot so an enabled guardian is restarted honestly. */
    suspend fun syncEnabled(context: Context, fromBoot: Boolean = false): GuardianMode {
        val repo = GuardianRepository(context)
        val prefs = repo.current()
        if (!prefs.enabled) return GuardianMode.OFF
        val platform = AndroidGuardianPlatform(context).snapshot()
        val mode = sync(context, prefs, platform, fromBoot)
        if (mode == GuardianMode.FALLBACK && !prefs.fallbackOnly) {
            repo.setFallbackOnly(true)
        }
        return mode
    }

    private fun scheduleFallback(context: Context) {
        val request = PeriodicWorkRequestBuilder<GuardianFallbackWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                FALLBACK_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }

    private fun cancelFallback(context: Context) {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(FALLBACK_WORK_NAME) }
    }

    fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
