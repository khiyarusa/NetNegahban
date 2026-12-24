package com.netnegahban.app.ui.ping

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netnegahban.app.R
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.PingMethod
import com.netnegahban.app.core.model.PingResultData
import com.netnegahban.app.core.model.PingTarget
import com.netnegahban.app.core.model.PingValidation
import com.netnegahban.app.core.model.PingVerdicts
import com.netnegahban.app.core.model.TargetError
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.core.platform.PingPlatform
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

@Composable
fun PingRoute(onBack: () -> Unit, viewModel: PingViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val gateway = remember(context) { PingPlatform.localGatewayHost(context) }
    val presets = remember(gateway) { PingValidation.presets(gateway) }
    val connection = LocalConnectionOverride.current ?: rememberConnectionSnapshot()
    PingScreenContent(
        state = state,
        presets = presets,
        gateway = gateway,
        networkAvailable = connection.transport != Transport.NONE && !connection.airplaneMode,
        onBack = onBack,
        onSelectTarget = viewModel::selectTarget,
        onCustomHostChange = viewModel::updateCustomHost,
        onStart = viewModel::start,
        onStartCustom = viewModel::startCustom,
        onCancel = viewModel::cancel,
        onRetry = viewModel::reset,
    )
}

@Composable
fun PingScreenContent(
    state: PingUiState,
    presets: List<PingTarget>,
    gateway: String?,
    networkAvailable: Boolean,
    onBack: () -> Unit,
    onSelectTarget: (PingTarget) -> Unit,
    onCustomHostChange: (String) -> Unit,
    onStart: (PingTarget) -> Unit,
    onStartCustom: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.ping_title), onBack = onBack)
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                fadeIn(tween(if (motion) NnMotion.STANDARD_MS else 0))
                    .togetherWith(fadeOut(tween(if (motion) NnMotion.MICRO_MS else 0)))
            },
            label = "pingState",
            modifier = Modifier.weight(1f),
        ) { current ->
            when (current) {
                is PingUiState.PreTest -> PingPreTest(
                    current, presets, gateway, onSelectTarget, onCustomHostChange, onStart, onStartCustom,
                )
                is PingUiState.Running -> PingRunning(current, onCancel)
                is PingUiState.Result -> PingResult(current, networkAvailable, onRetry, onBack)
                is PingUiState.Failed -> PingFailed(current.code, onRetry, onBack)
            }
        }
    }
}

@Composable
private fun targetLabel(target: PingTarget): String = when (target.id) {
    "gateway" -> stringResource(R.string.ping_target_gateway)
    "cloudflare_dns" -> stringResource(R.string.ping_target_cloudflare)
    "google_dns" -> stringResource(R.string.ping_target_google)
    else -> target.host
}

