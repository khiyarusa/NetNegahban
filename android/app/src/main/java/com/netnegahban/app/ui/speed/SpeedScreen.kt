package com.netnegahban.app.ui.speed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netnegahban.app.R
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.BufferbloatGrade
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedPhaseOption
import com.netnegahban.app.core.model.SpeedProgress
import com.netnegahban.app.core.model.SpeedResult
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.components.LiveGraph
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.connection.rememberConnectionSnapshot
import com.netnegahban.app.ui.i18n.ErrorMessages
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing
import kotlin.math.ln

@Composable
fun SpeedRoute(
    onBack: () -> Unit,
    viewModel: SpeedViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val override = LocalConnectionOverride.current
    val connection = override ?: rememberConnectionSnapshot()
    val metered = connection.metered && connection.transport == Transport.MOBILE
    SpeedScreenContent(
        state = state,
        metered = metered,
        onBack = onBack,
        onSelectMode = viewModel::selectMode,
        onStart = viewModel::start,
        onCancel = viewModel::cancel,
        onRetry = viewModel::resetToPreTest,
    )
}

@Composable
fun SpeedScreenContent(
    state: SpeedUiState,
    metered: Boolean,
    onBack: () -> Unit,
    onSelectMode: (SpeedModeOption) -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NnTopBar(title = stringResource(R.string.home_speed_title), onBack = onBack)
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                fadeIn(tween(if (motion) NnMotion.STANDARD_MS else 0))
                    .togetherWith(fadeOut(tween(if (motion) NnMotion.MICRO_MS else 0)))
            },
            label = "speedState",
            modifier = Modifier.weight(1f),
        ) { current ->
            when (current) {
                is SpeedUiState.PreTest -> PreTestContent(current, metered, onSelectMode, onStart)
                is SpeedUiState.Running -> RunningContent(current, onCancel)
                is SpeedUiState.Result -> ResultContent(current, onRetry, onBack)
                is SpeedUiState.Partial -> PartialContent(current, onRetry, onBack)
                is SpeedUiState.Failed -> FailedContent(current, onRetry, onBack)
            }
        }
    }
}

@Composable
private fun PreTestContent(
    state: SpeedUiState.PreTest,
    metered: Boolean,
    onSelectMode: (SpeedModeOption) -> Unit,
    onStart: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.speed_server_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.speed_server_cloudflare),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = state.serverCity,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        NnCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(NnSpacing.sm))
                    Text(
                        text = stringResource(R.string.speed_data_warning_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(NnSpacing.md))
                ModeOption(
                    label = stringResource(R.string.speed_mode_low),
                    detail = stringResource(R.string.speed_mode_low_desc),
                    selected = state.mode == SpeedModeOption.LOW,
                    onClick = { onSelectMode(SpeedModeOption.LOW) },
                )
                Spacer(Modifier.height(NnSpacing.sm))
                ModeOption(
                    label = stringResource(R.string.speed_mode_normal),
                    detail = stringResource(R.string.speed_mode_normal_desc),
                    selected = state.mode == SpeedModeOption.NORMAL,
                    onClick = { onSelectMode(SpeedModeOption.NORMAL) },
                )
                Spacer(Modifier.height(NnSpacing.sm))
                ModeOption(
                    label = stringResource(R.string.speed_mode_full),
                    detail = stringResource(R.string.speed_mode_full_desc),
                    selected = state.mode == SpeedModeOption.FULL,
                    onClick = { onSelectMode(SpeedModeOption.FULL) },
                )
                Spacer(Modifier.height(NnSpacing.md))
                Text(
                    text = stringResource(
                        R.string.speed_data_warning_body,
                        formatter.bytes(state.mode.capBytes),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(R.string.speed_data_used_mode_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (metered) {
            NnCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.speed_metered_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        text = stringResource(R.string.speed_metered_confirmed_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(NnSpacing.xs))
        NnPrimaryButton(
            text = stringResource(
                if (metered) R.string.speed_metered_confirm_button else R.string.speed_start_button,
            ),
            onClick = onStart,
        )
        Spacer(Modifier.height(NnSpacing.xl))
    }
}

@Composable
private fun ModeOption(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        label = "modeContainer",
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NnRadius.md))
            .background(container)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = contentColor)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) contentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

