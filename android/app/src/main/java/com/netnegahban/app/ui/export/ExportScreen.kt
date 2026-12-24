package com.netnegahban.app.ui.export

import android.content.Intent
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
import androidx.core.content.FileProvider
import com.netnegahban.app.R
import com.netnegahban.app.core.data.ExportRepository
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.model.ExportBundleData
import com.netnegahban.app.core.model.ShareCardData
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

enum class ExportFormat { JSON, TESTS_CSV, USAGE_CSV }

@Composable
fun ExportRoute(onBack: () -> Unit, onLanguageChanged: () -> Unit = {}) {
    val context = LocalContext.current.applicationContext
    val repo = remember(context) { ExportRepository(context) }
    val scope = rememberCoroutineScope()
    var bundle by remember { mutableStateOf<ExportBundleData?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var card by remember { mutableStateOf<ShareCardData?>(null) }
    var exportFormat by remember { mutableStateOf(ExportFormat.JSON) }
    var pendingContent by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repo) { bundle = withContext(Dispatchers.IO) { repo.buildBundle() } }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val content = pendingContent ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray()) } != null }.getOrDefault(false)
            }
            message = if (ok) R.string.export_saved else R.string.export_io_error
            busy = false
            pendingContent = null
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val capped = input.readNBytes(10 * 1024 * 1024 + 1)
                        if (capped.size > 10 * 1024 * 1024) null else String(capped)
                    }
                }.getOrNull()
            }
            if (text == null) {
                message = R.string.import_read_error
            } else {
                when (val result = repo.importJson(text)) {
                    is CoreResult.Ok -> {
                        message = R.string.import_success
                        bundle = repo.buildBundle()
                        if (result.value.languageChanged || result.value.numeralsChanged) onLanguageChanged()
                    }
                    is CoreResult.Err -> message = importErrorRes(result.code)
                }
            }
            busy = false
        }
    }

    fun export() {
        val current = bundle ?: return
        scope.launch {
            busy = true
            val result = when (exportFormat) {
                ExportFormat.JSON -> repo.exportJson()
                ExportFormat.TESTS_CSV -> repo.exportTestsCsv()
                ExportFormat.USAGE_CSV -> repo.exportUsageCsv()
            }
            when (result) {
                is CoreResult.Ok -> {
                    pendingContent = result.value
                    val filename = when (exportFormat) {
                        ExportFormat.JSON -> "netnegahban-export-v1.json"
                    ExportFormat.TESTS_CSV -> "netnegahban-tests-v1.csv"
                    ExportFormat.USAGE_CSV -> "netnegahban-usage-v1.csv"
                    }
                    exportLauncher.launch(filename)
                }
                is CoreResult.Err -> {
                    message = R.string.export_failed
                    busy = false
                }
            }
        }
    }

    ExportScreenContent(
        bundle = bundle,
        busy = busy,
        message = message,
        format = exportFormat,
        card = card,
        onBack = onBack,
        onFormat = { exportFormat = it },
        onExport = ::export,
        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        onPreviewCard = {
            card = ShareCardData(
                kind = "plan",
                timestampMs = System.currentTimeMillis(),
                heroValue = "—",
                heroLabel = "Plan",
                line1 = "Preview",
                line2 = "Numbers from your device",
                line3 = "Nothing is uploaded",
                contextLabel = "NetNegahban",
            )
        },
        onShareCard = {
            val data = card ?: return@ExportScreenContent
            scope.launch {
                val settings = com.netnegahban.app.core.data.SettingsRepository(context).settings.first()
                val bitmap = withContext(Dispatchers.Default) { ShareCardRenderer.render(context, settings.language, data, false) }
                val file = withContext(Dispatchers.IO) { ShareCardRenderer.cacheFile(context, bitmap) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
                context.startActivity(Intent.createChooser(ShareCardRenderer.shareIntent(context, uri, data.line1), context.getString(R.string.share_action)))
                bitmap.recycle()
            }
        },
    )
}

@Composable
fun ExportScreenContent(
    bundle: ExportBundleData?,
    busy: Boolean,
    message: Int?,
    format: ExportFormat,
    card: ShareCardData?,
    onBack: () -> Unit,
    onFormat: (ExportFormat) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onPreviewCard: () -> Unit,
    onShareCard: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = rememberFormatter(settings)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.export_title), onBack = onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(NnSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            NnCard(Modifier.fillMaxWidth()) {
                Column {
                    Text(stringResource(R.string.export_preview_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(NnSpacing.sm))
                    Text(stringResource(R.string.export_preview_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(NnSpacing.md))
                    val tests = bundle?.tests?.size ?: 0
                    val days = bundle?.usageDays?.size ?: 0
                    val outages = bundle?.outages?.size ?: 0
                    Text(stringResource(R.string.export_counts, formatter.digits(tests.toString()), formatter.digits(days.toString()), formatter.digits(outages.toString())))
                    Text(stringResource(if (bundle?.plan != null) R.string.export_plan_included else R.string.export_no_plan), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.export_privacy_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                ExportFormat.entries.forEach { item ->
                    NnChip(text = stringResource(if (item == ExportFormat.JSON) R.string.export_json else R.string.export_csv), selected = format == item, onClick = { onFormat(item) })
                }
            }
            NnPrimaryButton(text = stringResource(if (busy) R.string.export_busy else R.string.export_action), onClick = onExport, enabled = bundle != null && !busy)
            NnSecondaryButton(text = stringResource(R.string.import_action), onClick = onImport, enabled = !busy)
            if (message != null) {
                Text(stringResource(message), color = MaterialTheme.colorScheme.primary)
            }
            NnSecondaryButton(text = stringResource(R.string.share_preview), onClick = onPreviewCard)
            if (card != null) {
                ShareCardContent(card)
                NnPrimaryButton(text = stringResource(R.string.share_action), onClick = onShareCard)
            }
        }
    }
}

private fun importErrorRes(code: Int): Int = when (code) {
    1011 -> R.string.import_not_bundle
    1012 -> R.string.import_newer_version
    1013 -> R.string.import_corrupt
    1014 -> R.string.import_too_large
    else -> R.string.import_failed
}

@Composable
private fun rememberFormatter(settings: com.netnegahban.app.core.data.AppSettings) =
    androidx.compose.runtime.remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
