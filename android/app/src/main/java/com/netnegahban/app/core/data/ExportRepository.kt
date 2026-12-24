package com.netnegahban.app.core.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.model.BufferbloatGrade
import com.netnegahban.app.core.model.ExportBundleData
import com.netnegahban.app.core.model.ExportDiagnosisData
import com.netnegahban.app.core.model.ExportSettingsData
import com.netnegahban.app.core.model.ExportTestData
import com.netnegahban.app.core.model.ExportUsageDayData
import com.netnegahban.app.core.model.OutageEpisodeData
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedResult
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Locale

data class ImportApplied(
    val summary: com.netnegahban.app.core.model.ImportSummaryData,
    val languageChanged: Boolean,
    val numeralsChanged: Boolean,
)

object ExportParser {
    fun resultConfidence(name: String): ResultConfidence =
        runCatching { ResultConfidence.valueOf(name.uppercase()) }.getOrDefault(ResultConfidence.LOW)

    fun parseSpeedTests(json: JSONObject): List<Pair<Long, SpeedResult>> {
        val arr = json.optJSONArray("speed_tests") ?: return emptyList()
        val out = mutableListOf<Pair<Long, SpeedResult>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ts = o.optLong("timestamp_ms", 0L)
            val result = SpeedResult(
                serverId = o.optString("server_id"),
                serverCity = o.optString("server_city"),
                downloadBps = o.optLong("download_bps", 0L),
                samples = o.optInt("samples", 0),
                bytesUsed = o.optLong("bytes_used", 0L),
                durationMs = o.optLong("duration_ms", 0L),
                confidence = resultConfidence(o.optString("confidence", "LOW")),
                connectionsPeak = o.optInt("connections_peak", 0),
                uploadBps = if (o.has("upload_bps") && !o.isNull("upload_bps")) o.optLong("upload_bps") else null,
                idlePingUs = if (o.has("idle_ping_us") && !o.isNull("idle_ping_us")) o.optLong("idle_ping_us") else null,
                loadedDownUs = if (o.has("loaded_down_us") && !o.isNull("loaded_down_us")) o.optLong("loaded_down_us") else null,
                loadedUpUs = if (o.has("loaded_up_us") && !o.isNull("loaded_up_us")) o.optLong("loaded_up_us") else null,
                grade = o.optString("grade").takeIf { it.isNotBlank() && it != "null" }?.let { g ->
                    runCatching { BufferbloatGrade.valueOf(g.uppercase()) }.getOrNull()
                },
            )
            out += ts.coerceAtLeast(0L) to result
        }
        return out
    }

    fun parseUsageDays(json: JSONObject): List<UsageDayRecord> {
        val arr = json.optJSONArray("usage_days") ?: return emptyList()
        val out = mutableListOf<UsageDayRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += UsageDayRecord(
                epochDay = o.optLong("epoch_day", 0L).coerceAtLeast(0L),
                mobileBytes = o.optLong("mobile_bytes", 0L).coerceAtLeast(0L),
                wifiBytes = o.optLong("wifi_bytes", 0L).coerceAtLeast(0L),
                backfilled = o.optBoolean("backfilled", false),
            )
        }
        return out
    }

    fun parsePlan(json: JSONObject): PlanDraft? {
        val arr = json.optJSONArray("plans") ?: return null
        val o = arr.optJSONObject(0) ?: return null
        val period = o.optInt("period_days", 30).coerceIn(1, 400)
        return PlanDraft(
            operatorId = o.optString("operator_id", "custom").ifBlank { "custom" },
            volumeBytes = o.optLong("volume_bytes", 0L).coerceAtLeast(0L),
            rolloverBytes = o.optLong("rollover_bytes", 0L).coerceAtLeast(0L),
            rolloverCapBytes = o.optLong("rollover_cap_bytes", 0L).coerceAtLeast(0L),
            usedBytes = o.optLong("used_bytes", 0L).coerceAtLeast(0L),
            manualOffsetBytes = o.optLong("manual_offset_bytes", 0L),
            periodDays = period,
            elapsedDays = o.optInt("elapsed_days", 0).coerceIn(0, period),
            nightStartHour = o.optInt("night_start_hour", 2).coerceIn(0, 23),
            nightEndHour = o.optInt("night_end_hour", 8).coerceIn(0, 23),
            nightVolumeBytes = o.optLong("night_volume_bytes", 0L).coerceAtLeast(0L),
            nightUsedBytes = o.optLong("night_used_bytes", 0L).coerceAtLeast(0L),
        )
    }

    fun parseOutages(json: JSONObject): List<OutageEpisodeData> {
        val arr = json.optJSONArray("outages") ?: return emptyList()
        val out = mutableListOf<OutageEpisodeData>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val start = o.optLong("start_ms", 0L).coerceAtLeast(0L)
            out += OutageEpisodeData(
                id = o.optString("id").ifBlank { "e-$start" },
                kind = o.optString("kind").ifBlank { "internet_loss" },
                startMs = start,
                endMs = if (o.has("end_ms") && !o.isNull("end_ms")) o.optLong("end_ms").coerceAtLeast(start) else null,
                inferred = o.optBoolean("inferred", false),
            )
        }
        return out
    }

    fun parseDiagnoses(json: JSONObject): List<ExportDiagnosisData> {
        val arr = json.optJSONArray("diagnoses") ?: return emptyList()
        val out = mutableListOf<ExportDiagnosisData>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val causes = o.optJSONArray("cause_ids")
            val ids = mutableListOf<String>()
            if (causes != null) {
                for (j in 0 until causes.length()) {
                    val cause = causes.optString(j)
                    if (cause.isNotBlank()) ids += cause
                }
            }
            out += ExportDiagnosisData(
                createdAtMs = o.optLong("timestamp_ms", 0L).coerceAtLeast(0L),
                healthy = o.optBoolean("healthy", true),
                primaryCauseId = ids.firstOrNull(),
                causeIds = ids,
                transport = o.optString("transport", "unknown").ifBlank { "unknown" },
            )
        }
        return out
    }
}

