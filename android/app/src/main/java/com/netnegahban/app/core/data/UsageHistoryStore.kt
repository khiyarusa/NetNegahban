package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Calendar
import java.util.TimeZone

data class UsageDayRecord(
    val epochDay: Long,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val backfilled: Boolean = false,
)

/** Versioned codec for daily usage snapshots (schema v1); pure for migration tests. */
object UsageHistoryCodec {
    const val HEADER = "NNUSAGE1"

    fun encode(r: UsageDayRecord): String = listOf(
        HEADER,
        r.epochDay.toString(),
        r.mobileBytes.coerceAtLeast(0).toString(),
        r.wifiBytes.coerceAtLeast(0).toString(),
        if (r.backfilled) "1" else "0",
    ).joinToString("|")

    fun decode(line: String): UsageDayRecord? {
        val p = line.split('|')
        if (p.size < 5 || p[0] != HEADER) return null
        val day = p[1].toLongOrNull() ?: return null
        val mobile = p[2].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val wifi = p[3].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        return UsageDayRecord(day, mobile, wifi, p[4] == "1")
    }

    /** Migrate v1 lines; drop legacy/garbage rows without crashing. */
    fun decodeAll(raw: String?): List<UsageDayRecord> =
        raw.orEmpty().lines().mapNotNull(::decode).distinctBy { it.epochDay }.sortedBy { it.epochDay }
}

private val Context.usageHistoryStore by preferencesDataStore(name = "netnegahban_usage_history")

class UsageHistoryStore(private val context: Context) {
    private val daysKey = stringPreferencesKey("days_v1")
    private val retentionKey = intPreferencesKey("retention_months")

    val records: Flow<List<UsageDayRecord>> = context.usageHistoryStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { UsageHistoryCodec.decodeAll(it[daysKey]) }

    val retentionMonths: Flow<Int> = context.usageHistoryStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { (it[retentionKey] ?: 12).coerceIn(3, 120) }

    suspend fun record(record: UsageDayRecord) {
        context.usageHistoryStore.edit { prefs ->
            val existing = UsageHistoryCodec.decodeAll(prefs[daysKey]).filterNot { it.epochDay == record.epochDay }
            val months = (prefs[retentionKey] ?: 12).coerceIn(3, 120)
            val cutoff = record.epochDay - months * 31L
            val next = (existing + record).filter { it.epochDay >= cutoff }.sortedBy { it.epochDay }.takeLast(400)
            prefs[daysKey] = next.joinToString("\n") { UsageHistoryCodec.encode(it) }
        }
    }

    suspend fun setRetentionMonths(months: Int) {
        context.usageHistoryStore.edit { it[retentionKey] = months.coerceIn(3, 120) }
    }

    suspend fun readAll(): List<UsageDayRecord> = records.first()

    suspend fun clear() {
        context.usageHistoryStore.edit { it.clear() }
    }

    suspend fun replaceAll(records: List<UsageDayRecord>) {
        context.usageHistoryStore.edit { prefs ->
            val next = records.filter { it.epochDay >= 0 }
                .distinctBy { it.epochDay }
                .sortedBy { it.epochDay }
                .takeLast(400)
            prefs[daysKey] = next.joinToString("\n") { UsageHistoryCodec.encode(it) }
        }
    }

    companion object {
        fun tehranEpochDay(nowMs: Long = System.currentTimeMillis()): Long {
            val tz = TimeZone.getTimeZone("Asia/Tehran")
            val offset = tz.getOffset(nowMs)
            return Math.floorDiv(nowMs + offset, 86_400_000L)
        }

        fun mobileWifiFromSnapshot(query: (Long, Long) -> Pair<Long, Long>, epochDay: Long): UsageDayRecord {
            val (mobile, wifi) = query(epochDay * 86_400_000L, (epochDay + 1) * 86_400_000L)
            return UsageDayRecord(epochDay, mobile.coerceAtLeast(0), wifi.coerceAtLeast(0))
        }
    }
}