fun gaugeFraction(bps: Long): Float {
    if (bps <= 0L) return 0f
    val minBps = 100_000.0
    val maxBps = 1_000_000_000.0
    val fraction = ln(1.0 + bps.toDouble() / minBps) / ln(1.0 + maxBps / minBps)
    return fraction.coerceIn(0.01, 1.0).toFloat()
}

@Composable
private fun RunningContent(
    state: SpeedUiState.Running,
    onCancel: () -> Unit,
) {
    val motion = LocalMotionEnabled.current
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    val targetFraction = gaugeFraction(state.progress.instantBps)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(if (motion) NnMotion.GAUGE_MS else 0),
        label = "speedGauge",
    )
    val isUpload = state.progress.phase == SpeedPhaseOption.UPLOAD
    val gaugeColor by animateColorAsState(
        targetValue = if (isUpload) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(if (motion) NnMotion.MICRO_MS else 0),
        label = "gaugeColor",
    )
    val phaseLabel = when (state.progress.phase) {
        SpeedPhaseOption.DOWNLOAD -> stringResource(R.string.speed_running_phase)
        SpeedPhaseOption.UPLOAD -> stringResource(R.string.speed_running_upload_phase)
        SpeedPhaseOption.FINISHING -> stringResource(R.string.speed_result_title)
        else -> stringResource(R.string.speed_running_prepare)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = phaseLabel,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
        )
        Spacer(Modifier.height(NnSpacing.xl))
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center,
        ) {
            val primary = gaugeColor
            val track = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 18.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = track,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = primary,
                    startAngle = 135f,
                    sweepAngle = 270f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatter.bitrate(state.progress.instantBps),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = NnSpacing.sm),
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(
                        R.string.speed_running_elapsed,
                        formatter.number(state.progress.elapsedMs / 1000.0, 1),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(NnSpacing.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
            InfoPill(
                stringResource(
                    R.string.speed_running_data_used,
                    formatter.bytes(state.progress.bytesSoFar),
                ),
            )
            InfoPill(
                stringResource(
                    R.string.speed_running_connections,
                    formatter.digits(state.progress.connectionsActive.toString()),
                ),
            )
        }
        state.progress.loadedPingUs?.let { loaded ->
            Spacer(Modifier.height(NnSpacing.sm))
            InfoPill(
                stringResource(
                    R.string.speed_running_loaded_ping,
                    formatter.latency(loaded / 1000.0),
                ),
            )
        }
        Spacer(Modifier.height(NnSpacing.xl))
        LiveGraph(
            history = state.history,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )
        Spacer(Modifier.height(NnSpacing.xxl))
        NnSecondaryButton(text = stringResource(R.string.speed_cancel_button), onClick = onCancel)
        Spacer(Modifier.height(NnSpacing.xl))
    }
}

