package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

data class WarningPrefs(
    val enabled: Boolean = true,
    val thresholds: Set<Int> = setOf(50, 80, 90, 100),
    val paceWarning: Boolean = true,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 7,
    val alreadyWarned: Set<Int> = emptySet(),
    val paceWarned: Boolean = false,
    val lastCheckEpochMs: Long = 0L,
) {
    fun toggleThreshold(percent: Int): WarningPrefs {
        val next = if (percent in thresholds) thresholds - percent else thresholds + percent
        return copy(thresholds = if (next.isEmpty()) thresholds else next)
    }
}

private val Context.warningDataStore by preferencesDataStore(name = "netnegahban_plan_warnings")

private object WarningKeys {
    val ENABLED = booleanPreferencesKey("enabled")
    val THRESHOLDS = stringPreferencesKey("thresholds")
    val PACE = booleanPreferencesKey("pace_warning")
    val QUIET_START = intPreferencesKey("quiet_start")
    val QUIET_END = intPreferencesKey("quiet_end")
    val WARNED = stringPreferencesKey("already_warned")
    val PACE_WARNED = booleanPreferencesKey("pace_warned")
    val LAST_CHECK = longPreferencesKey("last_check_epoch_ms")
    val PLAN_KEY = stringPreferencesKey("plan_key")
}

class WarningRepository(private val context: Context) {
    val prefs: Flow<WarningPrefs> = context.warningDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { p ->
            WarningPrefs(
                enabled = p[WarningKeys.ENABLED] ?: true,
                thresholds = (p[WarningKeys.THRESHOLDS] ?: "50,80,90,100")
                    .split(',')
                    .mapNotNull { it.toIntOrNull() }
                    .filter { it in 1..100 }
                    .toSet()
                    .ifEmpty { setOf(50, 80, 90, 100) },
                paceWarning = p[WarningKeys.PACE] ?: true,
                quietStartHour = (p[WarningKeys.QUIET_START] ?: 23).coerceIn(0, 23),
                quietEndHour = (p[WarningKeys.QUIET_END] ?: 7).coerceIn(0, 23),
                alreadyWarned = (p[WarningKeys.WARNED] ?: "")
                    .split(',')
                    .mapNotNull { it.toIntOrNull() }
                    .toSet(),
                paceWarned = p[WarningKeys.PACE_WARNED] ?: false,
                lastCheckEpochMs = p[WarningKeys.LAST_CHECK] ?: 0L,
            )
        }

    suspend fun current(): WarningPrefs = prefs.first()

    suspend fun setEnabled(enabled: Boolean) = context.warningDataStore.edit { it[WarningKeys.ENABLED] = enabled }

    suspend fun toggleThreshold(percent: Int) {
        context.warningDataStore.edit { p ->
            val current = (p[WarningKeys.THRESHOLDS] ?: "50,80,90,100")
                .split(',').mapNotNull { it.toIntOrNull() }.toSet()
            val next = if (percent in current) current - percent else current + percent
            p[WarningKeys.THRESHOLDS] = (if (next.isEmpty()) current else next).sorted().joinToString(",")
        }
    }

    suspend fun setPaceWarning(enabled: Boolean) = context.warningDataStore.edit { it[WarningKeys.PACE] = enabled }

    suspend fun setQuietHours(start: Int, end: Int) {
        context.warningDataStore.edit {
            it[WarningKeys.QUIET_START] = start.coerceIn(0, 23)
            it[WarningKeys.QUIET_END] = end.coerceIn(0, 23)
        }
    }

    suspend fun markChecked(newThresholds: List<Int>, paceFired: Boolean, nowEpochMs: Long) {
        context.warningDataStore.edit { p ->
            val existing = (p[WarningKeys.WARNED] ?: "")
                .split(',').mapNotNull { it.toIntOrNull() }.toSet()
            p[WarningKeys.WARNED] = (existing + newThresholds).sorted().joinToString(",")
            if (paceFired) p[WarningKeys.PACE_WARNED] = true
            p[WarningKeys.LAST_CHECK] = nowEpochMs
        }
    }

    suspend fun clear() {
        context.warningDataStore.edit { it.clear() }
    }

    suspend fun syncPlan(draft: com.netnegahban.app.core.model.PlanDraft) {
        context.warningDataStore.edit {
            val fingerprint = listOf(
                draft.operatorId,
                draft.volumeBytes,
                draft.periodDays,
                draft.elapsedDays,
            ).joinToString(":")
            if (it[WarningKeys.PLAN_KEY] != fingerprint) {
                it[WarningKeys.PLAN_KEY] = fingerprint
                it[WarningKeys.WARNED] = ""
                it[WarningKeys.PACE_WARNED] = false
            }
        }
    }
}
