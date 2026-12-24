package com.netnegahban.app.core.model

data class ExportTestData(
    val startedAtMs: Long,
    val serverId: String,
    val serverCity: String,
    val downloadBps: Long,
    val uploadBps: Long?,
    val pingUs: Long?,
    val samples: Int,
    val bytesUsed: Long,
    val confidence: String,
)

data class ExportUsageDayData(
    val epochDay: Long,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val backfilled: Boolean,
)

data class ExportDiagnosisData(
    val createdAtMs: Long,
    val healthy: Boolean,
    val primaryCauseId: String?,
    val causeIds: List<String>,
    val transport: String,
)

data class ExportSettingsData(
    val language: String,
    val numerals: String,
    val warningEnabled: Boolean,
    val warningThresholds: List<Int>,
    val paceWarning: Boolean,
    val warningQuietStartHour: Int,
    val warningQuietEndHour: Int,
)

data class ExportBundleData(
    val exportedAtMs: Long,
    val tests: List<ExportTestData>,
    val usageDays: List<ExportUsageDayData>,
    val plan: PlanDraft?,
    val outages: List<OutageEpisodeData>,
    val diagnoses: List<ExportDiagnosisData>,
    val settings: ExportSettingsData,
)

data class ImportSummaryData(
    val schemaVersion: Int,
    val testsAdded: Int,
    val testsDuplicates: Int,
    val usageAdded: Int,
    val usageMerged: Int,
    val outagesAdded: Int,
    val outagesDuplicates: Int,
    val diagnosesAdded: Int,
    val diagnosesDuplicates: Int,
    val planUpdated: Boolean,
    val settingsUpdated: Boolean,
    val mergedJson: String,
)

data class ShareCardData(
    val kind: String,
    val timestampMs: Long,
    val heroValue: String,
    val heroLabel: String,
    val line1: String,
    val line2: String,
    val line3: String,
    val contextLabel: String,
)
