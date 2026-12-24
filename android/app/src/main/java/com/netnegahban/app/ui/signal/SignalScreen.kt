package com.netnegahban.app.ui.signal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.SignalAnalysisData
import com.netnegahban.app.core.model.SignalSampleData
import com.netnegahban.app.core.platform.SignalRepository
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SignalRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    var sample by remember { mutableStateOf<SignalSampleData?>(null) }
    var analysis by remember { mutableStateOf<SignalAnalysisData?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            val s = withContext(Dispatchers.IO) { SignalRepository.read(context) }
            sample = s
            analysis = CoreFacade.analyzeSignal(s)
            delay(3000)
        }
    }
    SignalScreenContent(
        sample = sample,
        analysis = analysis,
        onBack = onBack,
        onRefresh = {
            val s = SignalRepository.read(context)
            sample = s
            analysis = CoreFacade.analyzeSignal(s)
        },
    )
}

@Composable
fun SignalScreenContent(
    sample: SignalSampleData?,
    analysis: SignalAnalysisData?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    val motion = LocalMotionEnabled.current
    val verdictRes = when (analysis?.verdict) {
        "strong" -> R.string.signal_verdict_strong
        "good" -> R.string.signal_verdict_good
        "congested" -> R.string.signal_verdict_congested
        "weak" -> R.string.signal_verdict_weak
        else -> R.string.signal_verdict_unknown
    }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.signal_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            NnCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(verdictRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(NnSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                        NnChip(text = stringResource(R.string.signal_rat_chip, sample?.rat ?: "—"))
                        NnChip(
                            text = stringResource(
                                R.string.signal_operator,
                                formatter.isolate(sample?.operatorName ?: stringResource(R.string.signal_operator_unknown)),
                            ),
                        )
                    }
                    if (sample?.dualSimNote != null) {
                        Spacer(Modifier.height(NnSpacing.xs))
                        Text(
                            text = sample.dualSimNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            MetricCard(
                title = stringResource(R.string.signal_metric_rsrp),
                value = sample?.rsrpDbm?.let { "${formatter.digits(it.toString())} dBm" },
                band = analysis?.rsrpBand,
                fraction = rsrpFraction(sample?.rsrpDbm),
                hint = stringResource(R.string.signal_rsrp_hint),
                formatter = formatter,
                motion = motion,
            )
            MetricCard(
                title = stringResource(R.string.signal_metric_rsrq),
                value = sample?.rsrqDb?.let { "${formatter.digits(it.toString())} dB" },
                band = analysis?.rsrqBand,
                fraction = rsrqFraction(sample?.rsrqDb),
                hint = stringResource(R.string.signal_rsrq_hint),
                formatter = formatter,
                motion = motion,
            )
            MetricCard(
                title = stringResource(R.string.signal_metric_sinr),
                value = sample?.sinrDb?.let { "${formatter.number(it.toDouble())} dB" },
                band = analysis?.sinrBand,
                fraction = sinrFraction(sample?.sinrDb),
                hint = stringResource(R.string.signal_sinr_hint),
                formatter = formatter,
                motion = motion,
            )
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.signal_walk_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        text = sample?.rsrpDbm?.let { "${formatter.digits(it.toString())} dBm" }
                            ?: stringResource(R.string.signal_band_unknown),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.signal_walk_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val raw = buildString {
                append("RSRP=").append(sample?.rsrpDbm ?: "—")
                append(" RSRQ=").append(sample?.rsrqDb ?: "—")
                append(" SINR=").append(sample?.sinrDb ?: "—")
                append(" level=").append(sample?.level ?: "—")
            }
            Text(
                text = stringResource(R.string.signal_raw_values, formatter.isolate(raw)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NnChip(text = stringResource(R.string.signal_unavailable_reason), selected = false)
            NnSecondaryButton(text = stringResource(R.string.wifi_refresh), onClick = onRefresh)
            Text(
                text = stringResource(R.string.signal_manual_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}

private fun rsrpFraction(v: Int?): Float? = v?.let { ((it + 120) / 60f).coerceIn(0f, 1f) }
private fun rsrqFraction(v: Int?): Float? = v?.let { ((it + 25) / 20f).coerceIn(0f, 1f) }
private fun sinrFraction(v: Float?): Float? = v?.let { ((it + 5f) / 30f).coerceIn(0f, 1f) }

@Composable
private fun MetricCard(
    title: String,
    value: String?,
    band: String?,
    fraction: Float?,
    hint: String,
    formatter: Formatters,
    motion: Boolean,
) {
    val bandRes = when (band) {
        "excellent" -> R.string.signal_band_excellent
        "good" -> R.string.signal_band_good
        "fair" -> R.string.signal_band_fair
        "poor" -> R.string.signal_band_poor
        else -> R.string.signal_band_unknown
    }
    val animated by animateFloatAsState(
        targetValue = fraction ?: 0f,
        animationSpec = tween(if (motion) NnMotion.STANDARD_MS else 0),
        label = "signalGauge",
    )
    NnCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                NnChip(text = stringResource(bandRes), selected = band == "excellent" || band == "good")
            }
            Spacer(Modifier.height(NnSpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val accent = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                Canvas(Modifier.size(64.dp)) {
                    val stroke = 8.dp.toPx()
                    drawArc(
                        color = track,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (fraction != null) {
                        drawArc(
                            color = accent,
                            startAngle = 135f,
                            sweepAngle = 270f * animated,
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Spacer(Modifier.height(NnSpacing.sm))
                Column(Modifier.padding(start = NnSpacing.md)) {
                    Text(
                        text = value ?: stringResource(R.string.signal_band_unknown),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (value == null) stringResource(R.string.signal_unavailable_reason) else hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (band == null) {
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = formatter.digits("0"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
