package com.netnegahban.app.ui.history

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.data.SpeedHistorySkeleton
import com.netnegahban.app.core.data.UsageHistoryStore
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

enum class HistoryFilter { ALL, SPEED, PING, DNS }

data class HistoryTestItem(
    val id: String,
    val kind: String,
    val serverCity: String,
    val downloadBps: Long,
    val samples: Int,
    val timestampMs: Long,
    val confidence: String,
)

@Composable
fun HistoryRoute(onBack: () -> Unit, onGoSpeed: () -> Unit = onBack, onOpenOutage: () -> Unit = {}, onOpenExport: () -> Unit = {}) {
    val context = LocalContext.current
    val store = remember(context.applicationContext) { UsageHistoryStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<HistoryTestItem>>(emptyList()) }
    var usage by remember { mutableStateOf<List<Long>>(emptyList()) }
    var retention by remember { mutableIntStateOf(12) }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    LaunchedEffect(store) {
        withContext(Dispatchers.IO) {
            val rows = runCatching { SpeedHistorySkeleton(context.applicationContext).readAll() }
                .getOrDefault(emptyList())
            items = rows.mapIndexed { index, pair ->
                val ts = pair.first.toLongOrNull() ?: 0L
                val r = pair.second
                HistoryTestItem(
                    id = "speed-$index-$ts",
                    kind = "speed",
                    serverCity = r.serverCity,
                    downloadBps = r.downloadBps,
                    samples = r.samples,
                    timestampMs = ts,
                    confidence = r.confidence.name,
                )
            }.sortedByDescending { it.timestampMs }
            usage = runCatching { store.readAll() }.getOrDefault(emptyList())
                .takeLast(14)
                .map { it.mobileBytes + it.wifiBytes }
            retention = runCatching { store.retentionMonths.first() }.getOrDefault(12)
        }
    }

    HistoryScreenContent(
        items = items,
        usageSeries = usage,
        retentionMonths = retention,
        filter = filter,
        onBack = onBack,
        onFilter = { filter = it },
        onRetentionChange = { months ->
            scope.launch {
                store.setRetentionMonths(months)
                retention = months.coerceIn(3, 120)
            }
        },
        onGoSpeed = onGoSpeed,
        onOpenOutage = onOpenOutage,
        onOpenExport = onOpenExport,
    )
}

