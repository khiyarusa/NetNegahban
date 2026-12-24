package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Calendar
import java.util.TimeZone

data class GuardianPrefs(
    val enabled: Boolean = false,
    val saverMode: Boolean = true,
    val qualityAlerts: Boolean = false,
    val dailySummary: Boolean = false,
    val lastHeartbeatMs: Long = 0L,
    val wakeCount: Int = 0,
    val localChecks: Int = 0,
    val networkProbeBytes: Long = 0L,
    val dayKey: Long = 0L,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 7,
    val fallbackOnly: Boolean = false,
    val lastQualityAlertMs: Long = 0L,
    val lastSummaryDayKey: Long = 0L,
)

/** Inputs to the Rust sampling policy; kept in one place so foreground and worker paths agree. */
data class GuardianState(
    val screenOn: Boolean,
    val charging: Boolean,
    val batterySaver: Boolean,
    val lowBattery: Boolean,
    val weakPhone: Boolean,
    val roaming: Boolean,
    val saverMode: Boolean,
    val quietStartHour: Int,
    val quietEndHour: Int,
    val nowHour: Int,
)

data class MonitorPolicyData(
    val nextCheckMs: Long,
    val maxLocalSamplesPerDay: Int,
    val localSampleAllowed: Boolean,
    val networkProbeBudgetBytes: Long,
    val alertsPaused: Boolean,
)

enum class GuardianHealth {
    OFF,
    ACTIVE,
    STALE,
    FALLBACK,
}

object GuardianHealthPolicy {
    const val DEFAULT_STALE_AFTER_MS = 4 * 60 * 60 * 1000L
    private val tehran: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    fun assess(
        prefs: GuardianPrefs,
        nowMs: Long,
        staleAfterMs: Long = DEFAULT_STALE_AFTER_MS,
    ): GuardianHealth = when {
        !prefs.enabled -> GuardianHealth.OFF
        prefs.fallbackOnly -> GuardianHealth.FALLBACK
        prefs.lastHeartbeatMs <= 0L || nowMs < prefs.lastHeartbeatMs ||
            nowMs - prefs.lastHeartbeatMs > staleAfterMs -> GuardianHealth.STALE
        else -> GuardianHealth.ACTIVE
    }

    /** Local day key on Asia/Tehran so daily budgets reset with the operator's cycle. */
    fun dayKey(nowMs: Long): Long {
        val cal = Calendar.getInstance(tehran).apply { timeInMillis = nowMs }
        return cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)
    }
}

data class GuardianDailyCounters(
    val dayKey: Long,
    val wakeCount: Int,
    val localChecks: Int,
)

object GuardianDayPolicy {
    /** Counters from a previous day are shown as zero so the daily cap can reset. */
    fun counters(prefs: GuardianPrefs, nowMs: Long): GuardianDailyCounters {
        val today = GuardianHealthPolicy.dayKey(nowMs)
        return if (prefs.dayKey == today) {
            GuardianDailyCounters(today, prefs.wakeCount.coerceAtLeast(0), prefs.localChecks.coerceAtLeast(0))
        } else {
            GuardianDailyCounters(today, 0, 0)
        }
    }

    fun samplesToday(prefs: GuardianPrefs, nowMs: Long): Int = counters(prefs, nowMs).localChecks
}

object GuardianAlertPolicy {
    const val QUALITY_ALERT_COOLDOWN_MS = 4 * 60 * 60 * 1000L

    fun shouldQualityAlert(
        connected: Boolean,
        validated: Boolean,
        captivePortal: Boolean,
        lastAlertMs: Long,
        nowMs: Long,
    ): Boolean {
        val degraded = connected && (captivePortal || !validated)
        val cooled = lastAlertMs <= 0L || nowMs < lastAlertMs ||
            nowMs - lastAlertMs >= QUALITY_ALERT_COOLDOWN_MS
        return degraded && cooled
    }

    fun shouldDailySummary(
        enabled: Boolean,
        alertsPaused: Boolean,
        lastSummaryDayKey: Long,
        todayKey: Long,
        nowHour: Int,
    ): Boolean = enabled && !alertsPaused && lastSummaryDayKey != todayKey && nowHour >= 8
}

private val Context.guardianDataStore by preferencesDataStore(name = "netnegahban_guardian")

