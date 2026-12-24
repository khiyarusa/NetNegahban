package com.netnegahban.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.core.platform.ConnectionMonitor
import com.netnegahban.app.ui.components.pressScale
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing
import com.netnegahban.app.ui.theme.OfflineGrey

/** Tests/previews override live connection state without radio/platform APIs. */
val LocalConnectionOverride = staticCompositionLocalOf<ConnectionSnapshot?> { null }

@Composable
fun rememberConnectionSnapshot(): ConnectionSnapshot {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(ConnectionSnapshot()) }
    DisposableEffect(context) {
        val monitor = ConnectionMonitor(context.applicationContext)
        monitor.start { snapshot = it }
        onDispose { monitor.stop() }
    }
    return snapshot
}

private fun qualityTextRes(q: SignalQuality): Int = when (q) {
    SignalQuality.EXCELLENT -> R.string.connection_quality_excellent
    SignalQuality.GOOD -> R.string.connection_quality_good
    SignalQuality.FAIR -> R.string.connection_quality_fair
    SignalQuality.POOR -> R.string.connection_quality_poor
    SignalQuality.UNKNOWN -> R.string.connection_quality_unknown
    SignalQuality.OFFLINE -> R.string.connection_quality_offline
}

@Composable
private fun qualityColor(q: SignalQuality): Color = when (q) {
    SignalQuality.EXCELLENT, SignalQuality.GOOD -> MaterialTheme.colorScheme.primary
    SignalQuality.FAIR -> MaterialTheme.colorScheme.secondary
    SignalQuality.POOR -> MaterialTheme.colorScheme.error
    SignalQuality.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    SignalQuality.OFFLINE -> OfflineGrey
}