class ExportRepository(private val context: Context) {
    private val appContext = context.applicationContext

    suspend fun buildBundle(nowMs: Long = System.currentTimeMillis()): ExportBundleData {
        val settings = SettingsRepository(appContext).settings.first()
        val warning = WarningRepository(appContext).current()
        val plan = PlanRepository(appContext).draft.first().takeIf { it.volumeBytes > 0L }
        val tests = runCatching { SpeedHistorySkeleton(appContext).readAll() }
            .getOrDefault(emptyList())
            .map { (ts, r) ->
                ExportTestData(
                    startedAtMs = ts.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                    serverId = r.serverId,
                    serverCity = r.serverCity,
                    downloadBps = r.downloadBps.coerceAtLeast(0L),
                    uploadBps = r.uploadBps,
                    pingUs = r.idlePingUs,
                    samples = r.samples,
                    bytesUsed = r.bytesUsed,
                    confidence = r.confidence.name,
                )
            }
        val usage = runCatching { UsageHistoryStore(appContext).readAll() }
            .getOrDefault(emptyList())
            .map { ExportUsageDayData(it.epochDay, it.mobileBytes, it.wifiBytes, it.backfilled) }
        val liveOutages = runCatching {
            CoreFacade.detectOutageEpisodes(OutageStore(appContext).readAll())
        }.getOrDefault(emptyList())
        val archived = runCatching { OutageArchiveStore(appContext).readAll() }
            .getOrDefault(emptyList())
        val outages = (liveOutages + archived)
            .distinctBy { it.kind to it.startMs }
            .sortedBy { it.startMs }
        val diagnoses = runCatching { DiagnosisHistoryStore(appContext).readAll() }
            .getOrDefault(emptyList())
        return ExportBundleData(
            exportedAtMs = nowMs,
            tests = tests,
            usageDays = usage,
            plan = plan,
            outages = outages,
            diagnoses = diagnoses,
            settings = ExportSettingsData(
                language = settings.language.name,
                numerals = settings.numerals.name,
                warningEnabled = warning.enabled,
                warningThresholds = warning.thresholds.sorted(),
                paceWarning = warning.paceWarning,
                warningQuietStartHour = warning.quietStartHour,
                warningQuietEndHour = warning.quietEndHour,
            ),
        )
    }