@Composable
private fun PingPreTest(
    state: PingUiState.PreTest,
    presets: List<PingTarget>,
    gateway: String?,
    onSelectTarget: (PingTarget) -> Unit,
    onCustomHostChange: (String) -> Unit,
    onStart: (PingTarget) -> Unit,
    onStartCustom: () -> Unit,
) {
    val customSelected = state.target?.id == "custom" || state.customHost.isNotBlank()
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.ping_target_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm),
        ) {
            presets.forEach { target ->
                NnChip(
                    text = targetLabel(target),
                    selected = state.target?.id == target.id,
                    onClick = { onSelectTarget(target) },
                )
            }
            NnChip(
                text = stringResource(R.string.ping_target_custom),
                selected = customSelected,
                onClick = { onSelectTarget(PingTarget("custom", "", 443, false)) },
            )
        }
        if (gateway == null) {
            Text(
                text = stringResource(R.string.ping_gateway_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (customSelected) {
            OutlinedTextField(
                value = state.customHost,
                onValueChange = onCustomHostChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.ping_custom_label)) },
                placeholder = { Text(stringResource(R.string.ping_custom_placeholder)) },
                isError = state.customError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            state.customError?.let { err ->
                Text(
                    text = stringResource(
                        if (err == TargetError.EMPTY) R.string.ping_custom_error_empty
                        else R.string.ping_custom_error_invalid,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = stringResource(R.string.ping_custom_port_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val selected = state.target
        if (selected != null && selected.id != "custom") {
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(targetLabel(selected), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (selected.id) {
                            "gateway" -> stringResource(R.string.ping_target_gateway_detail)
                            "cloudflare_dns" -> stringResource(R.string.ping_target_cloudflare_detail)
                            else -> stringResource(R.string.ping_target_google_detail)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        NnCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
            Text(
                text = stringResource(R.string.ping_method_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NnPrimaryButton(
            text = stringResource(R.string.ping_start_button),
            onClick = {
                when {
                    customSelected -> onStartCustom()
                    selected != null -> onStart(selected)
                    presets.isNotEmpty() -> onStart(presets.first())
                }
            },
        )
        Spacer(Modifier.height(NnSpacing.lg))
    }
}

@Composable
private fun MethodChip(method: PingMethod) {
    val text = when (method) {
        PingMethod.UDP_ECHO -> stringResource(R.string.ping_method_udp)
        PingMethod.TCP_CONNECT -> stringResource(R.string.ping_method_tcp)
        PingMethod.ICMP -> stringResource(R.string.ping_method_icmp)
    }
    Box(
        modifier = Modifier.clip(RoundedCornerShape(NnRadius.pill))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f))
            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.sm),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

@Composable
private fun PingRunning(state: PingUiState.Running, onCancel: () -> Unit) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    val progress = state.progress
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.ping_running_title, formatter.digits((progress?.total ?: 10).toString())),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = progress?.rttUs?.let {
                stringResource(R.string.ping_running_last, formatter.latency(it / 1000.0))
            } ?: stringResource(R.string.ping_running_waiting),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = NnSpacing.lg),
        )
        progress?.let {
            MethodChip(it.method)
            Text(
                text = stringResource(
                    R.string.ping_running_counts,
                    formatter.digits(it.received.toString()),
                    formatter.digits(it.sent.toString()),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LiveGraph(history = state.liveRtts, modifier = Modifier.fillMaxWidth().height(96.dp))
        NnSecondaryButton(text = stringResource(R.string.ping_cancel_button), onClick = onCancel)
        Spacer(Modifier.height(NnSpacing.lg))
    }
}

@Composable
private fun PingResult(
    state: PingUiState.Result,
    networkAvailable: Boolean,
    onRetry: () -> Unit,
    onDone: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    val result: PingResultData = state.result
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        if (result.received == 0) {
            NnCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.ping_all_lost_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(NnSpacing.sm))
                    Text(
                        text = stringResource(
                            if (!networkAvailable) R.string.ping_all_lost_network else R.string.ping_all_lost_target,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            MethodChip(result.method)
            NnPrimaryButton(text = stringResource(R.string.ping_result_retry), onClick = onRetry)
            NnSecondaryButton(text = stringResource(R.string.ping_result_done), onClick = onDone)
            return@Column
        }
        MethodChip(result.method)
        Text(
            text = stringResource(R.string.ping_result_median),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = result.p50Us?.let { formatter.latency(it / 1000.0) } ?: "—",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        val verdict = PingVerdicts.verdict(result.p50Us, result.jitterUs, result.lossBp)
        Text(
            text = stringResource(
                when (verdict) {
                    0 -> R.string.ping_verdict_stable
                    1 -> R.string.ping_verdict_ok
                    else -> R.string.ping_verdict_spiky
                },
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                PingRow(stringResource(R.string.ping_result_p95), result.p95Us?.let { formatter.latency(it / 1000.0) } ?: "—")
                PingRow(stringResource(R.string.ping_result_jitter), result.jitterUs?.let { formatter.latency(it / 1000.0) } ?: "—")
                PingRow(stringResource(R.string.ping_result_loss), formatter.percent(result.lossBp / 10_000.0))
                PingRow(
                    stringResource(
                        R.string.ping_result_received,
                        formatter.digits(result.received.toString()),
                        formatter.digits(result.sent.toString()),
                    ),
                    stringResource(
                        R.string.ping_result_minmax,
                        result.minUs?.let { formatter.latency(it / 1000.0) } ?: "—",
                        result.maxUs?.let { formatter.latency(it / 1000.0) } ?: "—",
                    ),
                )
                PingRow(stringResource(R.string.ping_result_target, targetLabel(state.target)), result.host)
                Text(
                    text = stringResource(R.string.ping_result_samples_note, formatter.digits(result.samples.size.toString())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = NnSpacing.sm),
                )
            }
        }
        val p50 = result.p50Us ?: 0L
        val spikes = result.samples.count { s ->
            val r = s.rttUs ?: return@count false
            p50 > 0 && r > p50 * 2 && r > 80_000
        }
        val gaming = CoreFacade.computeGamingScore(
            pingMs = p50 / 1000.0,
            jitterMs = (result.jitterUs ?: 0.0) / 1000.0,
            lossBp = result.lossBp,
            spikes = spikes,
            samples = result.samples.size.coerceAtLeast(1),
        )
        if (gaming != null) {
            val bandRes = when (gaming.band) {
                "excellent" -> R.string.gaming_band_excellent
                "good" -> R.string.gaming_band_good
                "fair" -> R.string.gaming_band_fair
                else -> R.string.gaming_band_poor
            }
            NnCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.gaming_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        NnChip(text = stringResource(bandRes), selected = gaming.band == "excellent" || gaming.band == "good")
                    }
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        text = "${formatter.digits(gaming.score.toString())} / 100",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${stringResource(R.string.gaming_ping_component)} ${formatter.digits(gaming.pingComponent.toString())} · " +
                            "${stringResource(R.string.gaming_jitter_component)} ${formatter.digits(gaming.jitterComponent.toString())} · " +
                            "${stringResource(R.string.gaming_loss_component)} ${formatter.digits(gaming.lossComponent.toString())} · " +
                            "${stringResource(R.string.gaming_spike_component)} ${formatter.digits(gaming.spikeComponent.toString())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.gaming_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        NnPrimaryButton(text = stringResource(R.string.ping_result_retry), onClick = onRetry)
        NnSecondaryButton(text = stringResource(R.string.ping_result_done), onClick = onDone)
        Spacer(Modifier.height(NnSpacing.lg))
    }
}

@Composable
private fun PingRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = NnSpacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PingFailed(code: Int, onRetry: () -> Unit, onDone: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.ping_failed_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(ErrorMessages.stringResForCode(code)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NnPrimaryButton(text = stringResource(R.string.ping_failed_retry), onClick = onRetry)
        NnSecondaryButton(text = stringResource(R.string.ping_result_done), onClick = onDone)
    }
}