@Composable
fun ConnectionHeroLive(
    snapshot: ConnectionSnapshot,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    val interaction = remember { MutableInteractionSource() }
    val qColor by animateColorAsState(
        targetValue = qualityColor(snapshot.quality),
        animationSpec = tween(if (motion) NnMotion.STANDARD_MS else 0),
        label = "heroQualityColor",
    )
    val qualityWord = stringResource(qualityTextRes(snapshot.quality))
    val transportLabel = when (snapshot.transport) {
        Transport.WIFI -> stringResource(R.string.connection_transport_wifi)
        Transport.MOBILE -> stringResource(R.string.connection_transport_mobile)
        Transport.ETHERNET -> stringResource(R.string.connection_transport_ethernet)
        Transport.NONE, Transport.UNKNOWN -> stringResource(R.string.connection_transport_unknown)
    }
    val displayed = snapshot.copy(transport = snapshot.transport, quality = snapshot.quality)
    val title: String
    val subtitle: String
    when {
        displayed.airplaneMode -> {
            title = stringResource(R.string.connection_airplane_title)
            subtitle = stringResource(R.string.connection_airplane_body)
        }
        displayed.transport == Transport.NONE -> {
            title = stringResource(R.string.connection_no_internet_title)
            subtitle = stringResource(R.string.connection_no_internet_body)
        }
        displayed.captivePortal -> {
            title = stringResource(R.string.connection_captive_title)
            subtitle = stringResource(R.string.connection_captive_body)
        }
        else -> {
            title = displayed.operatorName?.takeIf { it.isNotBlank() } ?: when (displayed.transport) {
                Transport.WIFI -> stringResource(R.string.connection_wifi_connected)
                Transport.ETHERNET -> stringResource(R.string.connection_transport_ethernet)
                Transport.MOBILE -> stringResource(R.string.connection_transport_mobile)
                else -> stringResource(R.string.connection_transport_unknown)
            }
            subtitle = when {
                displayed.quality == SignalQuality.UNKNOWN && displayed.transport == Transport.WIFI ->
                    stringResource(R.string.connection_wifi_connected)
                displayed.quality == SignalQuality.UNKNOWN ->
                    stringResource(R.string.connection_signal_unavailable)
                displayed.transport == Transport.WIFI ->
                    "${stringResource(R.string.connection_transport_wifi)} • $qualityWord"
                else -> qualityWord
            }
        }
    }
    val desc = "$title، $subtitle"
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(NnRadius.lg))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        qColor.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface),
                    ),
                ),
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onTap,
            )
            .semantics { contentDescription = desc }
            .padding(horizontal = NnSpacing.xl, vertical = NnSpacing.xl),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(qColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    when (snapshot.transport) {
                        Transport.WIFI -> WifiGlyph(qColor)
                        Transport.ETHERNET -> EthernetGlyph(qColor)
                        else -> SignalBars(level = snapshot.signalLevel, color = qColor)
                    }
                }
                Spacer(Modifier.width(NnSpacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_live_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    AnimatedContent(
                        targetState = title,
                        transitionSpec = { fadeIn(tween(if (motion) NnMotion.MICRO_MS else 0)).togetherWith(fadeOut(tween(if (motion) NnMotion.MICRO_MS else 0))) },
                        label = "heroTitle",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (displayed.quality == SignalQuality.OFFLINE || displayed.airplaneMode) OfflineGrey else qColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (displayed.transport != Transport.NONE && !displayed.airplaneMode && !displayed.captivePortal) {
                Spacer(Modifier.height(NnSpacing.md))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (displayed.transport == Transport.MOBILE && displayed.rat != Rat.UNKNOWN) {
                        InfoChip(ratLabel(displayed.rat), qColor)
                    }
                    InfoChip(transportLabel, MaterialTheme.colorScheme.onSurfaceVariant)
                    if (displayed.vpn) {
                        InfoChip(
                            stringResource(R.string.connection_vpn_chip),
                            MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (displayed.roaming) {
                        InfoChip(
                            stringResource(R.string.connection_roaming_chip),
                            MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (displayed.metered && displayed.transport != Transport.MOBILE) {
                        InfoChip(
                            stringResource(R.string.connection_metered_chip),
                            MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ratLabel(rat: Rat): String = when (rat) {
    Rat.GSM_2G -> stringResource(R.string.connection_rat_2g)
    Rat.UMTS_3G -> stringResource(R.string.connection_rat_3g)
    Rat.LTE_4G -> stringResource(R.string.connection_rat_4g)
    Rat.NR_5G -> stringResource(R.string.connection_rat_5g)
    Rat.UNKNOWN -> ""
}

@Composable
private fun InfoChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NnRadius.pill))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = NnSpacing.md, vertical = 4.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
private fun SignalBars(level: Int, color: Color) {
    val motion = LocalMotionEnabled.current
    val animatedLevel by animateFloatAsState(
        targetValue = level.coerceIn(0, 4).toFloat(),
        animationSpec = if (motion) spring(dampingRatio = 0.7f, stiffness = 500f) else tween(0),
        label = "signalBars",
    )
    val inactive = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = Modifier.size(width = 28.dp, height = 22.dp)) {
        val gap = size.width / 10f
        val barWidth = (size.width - gap * 3) / 4f
        for (i in 0..3) {
            val activeFraction = (animatedLevel - i).coerceIn(0f, 1f)
            val fullHeight = size.height * (0.38f + 0.2f * i)
            val barHeight = fullHeight * (0.55f + 0.45f * activeFraction)
            val left = i * (barWidth + gap)
            val top = size.height - barHeight
            drawRoundRect(
                color = if (activeFraction > 0.02f) color.copy(alpha = 0.35f + 0.65f * activeFraction) else inactive,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun WifiGlyph(color: Color) {
    Canvas(modifier = Modifier.size(width = 24.dp, height = 20.dp)) {
        val stroke = 2.5.dp.toPx()
        val center = Offset(size.width / 2f, size.height * 0.86f)
        drawCircle(color = color, radius = stroke, center = center)
        for (i in 1..3) {
            val radius = size.width * (0.20f + 0.14f * i)
            drawArc(
                color = color.copy(alpha = 0.9f - i * 0.12f),
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun EthernetGlyph(color: Color) {
    val inactive = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = Modifier.size(width = 24.dp, height = 20.dp)) {
        val h = 3.dp.toPx()
        val gap = 5.dp.toPx()
        for (i in 0..2) {
            drawRoundRect(
                color = if (i == 0) color else color.copy(alpha = 0.55f),
                topLeft = Offset(0f, i * (h + gap)),
                size = Size(size.width - i * 4.dp.toPx(), h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx()),
            )
        }
        drawCircle(color = inactive, radius = 1.5.dp.toPx(), center = Offset(size.width - 2.dp.toPx(), size.height - 6.dp.toPx()))
    }
}

private fun Color.compositeOver(background: Color): Color {
    val alpha = this.alpha
    return Color(
        red = red * alpha + background.red * (1 - alpha),
        green = green * alpha + background.green * (1 - alpha),
        blue = blue * alpha + background.blue * (1 - alpha),
        alpha = 1f,
    )
}
