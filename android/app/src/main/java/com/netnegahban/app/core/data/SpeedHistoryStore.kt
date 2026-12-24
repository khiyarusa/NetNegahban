package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netnegahban.app.core.model.SpeedResult
import kotlinx.coroutines.flow.first
import java.util.UUID

private val Context.speedHistoryStore by preferencesDataStore(name = "netnegahban_speed_history")

/** Line codec kept pure for unit tests; stage 13 migrates this skeleton into Room. */
object SpeedHistoryCodec {
    const val HEADER = "NNSPEED1"
    fun encode(result: SpeedResult, startedAtMs: Long): String = listOf(
        HEADER,
        startedAtMs.toString(),
        UUID.randomUUID().toString(),
        result.serverId,
        result.serverCity.replace('|', ' '),
        result.downloadBps.toString(),
        result.samples.toString(),
        result.bytesUsed.toString(),
        result.confidence.name,
    ).joinToString("|")

    fun decode(line: String): Pair<String, SpeedResult>? {
        val parts = line.split('|')
        if (parts.size < 9 || parts[0] != HEADER) return null
        val bps = parts[5].toLongOrNull() ?: return null
        val samples = parts[6].toIntOrNull() ?: return null
        val bytes = parts[7].toLongOrNull() ?: return null
        val confidence = runCatching {
            com.netnegahban.app.core.model.ResultConfidence.valueOf(parts[8])
        }.getOrNull() ?: return null
        return parts[1] to SpeedResult(
            serverId = parts[3],
            serverCity = parts[4],
            downloadBps = bps,
            samples = samples,
            bytesUsed = bytes,
            durationMs = 0L,
            confidence = confidence,
            connectionsPeak = 0,
        )
    }
}

class SpeedHistorySkeleton(private val context: Context) {
    private val key = stringPreferencesKey("records")

    suspend fun append(result: SpeedResult) {
        val line = SpeedHistoryCodec.encode(result, System.currentTimeMillis())
        context.speedHistoryStore.edit { prefs ->
            val existing = prefs[key] ?: ""
            val next = if (existing.isEmpty()) line else existing + "\n" + line
            // Keep skeleton bounded; stage 13 Room has proper retention.
            val lines = next.lines().takeLast(200)
            prefs[key] = lines.joinToString("\n")
        }
    }

    suspend fun readAll(): List<Pair<String, SpeedResult>> {
        val raw = context.speedHistoryStore.data.first()[key] ?: return emptyList()
        return raw.lines().mapNotNull(SpeedHistoryCodec::decode)
    }

    suspend fun clear() {
        context.speedHistoryStore.edit { it.clear() }
    }

    suspend fun replaceAll(records: List<Pair<Long, SpeedResult>>) {
        context.speedHistoryStore.edit { prefs ->
            val lines = records.sortedBy { it.first }.takeLast(200).map { (ts, result) ->
                SpeedHistoryCodec.encode(result, ts)
            }
            prefs[key] = lines.joinToString("\n")
        }
    }
}
