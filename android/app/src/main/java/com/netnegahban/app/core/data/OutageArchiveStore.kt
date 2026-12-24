package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netnegahban.app.core.model.OutageEpisodeData
import kotlinx.coroutines.flow.first

private val Context.outageArchiveDataStore by preferencesDataStore(name = "netnegahban_outage_archive")

/** Imported/archived outage summaries; live episodes are still derived from samples in stage 16. */
object OutageArchiveCodec {
    const val HEADER = "NNARCH1"

    fun encode(e: OutageEpisodeData): String = listOf(
        HEADER,
        e.id.replace('|', ' '),
        e.kind.replace('|', ' '),
        e.startMs.toString(),
        e.endMs?.toString() ?: "none",
        if (e.inferred) "1" else "0",
    ).joinToString("|")

    fun decode(line: String): OutageEpisodeData? {
        val p = line.split('|')
        if (p.size < 6 || p[0] != HEADER) return null
        val start = p[3].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val end = if (p[4] == "none") null else p[4].toLongOrNull()?.takeIf { it >= start } ?: return null
        return OutageEpisodeData(
            id = p[1].ifBlank { "e-$start" },
            kind = p[2].ifBlank { "internet_loss" },
            startMs = start,
            endMs = end,
            inferred = p[5] == "1",
        )
    }

    fun decodeAll(raw: String?): List<OutageEpisodeData> =
        raw.orEmpty().lines().mapNotNull(::decode)
            .distinctBy { it.kind to it.startMs }
            .sortedBy { it.startMs }
}

class OutageArchiveStore(private val context: Context) {
    private val key = stringPreferencesKey("episodes_v1")

    suspend fun readAll(): List<OutageEpisodeData> =
        OutageArchiveCodec.decodeAll(context.outageArchiveDataStore.data.first()[key])

    suspend fun clear() {
        context.outageArchiveDataStore.edit { it.clear() }
    }

    suspend fun replaceAll(episodes: List<OutageEpisodeData>) {
        context.outageArchiveDataStore.edit { prefs ->
            prefs[key] = episodes.distinctBy { it.kind to it.startMs }
                .sortedBy { it.startMs }
                .takeLast(2000)
                .joinToString("\n") { OutageArchiveCodec.encode(it) }
        }
    }
}