    suspend fun exportJson(): CoreResult<String> {
        val bundle = buildBundle()
        return CoreFacade.exportBundleJson(bundle)
    }

    suspend fun exportTestsCsv(): CoreResult<String> {
        val bundle = buildBundle()
        return CoreFacade.exportTestsCsv(bundle.tests)
    }

    suspend fun exportUsageCsv(): CoreResult<String> {
        val bundle = buildBundle()
        return CoreFacade.exportUsageCsv(bundle.usageDays)
    }

    /** Validates and merges in Rust first; stores are only written after a valid merged bundle exists. */
    suspend fun importJson(json: String): CoreResult<ImportApplied> {
        val existing = buildBundle()
        val outcome = when (val r = CoreFacade.importBundleJson(json, existing)) {
            is CoreResult.Ok -> r.value
            is CoreResult.Err -> return r
        }
        val applied = runCatching { applyMerged(outcome.mergedJson) }.getOrNull()
            ?: return CoreResult.Err(1099, "error.import_apply_failed")
        return CoreResult.Ok(ImportApplied(outcome, applied.first, applied.second))
    }

    private suspend fun applyMerged(mergedJson: String): Pair<Boolean, Boolean> {
        val json = JSONObject(mergedJson)
        val tests = ExportParser.parseSpeedTests(json)
        if (tests.isNotEmpty()) SpeedHistorySkeleton(appContext).replaceAll(tests)
        val usage = ExportParser.parseUsageDays(json)
        if (usage.isNotEmpty()) UsageHistoryStore(appContext).replaceAll(usage)
        val plan = ExportParser.parsePlan(json)
        if (plan != null && plan.volumeBytes > 0L) PlanRepository(appContext).save(plan)
        val outages = ExportParser.parseOutages(json)
        if (outages.isNotEmpty()) OutageArchiveStore(appContext).replaceAll(outages)
        val diagnoses = ExportParser.parseDiagnoses(json)
        if (diagnoses.isNotEmpty()) DiagnosisHistoryStore(appContext).replaceAll(diagnoses)

        val settings = SettingsRepository(appContext)
        val current = settings.settings.first()
        val incoming = json.optJSONObject("settings")
        var languageChanged = false
        var numeralsChanged = false
        if (incoming != null) {
            val langName = incoming.optString("language", "").uppercase()
            val newLanguage = AppLanguage.entries.firstOrNull { it.name == langName }
            if (newLanguage != null && newLanguage != current.language) {
                settings.setLanguage(newLanguage)
                languageChanged = true
            }
            val numName = incoming.optString("numerals", "").uppercase()
            val newNumerals = NumeralStyle.entries.firstOrNull { it.name == numName }
            if (newNumerals != null && newNumerals != current.numerals) {
                settings.setNumerals(newNumerals)
                numeralsChanged = true
            }
        }
        return languageChanged to numeralsChanged
    }
}

/** Localized context for background/share strings without restarting the Activity. */
object AppLocaleContext {
    fun forLanguage(context: Context, language: AppLanguage): Context {
        val locale = when (language) {
            AppLanguage.SYSTEM -> return context
            AppLanguage.PERSIAN -> Locale.forLanguageTag("fa-IR")
            AppLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
            AppLanguage.RUSSIAN -> Locale.forLanguageTag("ru-RU")
        }
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
            setLocales(LocaleList(locale))
        }
        return context.createConfigurationContext(config)
    }
}
