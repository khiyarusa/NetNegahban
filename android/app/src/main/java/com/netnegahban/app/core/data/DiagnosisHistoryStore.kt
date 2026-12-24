package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netnegahban.app.core.model.ExportDiagnosisData
import kotlinx.coroutines.flow.first

private val Context.diagnosisHistoryDataStore by preferencesDataStore(name = "netnegahban_diagnosis_history")

object DiagnosisHistoryCodec {
    const val HEADER = "NNDIAG1"
    private const val SENTINEL = "-"

    fun encode(d: ExportDiagnosisData): String = listOf(
        HEADER,
        d.createdAtMs.toString(),
        if (d.healthy) "1" else "0",
        d.primaryCauseId?.replace('|', ' ').orEmpty().ifBlank { SENTINEL },
        d.transport.replace('|', ' '),
        d.causeIds.joinToString(";") { it.replace('|', ' ').replace(';', ' ') }.ifBlank { SENTINEL },
    ).joinToString("|")

    fun decode(line: String): ExportDiagnosisData? {
        val p = line.split('|')
        if (p.size < 6 || p[0] != HEADER) return null
        val ts = p[1].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val primary = p[3].takeIf { it != SENTINEL && it.isNotBlank() }
        val causes = p[5].split(';').filter { it.isNotBlank() && it != SENTINEL }
        return ExportDiagnosisData(
            createdAtMs = ts,
            healthy = p[2] == "1",
            primaryCauseId = primary,
            causeIds = causes,
            transport = p[4].ifBlank { "unknown" },
        )
    }

    fun decodeAll(raw: String?): List<ExportDiagnosisData> =
        raw.orEmpty().lines().mapNotNull(::decode).sortedBy { it.createdAtMs }
}

class DiagnosisHistoryStore(private val context: Context) {
    private val key = stringPreferencesKey("records_v1")

    suspend fun append(record: ExportDiagnosisData) {
        context.diagnosisHistoryDataStore.edit { prefs ->
            val existing = DiagnosisHistoryCodec.decodeAll(prefs[key])
            val next = (existing + record).distinctBy { it.createdAtMs to it.primaryCauseId }
                .sortedBy { it.createdAtMs }
                .takeLast(100)
            prefs[key] = next.joinToString("\n") { DiagnosisHistoryCodec.encode(it) }
        }
    }

    suspend fun readAll(): List<ExportDiagnosisData> =
        DiagnosisHistoryCodec.decodeAll(context.diagnosisHistoryDataStore.data.first()[key])

    suspend fun clear() {
        context.diagnosisHistoryDataStore.edit { it.clear() }
    }

    suspend fun replaceAll(records: List<ExportDiagnosisData>) {
        context.diagnosisHistoryDataStore.edit { prefs ->
            prefs[key] = records.distinctBy { it.createdAtMs to it.primaryCauseId }
                .sortedBy { it.createdAtMs }
                .takeLast(100)
                .joinToString("\n") { DiagnosisHistoryCodec.encode(it) }
        }
    }
}