private object GuardianKeys {
    val ENABLED = booleanPreferencesKey("enabled")
    val SAVER = booleanPreferencesKey("saver_mode")
    val QUALITY = booleanPreferencesKey("quality_alerts")
    val DAILY = booleanPreferencesKey("daily_summary")
    val HEARTBEAT = longPreferencesKey("heartbeat")
    val WAKE_COUNT = intPreferencesKey("wake_count")
    val LOCAL_CHECKS = intPreferencesKey("local_checks")
    val PROBE_BYTES = longPreferencesKey("network_probe_bytes")
    val DAY_KEY = longPreferencesKey("day_key")
    val QUIET_START = intPreferencesKey("quiet_start")
    val QUIET_END = intPreferencesKey("quiet_end")
    val FALLBACK = booleanPreferencesKey("fallback_only")
    val LAST_QUALITY_ALERT = longPreferencesKey("last_quality_alert")
    val LAST_SUMMARY_DAY = longPreferencesKey("last_summary_day")
}

class GuardianRepository(private val context: Context) {
    val prefs: Flow<GuardianPrefs> = context.guardianDataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { p ->
            GuardianPrefs(
                enabled = p[GuardianKeys.ENABLED] ?: false,
                saverMode = p[GuardianKeys.SAVER] ?: true,
                qualityAlerts = p[GuardianKeys.QUALITY] ?: false,
                dailySummary = p[GuardianKeys.DAILY] ?: false,
                lastHeartbeatMs = p[GuardianKeys.HEARTBEAT] ?: 0L,
                wakeCount = p[GuardianKeys.WAKE_COUNT] ?: 0,
                localChecks = p[GuardianKeys.LOCAL_CHECKS] ?: 0,
                networkProbeBytes = p[GuardianKeys.PROBE_BYTES] ?: 0L,
                dayKey = p[GuardianKeys.DAY_KEY] ?: 0L,
                quietStartHour = (p[GuardianKeys.QUIET_START] ?: 23).coerceIn(0, 23),
                quietEndHour = (p[GuardianKeys.QUIET_END] ?: 7).coerceIn(0, 23),
                fallbackOnly = p[GuardianKeys.FALLBACK] ?: false,
                lastQualityAlertMs = p[GuardianKeys.LAST_QUALITY_ALERT] ?: 0L,
                lastSummaryDayKey = p[GuardianKeys.LAST_SUMMARY_DAY] ?: 0L,
            )
        }

    suspend fun current(): GuardianPrefs = prefs.first()

    /** Turning the guardian on always retries the foreground path before falling back. */
    suspend fun setEnabled(enabled: Boolean) = context.guardianDataStore.edit {
        it[GuardianKeys.ENABLED] = enabled
        if (enabled) it[GuardianKeys.FALLBACK] = false
    }

    suspend fun setSaverMode(enabled: Boolean) = context.guardianDataStore.edit {
        it[GuardianKeys.SAVER] = enabled
    }

    suspend fun setQualityAlerts(enabled: Boolean) = context.guardianDataStore.edit {
        it[GuardianKeys.QUALITY] = enabled
    }

    suspend fun setDailySummary(enabled: Boolean) = context.guardianDataStore.edit {
        it[GuardianKeys.DAILY] = enabled
    }

    suspend fun setQuietHours(startHour: Int, endHour: Int) = context.guardianDataStore.edit {
        it[GuardianKeys.QUIET_START] = startHour.coerceIn(0, 23)
        it[GuardianKeys.QUIET_END] = endHour.coerceIn(0, 23)
    }

    suspend fun setFallbackOnly(enabled: Boolean) = context.guardianDataStore.edit {
        it[GuardianKeys.FALLBACK] = enabled
    }

    /**
     * Records one local-only check. Daily counters roll over at Tehran midnight and
     * background network probe bytes stay exactly zero (the guardian never probes the network).
     */
    suspend fun recordLocalCheck(nowMs: Long) {
        val today = GuardianHealthPolicy.dayKey(nowMs)
        context.guardianDataStore.edit { p ->
            val sameDay = (p[GuardianKeys.DAY_KEY] ?: 0L) == today
            val wake = if (sameDay) (p[GuardianKeys.WAKE_COUNT] ?: 0) else 0
            val checks = if (sameDay) (p[GuardianKeys.LOCAL_CHECKS] ?: 0) else 0
            p[GuardianKeys.DAY_KEY] = today
            p[GuardianKeys.HEARTBEAT] = nowMs
            p[GuardianKeys.WAKE_COUNT] = wake + 1
            p[GuardianKeys.LOCAL_CHECKS] = checks + 1
            p[GuardianKeys.PROBE_BYTES] = 0L
        }
    }

    suspend fun markQualityAlert(nowMs: Long) = context.guardianDataStore.edit {
        it[GuardianKeys.LAST_QUALITY_ALERT] = nowMs
    }

    suspend fun markSummary(dayKey: Long) = context.guardianDataStore.edit {
        it[GuardianKeys.LAST_SUMMARY_DAY] = dayKey
    }

    suspend fun clear() {
        context.guardianDataStore.edit { it.clear() }
    }
}
