package com.netnegahban.app.ui.wifi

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.WifiSnapshot
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.core.platform.WifiRepository
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnSkeleton
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface WifiUiState {
    object Loading : WifiUiState
    data class Denied(val currentOnly: WifiSnapshot?) : WifiUiState
    data class Content(val snapshot: WifiSnapshot) : WifiUiState
}

@Composable
fun WifiRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<WifiUiState>(WifiUiState.Loading) }
    var fallback by remember { mutableStateOf(false) }
    var walking by remember { mutableStateOf(false) }
    var walkRssi by remember { mutableStateOf<Int?>(null) }

    fun load(allowScan: Boolean = true) {
        state = WifiUiState.Loading
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (!PermissionPlatform.hasLocationPermission(context)) {
                    val snap = runCatching { WifiRepository.snapshot(context, allowScan = false) }.getOrNull()
                    WifiUiState.Denied(snap)
                } else {
                    val snap = runCatching { WifiRepository.snapshot(context, allowScan) }.getOrNull()
                    if (snap == null) WifiUiState.Denied(null) else WifiUiState.Content(snap)
                }
            }
            state = result
        }
    }
    LaunchedEffect(Unit) { load() }

    LaunchedEffect(walking) {
        while (walking) {
            walkRssi = withContext(Dispatchers.IO) { WifiRepository.currentRssi(context) }
            delay(1000)
        }
    }
    DisposableEffect(Unit) { onDispose { walking = false } }

    WifiScreenContent(
        state = state,
        fallback = fallback,
        walking = walking,
        walkRssi = walkRssi,
        onBack = onBack,
        onRefresh = { load() },
        onOpenSettings = {
            falling@ run {
                val ok = runCatching {
                    context.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                    true
                }.getOrDefault(false)
                fallback = !ok
                load()
            }
        },
        onToggleWalk = {
            walking = !walking
            if (!walking) walkRssi = null
        },
    )
}