@Composable
private fun InfoPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NnRadius.pill))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = NnSpacing.md, vertical = NnSpacing.xs),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ResultContent(
    state: SpeedUiState.Result,
    onRetry: () -> Unit,
    onDone: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showGradeInfo by rememberSaveable { mutableStateOf(false) }
    if (showGradeInfo) {
        AlertDialog(
            onDismissRequest = { showGradeInfo = false },
            title = { Text(stringResource(R.string.speed_grade_sheet_title)) },
            text = { Text(stringResource(R.string.speed_grade_sheet_body)) },
            confirmButton = {
                TextButton(onClick = { showGradeInfo = false }) {
                    Text(stringResource(R.string.speed_grade_close))
                }
            },
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        NnCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.speed_result_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NnSpacing.sm))
                Text(
                    text = formatter.bitrate(state.result.downloadBps),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { contentDescription = formatter.bitrate(state.result.downloadBps) },
                )
                Text(
                    text = stringResource(R.string.speed_result_download_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NnSpacing.md))
                val largeText = LocalDensity.current.fontScale >= 1.5f
                if (largeText) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(NnSpacing.md),
                    ) {
                        UploadMetric(state.result, formatter)
                        if (state.result.grade != null) {
                            GradeChip(state.result.grade, onClick = { showGradeInfo = true })
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        UploadMetric(state.result, formatter)
                        if (state.result.grade != null) {
                            GradeChip(state.result.grade, onClick = { showGradeInfo = true })
                        }
                    }
                }
                Spacer(Modifier.height(NnSpacing.md))
                Text(
                    text = stringResource(verdictRes(state.verdict)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(NnSpacing.sm))
            Text(
                text = stringResource(R.string.speed_result_saved),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                ResultRow(
                    stringResource(R.string.speed_result_bytes_label),
                    formatter.bytes(state.result.bytesUsed),
                )
                ResultRow(
                    stringResource(R.string.speed_result_samples_label),
                    formatter.digits(state.result.samples.toString()),
                )
                ResultRow(
                    stringResource(R.string.speed_result_confidence_label),
                    stringResource(confidenceRes(state.result.confidence)),
                )
                ResultRow(
                    stringResource(R.string.speed_server_label),
                    "${stringResource(R.string.speed_server_cloudflare)} — ${state.result.serverCity}",
                )
                ResultRow(
                    stringResource(R.string.speed_result_idle_ping),
                    state.result.idlePingUs?.let { formatter.latency(it / 1000.0) }
                        ?: stringResource(R.string.speed_result_ping_unavailable),
                )
                if (state.result.loadedDownUs != null || state.result.loadedUpUs != null) {
                    val worst = listOfNotNull(state.result.loadedDownUs, state.result.loadedUpUs).maxOrNull()
                    ResultRow(
                        stringResource(R.string.speed_result_loaded_down),
                        worst?.let { formatter.latency(it / 1000.0) }
                            ?: stringResource(R.string.speed_result_ping_unavailable),
                    )
                }
                ResultRow(
                    stringResource(R.string.speed_result_method_note),
                    "",
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(stringResource(R.string.speed_result_details))
                }
                AnimatedVisibility(visible = expanded) {
                    Column {
                        ResultRow(
                            stringResource(R.string.speed_result_duration_label),
                            stringResource(
                                R.string.speed_running_elapsed,
                                formatter.number(state.result.durationMs / 1000.0, 1),
                            ),
                        )
                        ResultRow(
                            stringResource(R.string.speed_result_connections_label),
                            formatter.digits(state.result.connectionsPeak.toString()),
                        )
                        ResultRow(stringResource(R.string.speed_result_server_id), state.result.serverId)
                    }
                }
            }
        }
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = stringResource(R.string.speed_use_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(NnSpacing.sm))
                ResultRow(
                    stringResource(R.string.speed_use_stream),
                    stringResource(useVerdictRes(SpeedVerdicts.streamingVerdict(state.result.downloadBps))),
                )
                ResultRow(
                    stringResource(R.string.speed_use_call),
                    stringResource(
                        useVerdictRes(
                            SpeedVerdicts.callVerdict(
                                state.result.downloadBps,
                                state.result.uploadBps,
                                state.result.idlePingUs,
                            ),
                        ),
                    ),
                )
                ResultRow(
                    stringResource(R.string.speed_use_gaming),
                    stringResource(
                        useVerdictRes(
                            SpeedVerdicts.gamingVerdict(state.result.downloadBps, state.result.idlePingUs),
                        ),
                    ),
                )
            }
        }
        val readiness = CoreFacade.computeReadinessScores(
            downloadBps = state.result.downloadBps,
            uploadBps = state.result.uploadBps ?: 0L,
            pingMs = (state.result.idlePingUs ?: state.result.loadedDownUs ?: 0L) / 1000.0,
            jitterMs = ((state.result.bloatDeltaUs ?: 0L) / 1000.0),
            lossBp = 0,
        )
        if (readiness.isNotEmpty()) {
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.readiness_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    readiness.forEach { item ->
                        val label = when (item.id) {
                            "video_call" -> R.string.readiness_video_call
                            "streaming_sd" -> R.string.readiness_streaming_sd
                            "streaming_hd" -> R.string.readiness_streaming_hd
                            "streaming_4k" -> R.string.readiness_streaming_4k
                            else -> R.string.readiness_browsing
                        }
                        val verdictRes = when (item.verdict) {
                            "ready" -> R.string.readiness_ready
                            "limited" -> R.string.readiness_limited
                            else -> R.string.readiness_not_ready
                        }
                        val factorRes = when (item.limitingFactor) {
                            "ping" -> R.string.readiness_factor_ping
                            "jitter" -> R.string.readiness_factor_jitter
                            "loss" -> R.string.readiness_factor_loss
                            "download" -> R.string.readiness_factor_download
                            "upload" -> R.string.readiness_factor_upload
                            else -> R.string.readiness_factor_none
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = NnSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${stringResource(verdictRes)} · ${stringResource(R.string.readiness_limiting, stringResource(factorRes))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.readiness_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        NnPrimaryButton(text = stringResource(R.string.speed_result_retry), onClick = onRetry)
        NnSecondaryButton(text = stringResource(R.string.speed_result_done), onClick = onDone)
        Spacer(Modifier.height(NnSpacing.lg))
    }
}

@Composable
private fun UploadMetric(result: SpeedResult, formatter: Formatters) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.speed_result_upload_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = result.uploadBps?.let { formatter.bitrate(it) }
                ?: if (result.uploadFailed) {
                    stringResource(R.string.speed_result_upload_failed)
                } else {
                    stringResource(R.string.speed_result_ping_unavailable)
                },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GradeChip(grade: BufferbloatGrade, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(NnRadius.pill))
            .clickable(onClick = onClick)
            .padding(horizontal = NnSpacing.md, vertical = NnSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.speed_result_bufferbloat),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                R.string.speed_grade_chip,
                stringResource(gradeRes(grade)),
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NnSpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PartialContent(
    state: SpeedUiState.Partial,
    onRetry: () -> Unit,
    onDone: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.speed_partial_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.speed_partial_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = state.partialBps?.let { formatter.bitrate(it) }
                ?: stringResource(R.string.speed_partial_no_value),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        NnPrimaryButton(text = stringResource(R.string.speed_result_retry), onClick = onRetry)
        NnSecondaryButton(text = stringResource(R.string.speed_result_done), onClick = onDone)
    }
}

@Composable
private fun FailedContent(
    state: SpeedUiState.Failed,
    onRetry: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(44.dp),
        )
        Text(
            text = stringResource(R.string.speed_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(ErrorMessages.stringResForCode(state.code)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NnPrimaryButton(text = stringResource(R.string.speed_error_retry), onClick = onRetry)
        NnSecondaryButton(text = stringResource(R.string.speed_result_done), onClick = onDone)
    }
}

private fun verdictRes(verdict: SpeedVerdict): Int = when (verdict) {
    SpeedVerdict.SIMPLE_TASKS, SpeedVerdict.NONE -> R.string.speed_result_verdict_simple
    SpeedVerdict.HD_VIDEO -> R.string.speed_result_verdict_hd
    SpeedVerdict.FOUR_K_GAMING -> R.string.speed_result_verdict_4k
    SpeedVerdict.EXCELLENT -> R.string.speed_result_verdict_excellent
}

private fun confidenceRes(confidence: ResultConfidence): Int = when (confidence) {
    ResultConfidence.HIGH -> R.string.speed_result_confidence_high
    ResultConfidence.MEDIUM -> R.string.speed_result_confidence_medium
    ResultConfidence.LOW -> R.string.speed_result_confidence_low
}

private fun gradeRes(grade: BufferbloatGrade): Int = when (grade) {
    BufferbloatGrade.A -> R.string.speed_grade_a
    BufferbloatGrade.B -> R.string.speed_grade_b
    BufferbloatGrade.C -> R.string.speed_grade_c
    BufferbloatGrade.D -> R.string.speed_grade_d
    BufferbloatGrade.E -> R.string.speed_grade_e
    BufferbloatGrade.F -> R.string.speed_grade_f
}

private fun useVerdictRes(verdict: UseVerdict): Int = when (verdict) {
    UseVerdict.GOOD -> R.string.speed_use_verdict_good
    UseVerdict.OK -> R.string.speed_use_verdict_ok
    UseVerdict.NOT -> R.string.speed_use_verdict_not
}
