package com.netnegahban.app.ui.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.netnegahban.app.core.data.AppLocaleContext
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.OutageArchiveStore
import com.netnegahban.app.core.data.OutageStore
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.data.SpeedHistorySkeleton
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.ShareCardData
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

object ShareCardRepository {
    suspend fun loadAll(context: Context): Map<String, ShareCardData?> {
        val settings = SettingsRepository(context).settings.first()
        val localized = AppLocaleContext.forLanguage(context, settings.language)
        val formatter = Formatters(settings.language, settings.numerals)
        val speed = runCatching {
            val latest = SpeedHistorySkeleton(context).readAll().lastOrNull() ?: return@runCatching null
            val ts = latest.first.toLongOrNull() ?: 0L
            val r = latest.second
            val upload = r.uploadBps?.let { formatter.bitrate(it) } ?: localized.getString(R.string.share_unavailable)
            val ping = r.idlePingUs?.let { formatter.latency(it / 1000.0) } ?: localized.getString(R.string.share_unavailable)
            ShareCardData(
                kind = "speed",
                timestampMs = ts,
                heroValue = formatter.bitrate(r.downloadBps),
                heroLabel = localized.getString(R.string.share_download_label),
                line1 = "${localized.getString(R.string.share_upload_label)}: $upload",
                line2 = "${localized.getString(R.string.share_ping_label)}: $ping",
                line3 = "${localized.getString(R.string.share_server_label)}: ${formatter.isolate(r.serverCity.ifBlank { r.serverId })}",
                contextLabel = jalaliDate(localized, formatter, ts),
            )
        }.getOrNull()
        val plan = runCatching {
            val draft = PlanRepository(context).draft.first()
            if (draft.volumeBytes <= 0L) return@runCatching null
            val cal = Calendar.getInstance()
            val status = CoreFacade.computePlanStatus(
                draft,
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            ) ?: return@runCatching null
            val predicted = if (status.exhausted) {
                localized.getString(R.string.plan_exhausted)
            } else {
                formatter.jalali(JalaliParts(status.predictedEndYear, status.predictedEndMonth, status.predictedEndDay))
            }
            ShareCardData(
                kind = "plan",
                timestampMs = System.currentTimeMillis(),
                heroValue = formatter.bytes(status.remainingBytes),
                heroLabel = localized.getString(R.string.share_remaining_label),
                line1 = localized.getString(R.string.plan_days_left, formatter.digits(status.daysLeft.toString())),
                line2 = "${localized.getString(R.string.share_predicted_label)}: $predicted",
                line3 = localized.getString(R.string.plan_estimate_chip),
                contextLabel = jalaliDate(localized, formatter, System.currentTimeMillis()),
            )
        }.getOrNull()
        val outage = runCatching {
            val live = CoreFacade.detectOutageEpisodes(OutageStore(context).readAll())
            val archived = OutageArchiveStore(context).readAll()
            val all = (live + archived).distinctBy { it.kind to it.startMs }.sortedBy { it.startMs }
            if (all.isEmpty()) return@runCatching null
            val now = System.currentTimeMillis()
            val duration = all.sumOf { e -> ((e.endMs ?: now).coerceAtLeast(e.startMs) - e.startMs) }
            val last = all.last()
            val minutes = (duration / 60_000L).coerceAtLeast(if (duration > 0) 1 else 0)
            ShareCardData(
                kind = "outage",
                timestampMs = last.startMs,
                heroValue = formatter.digits(all.size.toString()),
                heroLabel = localized.getString(R.string.share_outage_hero_label),
                line1 = localized.getString(R.string.outage_duration, formatter.digits(minutes.toString())),
                line2 = "${localized.getString(R.string.share_outage_last_label)}: ${jalaliDate(localized, formatter, last.startMs)}",
                line3 = localized.getString(outageKindRes(last.kind)),
                contextLabel = jalaliDate(localized, formatter, System.currentTimeMillis()),
            )
        }.getOrNull()
        return mapOf("speed" to speed, "plan" to plan, "outage" to outage)
    }