@Composable
fun WifiScreenContent(
    state: WifiUiState,
    fallback: Boolean,
    walking: Boolean,
    walkRssi: Int?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleWalk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    val motion = LocalMotionEnabled.current
    var showGuide by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.wifi_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            when (state) {
                WifiUiState.Loading -> {
                    Text(
                        text = stringResource(R.string.wifi_scan_age, formatter.digits("0")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NnSkeleton(lines = 4)
                }
                is WifiUiState.Denied -> {
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                text = stringResource(R.string.wifi_denied_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(NnSpacing.sm))
                            Text(
                                text = stringResource(R.string.wifi_denied_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.lg))
                            NnPrimaryButton(text = stringResource(R.string.wifi_denied_cta), onClick = onOpenSettings)
                            if (fallback) {
                                Spacer(Modifier.height(NnSpacing.sm))
                                Text(
                                    text = stringResource(R.string.dns_settings_fallback),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(NnSpacing.sm))
                            NnSecondaryButton(text = stringResource(R.string.wifi_refresh), onClick = onRefresh)
                        }
                    }
                    if (state.currentOnly != null) {
                        Text(
                            text = stringResource(R.string.wifi_current_only),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CurrentWifiCard(state.currentOnly, formatter)
                    }
                }
                is WifiUiState.Content -> {
                    val snap = state.snapshot
                    CurrentWifiCard(snap, formatter)
                    if (snap.throttled) {
                        Text(
                            text = stringResource(R.string.wifi_throttled),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(
                                R.string.wifi_scan_age,
                                formatter.digits(((System.currentTimeMillis() - snap.lastScanMs).coerceAtLeast(0L) / 1000L).toString()),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        NnChip(text = stringResource(R.string.wifi_refresh), onClick = onRefresh)
                    }
                    if (snap.networks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.wifi_no_networks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.wifi_channel_graph),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        ChannelGraph(snap, formatter, motion)
                        NnCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.wifi_recommend_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Spacer(Modifier.height(NnSpacing.xs))
                                Text(
                                    text = stringResource(
                                        R.string.wifi_recommend,
                                        formatter.digits(snap.analysis.recommendedChannel.toString()),
                                        stringResource(
                                            if (snap.analysis.recommendedBand == "5ghz") R.string.wifi_band_5
                                            else R.string.wifi_band_24,
                                        ),
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.wifi_recommend_reason),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(NnSpacing.xs))
                                NnChip(
                                    text = stringResource(
                                        R.string.wifi_confidence,
                                        formatter.digits((snap.analysis.confidence * 100).toInt().toString()),
                                    ),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.wifi_walk_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        NnCard(modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                val shown = walkRssi ?: snap.currentRssiDbm
                                Text(
                                    text = if (shown != null) {
                                        stringResource(R.string.wifi_walk_value, formatter.digits(shown.toString()))
                                    } else {
                                        stringResource(R.string.home_state_unknown)
                                    },
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.wifi_walk_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(NnSpacing.md))
                                NnChip(
                                    text = stringResource(if (walking) R.string.wifi_walk_stop else R.string.wifi_walk_start),
                                    selected = walking,
                                    onClick = onToggleWalk,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.wifi_neighbours),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        snap.networks.forEach { n ->
                            NnCard(modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (n.hidden) stringResource(R.string.wifi_hidden) else n.ssid,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (n.own) NnChip(text = stringResource(R.string.wifi_own_badge), selected = true)
                                    }
                                    Spacer(Modifier.height(NnSpacing.xs))
                                    Text(
                                        text = "${stringResource(R.string.wifi_channel, formatter.digits(n.channel.toString()))} · ${stringResource(if (n.frequencyMhz >= 4900) R.string.wifi_band_5 else R.string.wifi_band_24)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${stringResource(R.string.wifi_signal)}: ${formatter.digits(n.signalDbm.toString())} dBm · ${stringResource(R.string.wifi_security)}: ${n.security}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (n.security == "OPEN") {
                                        Text(
                                            text = stringResource(R.string.wifi_open_warning),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showGuide = !showGuide }) {
                        Text(stringResource(R.string.wifi_router_guide))
                    }
                    if (showGuide) {
                        Text(
                            text = stringResource(R.string.wifi_router_guide_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.wifi_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NnSecondaryButton(text = stringResource(R.string.wifi_refresh), onClick = onRefresh)
                }
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}

@Composable
private fun CurrentWifiCard(snap: WifiSnapshot, formatter: Formatters) {
    val own = snap.networks.firstOrNull { it.own }
    NnCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
    ) {
        Column {
            Text(
                text = snap.currentSsid?.let { formatter.isolate(it) } ?: stringResource(R.string.wifi_no_networks),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            val rssi = snap.currentRssiDbm
            if (rssi != null) {
                Text(
                    text = "${stringResource(R.string.wifi_signal)}: ${formatter.digits(rssi.toString())} dBm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (own != null) {
                Text(
                    text = "${stringResource(R.string.wifi_channel, formatter.digits(own.channel.toString()))} · ${stringResource(if (own.frequencyMhz >= 4900) R.string.wifi_band_5 else R.string.wifi_band_24)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChannelGraph(snap: WifiSnapshot, formatter: Formatters, motion: Boolean) {
    val scores = remember(snap.analysis) { snap.analysis.scores.filter { it.band == snap.analysis.recommendedBand } }
    val maxScore = (scores.maxOfOrNull { it.congestion } ?: 0.0).coerceAtLeast(0.0001)
    val animated by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(if (motion) NnMotion.STANDARD_MS else 0),
        label = "wifiBars",
    )
    val summary = stringResource(
        R.string.wifi_recommend,
        formatter.digits(snap.analysis.recommendedChannel.toString()),
        stringResource(if (snap.analysis.recommendedBand == "5ghz") R.string.wifi_band_5 else R.string.wifi_band_24),
    )
    val barColor = MaterialTheme.colorScheme.primary
    val ownColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics { contentDescription = summary },
    ) {
        val count = scores.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
        for (i in 0 until count) {
            val s = scores[i]
            val fraction = (s.congestion / maxScore).coerceIn(0.0, 1.0).toFloat() * animated
            val h = (size.height * fraction).coerceAtLeast(2f)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f),
            )
            drawRoundRect(
                color = if (s.ownNetwork) ownColor else if (s.channel == snap.analysis.recommendedChannel) barColor else barColor.copy(alpha = 0.55f),
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 3f, barWidth / 3f),
            )
        }
    }
}
