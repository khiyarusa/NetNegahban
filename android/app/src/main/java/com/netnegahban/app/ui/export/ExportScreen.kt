package com.netnegahban.app.ui.export

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLocaleContext
import com.netnegahban.app.core.data.ExportRepository
import com.netnegahban.app.core.data.ImportApplied
import com.netnegahban.app.core.data.ReportData
import com.netnegahban.app.core.data.ReportRepository
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.model.ImportSummaryData
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ExportFormat(val mime: String, val extension: String) {
    JSON("application/json", "json"),
    TESTS_CSV("text/csv", "tests.csv"),
    USAGE_CSV("text/csv", "usage.csv"),
}

data class ExportPreviewCounts(
    val tests: Int = 0,
    val usageDays: Int = 0,
    val hasPlan: Boolean = false,
    val outages: Int = 0,
    val diagnoses: Int = 0,
)

data class ExportUiState(
    val working: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val summary: ImportSummaryData? = null,
    val languageReopen: Boolean = false,
)

object ExportErrorMessages {
    fun stringResForKey(key: String): Int = when (key) {
        "error.import_not_bundle" -> R.string.export_error_not_bundle
        "error.import_newer_version" -> R.string.export_error_newer
        "error.import_corrupt" -> R.string.export_error_corrupt
        "error.import_too_large" -> R.string.export_error_too_large
        "error.import_apply_failed" -> R.string.export_error_apply
        "error.invalid_input" -> R.string.export_error_invalid
        else -> R.string.export_error_generic
    }
}

private class FileTooLarge : Exception()

suspend fun readBoundedText(context: Context, uri: Uri, maxBytes: Int = 10 * 1024 * 1024): String =
    withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: error("cannot open")
        stream.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) throw FileTooLarge()
                out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

suspend fun writeTextToUri(context: Context, uri: Uri, text: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                true
            } ?: false
        }.getOrDefault(false)
    }

