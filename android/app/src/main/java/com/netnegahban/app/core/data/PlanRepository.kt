package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netnegahban.app.core.model.PlanDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.planDataStore by preferencesDataStore(name = "netnegahban_plan")

object PlanKeys {
    val OPERATOR = stringPreferencesKey("operator_id")
    val VOLUME = longPreferencesKey("volume_bytes")
    val ROLLOVER = longPreferencesKey("rollover_bytes")
    val ROLLOVER_CAP = longPreferencesKey("rollover_cap_bytes")
    val USED = longPreferencesKey("used_bytes")
    val MANUAL_OFFSET = longPreferencesKey("manual_offset_bytes")
    val PERIOD_DAYS = intPreferencesKey("period_days")
    val ELAPSED_DAYS = intPreferencesKey("elapsed_days")
    val NIGHT_START = intPreferencesKey("night_start")
    val NIGHT_END = intPreferencesKey("night_end")
    val NIGHT_VOLUME = longPreferencesKey("night_volume")
    val NIGHT_USED = longPreferencesKey("night_used")
}

class PlanRepository(private val context: Context) {
    val draft: Flow<PlanDraft> = context.planDataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { p ->
            PlanDraft(
                operatorId = p[PlanKeys.OPERATOR] ?: "custom",
                volumeBytes = p[PlanKeys.VOLUME] ?: 0L,
                rolloverBytes = p[PlanKeys.ROLLOVER] ?: 0L,
                rolloverCapBytes = p[PlanKeys.ROLLOVER_CAP] ?: 0L,
                usedBytes = p[PlanKeys.USED] ?: 0L,
                manualOffsetBytes = p[PlanKeys.MANUAL_OFFSET] ?: 0L,
                periodDays = p[PlanKeys.PERIOD_DAYS] ?: 30,
                elapsedDays = p[PlanKeys.ELAPSED_DAYS] ?: 0,
                nightStartHour = p[PlanKeys.NIGHT_START] ?: 2,
                nightEndHour = p[PlanKeys.NIGHT_END] ?: 8,
                nightVolumeBytes = p[PlanKeys.NIGHT_VOLUME] ?: 0L,
                nightUsedBytes = p[PlanKeys.NIGHT_USED] ?: 0L,
            )
        }

    suspend fun save(draft: PlanDraft) {
        context.planDataStore.edit { p ->
            p[PlanKeys.OPERATOR] = draft.operatorId
            p[PlanKeys.VOLUME] = draft.volumeBytes.coerceAtLeast(0L)
            p[PlanKeys.ROLLOVER] = draft.rolloverBytes.coerceAtLeast(0L)
            p[PlanKeys.ROLLOVER_CAP] = draft.rolloverCapBytes.coerceAtLeast(0L)
            p[PlanKeys.USED] = draft.usedBytes.coerceAtLeast(0L)
            p[PlanKeys.MANUAL_OFFSET] = draft.manualOffsetBytes
            p[PlanKeys.PERIOD_DAYS] = draft.periodDays.coerceIn(1, 400)
            p[PlanKeys.ELAPSED_DAYS] = draft.elapsedDays.coerceIn(0, draft.periodDays.coerceIn(1, 400))
            p[PlanKeys.NIGHT_START] = draft.nightStartHour.coerceIn(0, 23)
            p[PlanKeys.NIGHT_END] = draft.nightEndHour.coerceIn(0, 23)
            p[PlanKeys.NIGHT_VOLUME] = draft.nightVolumeBytes.coerceAtLeast(0L)
            p[PlanKeys.NIGHT_USED] = draft.nightUsedBytes.coerceAtLeast(0L)
        }
        WarningRepository(context).syncPlan(draft)
    }

    suspend fun clear() {
        context.planDataStore.edit { it.clear() }
    }
}
