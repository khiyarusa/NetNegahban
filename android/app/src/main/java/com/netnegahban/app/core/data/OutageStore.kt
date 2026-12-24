package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.OutageSampleData
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.outageDataStore by preferencesDataStore(name = "netnegahban_outages")

object OutageCodec {
    const val HEADER = "NNOUT1"
    fun encode(s: OutageSampleData): String = listOf(
        HEADER,
        s.nowMs.toString(),
        if (s.transportNone) "1" else "0",
        if (s.validated) "1" else "0",
        if (s.captivePortal) "1" else "0",
        if (s.signalPoor) "1" else "0",
        if (s.foreground) "1" else "0",
    ).joinToString("|")

    fun decode(line: String): OutageSampleData? {
        val p = line.split('|')
        if (p.size < 7 || p[0] != HEADER) return null
        val now = p[1].toLongOrNull() ?: return null
        return OutageSampleData(now, p[2] == "1", p[3] == "1", p[4] == "1", p[5] == "1", p[6] == "1")
    }

    fun decodeAll(raw: String?): List<OutageSampleData> =
        raw.orEmpty().lines().mapNotNull(::decode).sortedBy { it.nowMs }
}

class OutageStore(private val context: Context) {
    private val key = stringPreferencesKey("samples_v1")

    val samples: Flow<List<OutageSampleData>> = context.outageDataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { OutageCodec.decodeAll(it[key]) }

    suspend fun append(sample: OutageSampleData) {
        context.outageDataStore.edit { prefs ->
            val all = (OutageCodec.decodeAll(prefs[key]) + sample).takeLast(1000)
            prefs[key] = all.joinToString("\n") { OutageCodec.encode(it) }
        }
    }

    suspend fun readAll(): List<OutageSampleData> = samples.first()

    suspend fun clear() {
        context.outageDataStore.edit { it.clear() }
    }
}

object OutageRecorder {
    suspend fun observe(context: Context, snapshot: ConnectionSnapshot) {
        val sample = OutageSampleData(
            nowMs = System.currentTimeMillis(),
            transportNone = snapshot.transport == Transport.NONE || snapshot.airplaneMode,
            validated = snapshot.validated,
            captivePortal = snapshot.captivePortal,
            signalPoor = snapshot.quality == SignalQuality.POOR,
            foreground = true,
        )
        runCatching { OutageStore(context.applicationContext).append(sample) }
    }
}