    private fun outageKindRes(kind: String): Int = when (kind) {
        "transport_loss" -> R.string.outage_kind_transport
        "internet_loss" -> R.string.outage_kind_internet
        "captive_portal" -> R.string.outage_kind_captive
        "quality_drop" -> R.string.outage_kind_quality
        else -> R.string.outage_kind_internet
    }

    private fun jalaliDate(context: Context, formatter: Formatters, ms: Long): String {
        val t = CoreFacade.jalaliForMillis(ms) ?: return ""
        return formatter.jalali(JalaliParts(t.first, t.second, t.third))
    }
}

object ShareCardsHelper {
    fun uriForFile(context: Context, bitmap: android.graphics.Bitmap, name: String): Uri? = runCatching {
        val file = ShareCardRenderer.cacheFile(context, bitmap, name)
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }.getOrNull()

    fun shareBitmap(context: Context, uri: Uri, text: String): Boolean = runCatching {
        val intent = ShareCardRenderer.shareIntent(context, uri, text)
        if (intent.resolveActivity(context.packageManager) == null) return false
        val chooser = Intent.createChooser(intent, null).apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun shareText(context: Context, text: String, subject: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        if (intent.resolveActivity(context.packageManager) == null) return false
        val chooser = Intent.createChooser(intent, null).apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

@Composable
fun ShareCardsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cards by remember { mutableStateOf<Map<String, ShareCardData?>>(emptyMap()) }
    var kind by remember { mutableStateOf("speed") }
    var message by remember { mutableStateOf<String?>(null) }
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val appSettings = com.netnegahban.app.ui.i18n.LocalAppSettings.current
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && cards[kind] != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val bitmap = ShareCardRenderer.render(context, appSettings.language, cards[kind]!!, dark)
                        val written = context.contentResolver.openOutputStream(uri)?.use { out ->
                            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                        } != null
                        bitmap.recycle()
                        written
                    }.getOrDefault(false)
                }
                message = context.getString(if (ok) R.string.share_saved else R.string.share_failed)
            }
        }
    }
    LaunchedEffect(Unit) {
        cards = withContext(Dispatchers.IO) { runCatching { ShareCardRepository.loadAll(context) }.getOrDefault(emptyMap()) }
        if (cards[kind] == null) {
            kind = listOf("speed", "plan", "outage").firstOrNull { cards[it] != null } ?: kind
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.share_cards_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                listOf("speed" to R.string.share_card_speed, "plan" to R.string.share_card_plan, "outage" to R.string.share_card_outage).forEach { (key, label) ->
                    NnChip(
                        text = stringResource(label),
                        selected = kind == key,
                        onClick = { kind = key; message = null },
                    )
                }
            }
            val selected = cards[kind]
            if (selected == null) {
                NnCard(Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.share_cards_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.share_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    ShareCardContent(data = selected)
                }
                if (message != null) {
                    Text(message!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                }
                NnPrimaryButton(
                    text = stringResource(R.string.share_button),
                    onClick = {
                        scope.launch {
                            val uri = withContext(Dispatchers.IO) {
                                runCatching {
                                    val bitmap = ShareCardRenderer.render(context, appSettings.language, selected, dark)
                                    val u = ShareCardsHelper.uriForFile(context, bitmap, "netnegahban-card-$kind.png")
                                    bitmap.recycle()
                                    u
                                }.getOrNull()
                            }
                            message = if (uri != null && ShareCardsHelper.shareBitmap(context, uri, selected.heroLabel + ": " + selected.heroValue)) {
                                null
                            } else {
                                context.getString(R.string.share_no_target)
                            }
                        }
                    },
                )
                NnSecondaryButton(
                    text = stringResource(R.string.share_save_png),
                    onClick = { saveLauncher.launch("netnegahban-card-$kind.png") },
                )
            }
        }
    }
}