@Composable
fun HistoryScreenContent(
    items: List<HistoryTestItem>,
    usageSeries: List<Long>,
    retentionMonths: Int,
    filter: HistoryFilter,
    onBack: () -> Unit,
    onFilter: (HistoryFilter) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onGoSpeed: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenOutage: () -> Unit = {},
    onOpenExport: () -> Unit = {},
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    val filtered = items.filter { filter == HistoryFilter.ALL || it.kind == filter.name.lowercase() }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.history_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                HistoryFilter.entries.forEach { f ->
                    val label = when (f) {
                        HistoryFilter.ALL -> R.string.history_filter_all
                        HistoryFilter.SPEED -> R.string.history_filter_speed
                        HistoryFilter.PING -> R.string.history_filter_ping
                        HistoryFilter.DNS -> R.string.history_filter_dns
                    }
                    NnChip(text = stringResource(label), selected = filter == f, onClick = { onFilter(f) })
                }
            }
            if (items.isEmpty() && usageSeries.all { it == 0L }) {
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(NnSpacing.sm))
                        Text(
                            text = stringResource(R.string.history_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(NnSpacing.lg))
                        NnPrimaryButton(text = stringResource(R.string.history_empty_cta), onClick = onGoSpeed)
                    }
                }
            }
            if (usageSeries.isNotEmpty() && usageSeries.any { it > 0L }) {
                Text(
                    text = stringResource(R.string.history_usage_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                UsageBarChart(usageSeries, formatter)
                val half = usageSeries.size / 2
                if (half > 0) {
                    val prev = usageSeries.take(half).sum().toDouble()
                    val cur = usageSeries.drop(half).sum().toDouble()
                    val trend = CoreFacade.seriesTrendPercent(prev, cur)
                    val trendText = when {
                        trend == null -> stringResource(R.string.history_trend_steady)
                        trend >= 2.0 -> stringResource(R.string.history_trend_more, formatter.number(abs(trend)))
                        trend <= -2.0 -> stringResource(R.string.history_trend_less, formatter.number(abs(trend)))
                        else -> stringResource(R.string.history_trend_steady)
                    }
                    Text(
                        text = trendText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (items.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.history_usage_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.history_tests_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (filtered.size >= 2) {
                val latest = filtered[0]
                val prev = filtered[1]
                val trend = CoreFacade.seriesTrendPercent(prev.downloadBps.toDouble(), latest.downloadBps.toDouble())
                val text = when {
                    trend == null -> stringResource(R.string.history_trend_steady)
                    trend >= 0 -> stringResource(R.string.history_trend_more, formatter.number(abs(trend)))
                    else -> stringResource(R.string.history_trend_less, formatter.number(abs(trend)))
                }
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            filtered.forEach { item ->
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.serverCity.ifBlank { stringResource(R.string.history_server_unknown) },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            NnChip(text = stringResource(R.string.history_filter_speed))
                        }
                        Spacer(Modifier.height(NnSpacing.xs))
                        Text(
                            text = formatter.bitrate(item.downloadBps),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val conf = when (item.confidence) {
                            "HIGH" -> R.string.history_confidence_high
                            "MEDIUM" -> R.string.history_confidence_medium
                            else -> R.string.history_confidence_low
                        }
                        Text(
                            text = "${stringResource(conf)} · ${stringResource(R.string.history_samples, formatter.digits(item.samples.toString()))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val date = CoreFacade.jalaliForMillis(item.timestampMs)
                        if (date != null) {
                            Text(
                                text = formatter.jalali(com.netnegahban.app.ui.i18n.JalaliParts(date.first, date.second, date.third)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.history_retention_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                listOf(3, 6, 12, 24).forEach { months ->
                    NnChip(
                        text = stringResource(R.string.history_retention_months, formatter.digits(months.toString())),
                        selected = retentionMonths == months,
                        onClick = { onRetentionChange(months) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.history_storage_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NnSecondaryButton(text = stringResource(R.string.outage_open), onClick = onOpenOutage)
            NnSecondaryButton(text = stringResource(R.string.export_action), onClick = onOpenExport)
            if (items.isNotEmpty() || usageSeries.any { it > 0L }) {
                NnSecondaryButton(text = stringResource(R.string.history_empty_cta), onClick = onGoSpeed)
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}

@Composable
private fun UsageBarChart(series: List<Long>, formatter: Formatters) {
    val motion = LocalMotionEnabled.current
    val data = remember(series) {
        CoreFacade.downsampleSeries(series.takeLast(30), 30).ifEmpty { listOf(0L) }
    }
    val maxValue = (data.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val minValue = data.minOrNull() ?: 0L
    var selected by remember { mutableIntStateOf(data.lastIndex.coerceAtLeast(0)) }
    val animated by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(if (motion) NnMotion.EMPHASIS_MS else 0),
        label = "historyBars",
    )
    val summary = stringResource(
        R.string.history_chart_summary,
        formatter.bytes(maxValue),
        formatter.bytes(minValue),
    )
    Column {
        Text(
            text = formatter.bytes(data.getOrElse(selected) { 0L }),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(NnSpacing.sm))
        val barColor = MaterialTheme.colorScheme.primary
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .semantics { contentDescription = summary }
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        if (data.isNotEmpty()) {
                            val idx = ((offset.x / size.width) * data.size).toInt().coerceIn(0, data.lastIndex)
                            selected = idx
                        }
                    }
                },
        ) {
            val count = data.size.coerceAtLeast(1)
            val gap = 4.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
            val radius = CornerRadius(barWidth / 3f, barWidth / 3f)
            drawRoundRect(
                color = trackColor,
                size = Size(size.width, 8.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                topLeft = Offset(0f, size.height - 8.dp.toPx()),
            )
            for (i in 0 until count) {
                val fraction = (data[i].toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * animated
                val h = (size.height * fraction).coerceAtLeast(2f)
                val x = i * (barWidth + gap)
                val brush = Brush.verticalGradient(
                    listOf(barColor, barColor.copy(alpha = if (i == selected) 1f else 0.65f)),
                    startY = size.height - h,
                    endY = size.height,
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = radius,
                )
            }
        }
    }
}