@Composable
fun ExportScreen(onBack: () -> Unit, onLanguageReopen: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf(ExportPreviewCounts()) }
    var format by remember { mutableStateOf(ExportFormat.JSON) }
    var state by remember { mutableStateOf(ExportUiState()) }
    val repo = remember(context.applicationContext) { ExportRepository(context.applicationContext) }

    suspend fun finishExport(uri: Uri, fmt: ExportFormat) {
        state = ExportUiState(working = true)
        val result = when (fmt) {
            ExportFormat.JSON -> repo.exportJson()
            ExportFormat.TESTS_CSV -> repo.exportTestsCsv()
            ExportFormat.USAGE_CSV -> repo.exportUsageCsv()
        }
        when (result) {
            is CoreResult.Ok -> {
                val written = writeTextToUri(context, uri, result.value)
                state = ExportUiState(
                    successMessage = context.getString(if (written) R.string.export_exported else R.string.export_export_failed),
                )
            }
            is CoreResult.Err -> {
                state = ExportUiState(errorMessage = context.getString(R.string.export_export_failed))
            }
        }
    }

    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { finishExport(uri, ExportFormat.JSON) }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch { finishExport(uri, format) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                state = ExportUiState(working = true)
                val text = try {
                    readBoundedText(context, uri)
                } catch (_: FileTooLarge) {
                    state = ExportUiState(errorMessage = context.getString(R.string.export_error_too_large))
                    return@launch
                } catch (_: Throwable) {
                    state = ExportUiState(errorMessage = context.getString(R.string.export_error_corrupt))
                    return@launch
                }
                when (val result = repo.importJson(text)) {
                    is CoreResult.Ok -> {
                        val applied: ImportApplied = result.value
                        state = ExportUiState(
                            summary = applied.summary,
                            languageReopen = applied.languageChanged || applied.numeralsChanged,
                        )
                    }
                    is CoreResult.Err -> {
                        state = ExportUiState(
                            errorMessage = context.getString(ExportErrorMessages.stringResForKey(result.i18nKey)),
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(repo) {
        val bundle = withContext(Dispatchers.IO) { runCatching { repo.buildBundle() }.getOrNull() }
        if (bundle != null) {
            preview = ExportPreviewCounts(
                tests = bundle.tests.size,
                usageDays = bundle.usageDays.size,
                hasPlan = bundle.plan != null,
                outages = bundle.outages.size,
                diagnoses = bundle.diagnoses.size,
            )
        }
    }

    ExportScreenContent(
        preview = preview,
        format = format,
        state = state,
        onSelectFormat = { format = it; state = ExportUiState() },
        onExport = {
            state = ExportUiState()
            when (format) {
                ExportFormat.JSON -> jsonLauncher.launch("netnegahban-export.json")
                ExportFormat.TESTS_CSV -> csvLauncher.launch("netnegahban-tests.csv")
                ExportFormat.USAGE_CSV -> csvLauncher.launch("netnegahban-usage.csv")
            }
        },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onLanguageReopen = onLanguageReopen,
        onBack = onBack,
    )
}

@Composable
fun ExportScreenContent(
    preview: ExportPreviewCounts,
    format: ExportFormat,
    state: ExportUiState,
    onSelectFormat: (ExportFormat) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onLanguageReopen: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appSettings = LocalAppSettings.current
    val formatter = remember(appSettings.language, appSettings.numerals) {
        Formatters(appSettings.language, appSettings.numerals)
    }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.export_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.export_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
                    Text(
                        text = stringResource(R.string.export_preview_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        stringResource(R.string.export_preview_tests, formatter.digits(preview.tests.toString())),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.export_preview_usage, formatter.digits(preview.usageDays.toString())),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(if (preview.hasPlan) R.string.export_preview_plan_on else R.string.export_preview_plan_off),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.export_preview_outages, formatter.digits(preview.outages.toString())),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.export_preview_diagnoses, formatter.digits(preview.diagnoses.toString())),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.export_preview_settings),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(NnSpacing.sm))
                    Text(
                        text = stringResource(R.string.export_privacy_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.export_privacy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.export_format_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                NnChip(
                    text = stringResource(R.string.export_format_json),
                    selected = format == ExportFormat.JSON,
                    onClick = { onSelectFormat(ExportFormat.JSON) },
                )
                NnChip(
                    text = stringResource(R.string.export_format_tests_csv),
                    selected = format == ExportFormat.TESTS_CSV,
                    onClick = { onSelectFormat(ExportFormat.TESTS_CSV) },
                )
                NnChip(
                    text = stringResource(R.string.export_format_usage_csv),
                    selected = format == ExportFormat.USAGE_CSV,
                    onClick = { onSelectFormat(ExportFormat.USAGE_CSV) },
                )
            }
            NnPrimaryButton(text = stringResource(R.string.export_save), onClick = onExport, enabled = !state.working)
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                    NnSecondaryButton(
                        text = stringResource(R.string.export_import),
                        onClick = onImport,
                        enabled = !state.working,
                    )
                    Text(
                        text = stringResource(R.string.export_import_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.working) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.export_working), style = MaterialTheme.typography.bodyMedium)
            }
            state.errorMessage?.let { message ->
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            state.successMessage?.let { message ->
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            state.summary?.let { summary -> ImportSummaryCard(summary, formatter) }
            if (state.languageReopen) {
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                        Text(
                            text = stringResource(R.string.export_import_language_reopen),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        NnSecondaryButton(
                            text = stringResource(R.string.export_reopen),
                            onClick = onLanguageReopen,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportSummaryCard(summary: ImportSummaryData, formatter: Formatters) {
    NnCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
            Text(
                text = stringResource(R.string.export_import_summary_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                stringResource(
                    R.string.export_import_tests,
                    formatter.digits(summary.testsAdded.toString()),
                    formatter.digits(summary.testsDuplicates.toString()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(
                    R.string.export_import_usage,
                    formatter.digits(summary.usageAdded.toString()),
                    formatter.digits(summary.usageMerged.toString()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(
                    R.string.export_import_outages,
                    formatter.digits(summary.outagesAdded.toString()),
                    formatter.digits(summary.outagesDuplicates.toString()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(
                    R.string.export_import_diagnoses,
                    formatter.digits(summary.diagnosesAdded.toString()),
                    formatter.digits(summary.diagnosesDuplicates.toString()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (summary.planUpdated) {
                Text(stringResource(R.string.export_import_plan), style = MaterialTheme.typography.bodyMedium)
            }
            if (summary.settingsUpdated) {
                Text(stringResource(R.string.export_import_settings), style = MaterialTheme.typography.bodyMedium)
            }
            if (summary.testsAdded + summary.usageAdded + summary.outagesAdded + summary.diagnosesAdded == 0 &&
                !summary.planUpdated && !summary.settingsUpdated
            ) {
                Text(
                    stringResource(R.string.export_import_nochange),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ReportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<ReportData?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val appSettings = LocalAppSettings.current
    val localized = remember(context, appSettings.language) {
        AppLocaleContext.forLanguage(context, appSettings.language)
    }
    val formatter = remember(appSettings.language, appSettings.numerals) {
        Formatters(appSettings.language, appSettings.numerals)
    }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null && data != null) {
            scope.launch {
                val html = ReportText.html(localized, formatter, data!!)
                val ok = writeTextToUri(context, uri, html)
                message = context.getString(if (ok) R.string.export_exported else R.string.export_export_failed)
            }
        }
    }
    LaunchedEffect(Unit) {
        data = withContext(Dispatchers.IO) { runCatching { ReportRepository.build(context) }.getOrNull() }
    }
    ReportScreenContent(
        data = data,
        formatter = formatter,
        message = message,
        onBack = onBack,
        onShareText = {
            val d = data
            if (d != null) {
                val ok = ShareCardsHelper.shareText(
                    context,
                    ReportText.plain(localized, formatter, d),
                    localized.getString(R.string.report_title),
                )
                message = context.getString(if (ok) R.string.report_share_text else R.string.share_no_target)
            }
        },
        onSaveHtml = { saveLauncher.launch("netnegahban-report.html") },
    )
}

@Composable
fun ReportScreenContent(
    data: ReportData?,
    formatter: Formatters,
    message: String?,
    onBack: () -> Unit,
    onShareText: () -> Unit,
    onSaveHtml: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.report_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                stringResource(R.string.report_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (data != null) {
                val durations = (data.outageDurationMs / 60_000L).coerceAtLeast(if (data.outageDurationMs > 0) 1 else 0)
                val medianText = data.medianDownloadBps?.let { formatter.bitrate(it) } ?: stringResource(R.string.share_unavailable)
                ReportRow(
                    title = stringResource(R.string.report_usage_label),
                    body = stringResource(
                        R.string.report_usage_body,
                        formatter.bytes(data.mobileBytes),
                        formatter.bytes(data.wifiBytes),
                        formatter.digits(data.usageDays.toString()),
                    ),
                )
                ReportRow(
                    title = stringResource(R.string.report_tests_label),
                    body = if (data.testsCount > 0) {
                        stringResource(R.string.report_tests_body, formatter.digits(data.testsCount.toString()), medianText)
                    } else {
                        stringResource(R.string.report_tests_none)
                    },
                )
                ReportRow(
                    title = stringResource(R.string.report_outages_label),
                    body = if (data.outagesCount > 0) {
                        stringResource(
                            R.string.report_outages_body,
                            formatter.digits(data.outagesCount.toString()),
                            stringResource(R.string.outage_duration, formatter.digits(durations.toString())),
                        )
                    } else {
                        stringResource(R.string.report_outages_none)
                    },
                )
                ReportRow(
                    title = stringResource(R.string.report_diagnoses_label),
                    body = if (data.diagnosesCount > 0) {
                        stringResource(R.string.report_diagnoses_body, formatter.digits(data.diagnosesCount.toString()))
                    } else {
                        stringResource(R.string.report_diagnoses_none)
                    },
                )
                ReportRow(
                    title = stringResource(R.string.report_plan_label),
                    body = if (data.hasPlan) {
                        if (data.planExhausted) {
                            stringResource(R.string.plan_exhausted)
                        } else {
                            stringResource(
                                R.string.report_plan_body,
                                formatter.bytes(data.planRemainingBytes),
                                formatter.digits(data.planDaysLeft.toString()),
                            )
                        }
                    } else {
                        stringResource(R.string.report_plan_none)
                    },
                )
                Text(
                    text = stringResource(R.string.report_decision_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (message != null) {
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                }
                NnPrimaryButton(text = stringResource(R.string.report_share_text), onClick = onShareText)
                NnSecondaryButton(text = stringResource(R.string.report_save_html), onClick = onSaveHtml)
            } else {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun ReportRow(title: String, body: String) {
    NnCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(NnSpacing.xs))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

object ReportText {
    fun plain(context: Context, formatter: Formatters, data: ReportData): String {
        val durations = (data.outageDurationMs / 60_000L).coerceAtLeast(if (data.outageDurationMs > 0) 1 else 0)
        val medianText = data.medianDownloadBps?.let { formatter.bitrate(it) } ?: context.getString(R.string.share_unavailable)
        val lines = mutableListOf<String>()
        lines += context.getString(R.string.report_title) + " · " + context.getString(R.string.share_mark)
        lines += context.getString(R.string.report_usage_label) + ": " + context.getString(
            R.string.report_usage_body,
            formatter.bytes(data.mobileBytes),
            formatter.bytes(data.wifiBytes),
            formatter.digits(data.usageDays.toString()),
        )
        lines += context.getString(R.string.report_tests_label) + ": " + if (data.testsCount > 0) {
            context.getString(R.string.report_tests_body, formatter.digits(data.testsCount.toString()), medianText)
        } else {
            context.getString(R.string.report_tests_none)
        }
        lines += context.getString(R.string.report_outages_label) + ": " + if (data.outagesCount > 0) {
            context.getString(
                R.string.report_outages_body,
                formatter.digits(data.outagesCount.toString()),
                context.getString(R.string.outage_duration, formatter.digits(durations.toString())),
            )
        } else {
            context.getString(R.string.report_outages_none)
        }
        lines += context.getString(R.string.report_diagnoses_label) + ": " + if (data.diagnosesCount > 0) {
            context.getString(R.string.report_diagnoses_body, formatter.digits(data.diagnosesCount.toString()))
        } else {
            context.getString(R.string.report_diagnoses_none)
        }
        lines += context.getString(R.string.report_plan_label) + ": " + if (data.hasPlan) {
            if (data.planExhausted) context.getString(R.string.plan_exhausted) else context.getString(
                R.string.report_plan_body,
                formatter.bytes(data.planRemainingBytes),
                formatter.digits(data.planDaysLeft.toString()),
            )
        } else {
            context.getString(R.string.report_plan_none)
        }
        lines += context.getString(R.string.report_decision_note)
        return lines.joinToString("\n")
    }

    private fun esc(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun html(context: Context, formatter: Formatters, data: ReportData): String {
        val rtl = formatter.isRtl()
        val dir = if (rtl) "rtl" else "ltr"
        val text = plain(context, formatter, data)
        val rows = text.lines().joinToString("\n") { "<p>${esc(it)}</p>" }
        return """
            <!doctype html>
            <html lang="${if (rtl) "fa" else "en"}" dir="$dir">
            <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>${esc(context.getString(R.string.report_title))}</title>
            <style>body{font-family:sans-serif;margin:32px;line-height:1.8;max-width:760px}
            p{margin:12px 0} h1{color:#0F766E}</style></head>
            <body><h1>${esc(context.getString(R.string.report_title))}</h1>$rows
            <p><small>${esc(context.getString(R.string.share_mark))}</small></p></body></html>
        """.trimIndent()
    }
}
