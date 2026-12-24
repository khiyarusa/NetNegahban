package com.netnegahban.app.ui.diagnosis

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.core.data.DiagnosisHistoryStore
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.ExportDiagnosisData
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.DiagnosisCauseData
import com.netnegahban.app.core.model.DiagnosisInputData
import com.netnegahban.app.core.model.DiagnosisReportData
import com.netnegahban.app.core.model.RecommendationData
import com.netnegahban.app.core.model.RecommendationsData
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.connection.rememberConnectionSnapshot
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DiagnosisUiState {
    object Intro : DiagnosisUiState
    object Running : DiagnosisUiState
    data class Result(val report: DiagnosisReportData, val recommendations: RecommendationsData? = null) : DiagnosisUiState
}

private fun causeTitle(id: String): Int = when (id) {
    "captive_portal" -> R.string.diagnosis_cause_captive_portal
    "no_connection" -> R.string.diagnosis_cause_no_connection
    "internet_unvalidated" -> R.string.diagnosis_cause_internet_unvalidated
    "packet_loss" -> R.string.diagnosis_cause_packet_loss
    "weak_signal" -> R.string.diagnosis_cause_weak_signal
    "dns_problem" -> R.string.diagnosis_cause_dns_problem
    "wifi_congestion" -> R.string.diagnosis_cause_wifi_congestion
    "high_latency" -> R.string.diagnosis_cause_high_latency
    "vpn_active" -> R.string.diagnosis_cause_vpn_active
    "background_usage" -> R.string.diagnosis_cause_background_usage
    "busy_hour" -> R.string.diagnosis_cause_busy_hour
    "roaming" -> R.string.diagnosis_cause_roaming
    "data_saver" -> R.string.diagnosis_cause_data_saver
    else -> R.string.diagnosis_healthy
}

private fun fixText(id: String): Int = when (id) {
    "open_captive_login" -> R.string.diagnosis_fix_open_captive_login
    "retry_test" -> R.string.diagnosis_fix_retry_test
    "turn_on_data_or_wifi" -> R.string.diagnosis_fix_turn_on_data_or_wifi
    "check_airplane" -> R.string.diagnosis_fix_check_airplane
    "check_router_internet" -> R.string.diagnosis_fix_check_router_internet
    "check_wifi_signal" -> R.string.diagnosis_fix_check_wifi_signal
    "move_closer_to_router" -> R.string.diagnosis_fix_move_closer_to_router
    "try_5ghz_or_band" -> R.string.diagnosis_fix_try_5ghz_or_band
    "walk_test" -> R.string.diagnosis_fix_walk_test
    "compare_resolvers" -> R.string.diagnosis_fix_compare_resolvers
    "private_dns_guidance" -> R.string.diagnosis_fix_private_dns_guidance
    "change_wifi_channel" -> R.string.diagnosis_fix_change_wifi_channel
    "try_5ghz" -> R.string.diagnosis_fix_try_5ghz
    "check_background_apps" -> R.string.diagnosis_fix_check_background_apps
    "compare_without_vpn" -> R.string.diagnosis_fix_compare_without_vpn
    "restrict_background_app" -> R.string.diagnosis_fix_restrict_background_app
    "retry_later" -> R.string.diagnosis_fix_retry_later
    "check_roaming_tariff" -> R.string.diagnosis_fix_check_roaming_tariff
    "check_data_saver" -> R.string.diagnosis_fix_check_data_saver
    else -> R.string.diagnosis_fix_retry_test
}

@Composable
fun DiagnosisRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val connection = rememberConnectionSnapshot()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<DiagnosisUiState>(DiagnosisUiState.Intro) }

    fun inputFor(snapshot: ConnectionSnapshot): DiagnosisInputData {
        val transport = when (snapshot.transport) {
            Transport.WIFI -> "wifi"
            Transport.MOBILE -> "mobile"
            Transport.ETHERNET -> "ethernet"
            Transport.NONE -> "none"
            Transport.UNKNOWN -> "unknown"
        }
        return DiagnosisInputData(
            transport = transport,
            validated = snapshot.validated,
            captivePortal = snapshot.captivePortal,
            vpn = snapshot.vpn,
            roaming = snapshot.roaming,
            signalPoor = snapshot.quality == SignalQuality.POOR || snapshot.quality == SignalQuality.OFFLINE,
            wifiCongested = snapshot.transport == Transport.WIFI && snapshot.quality == SignalQuality.FAIR,
        )
    }

    fun run() {
        state = DiagnosisUiState.Running
        scope.launch {
            val input = inputFor(connection)
            val report = withContext(Dispatchers.IO) { CoreFacade.diagnoseNetwork(input) }
            val recs = withContext(Dispatchers.IO) { CoreFacade.recommendNetwork(input) }
            if (report != null) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        DiagnosisHistoryStore(context.applicationContext).append(
                            ExportDiagnosisData(
                                createdAtMs = System.currentTimeMillis(),
                                healthy = report.healthy,
                                primaryCauseId = report.causes.firstOrNull()?.causeId,
                                causeIds = report.causes.map { it.causeId },
                                transport = input.transport,
                            ),
                        )
                    }
                }
            }
            state = DiagnosisUiState.Result(
                report ?: DiagnosisReportData(true, emptyList()),
                recs,
            )
        }
    }

    DiagnosisScreenContent(
        state = state,
        onBack = onBack,
        onStart = { run() },
        onAgain = { run() },
    )
}

@Composable
fun DiagnosisScreenContent(
    state: DiagnosisUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.diagnosis_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            when (state) {
                DiagnosisUiState.Intro -> {
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                text = stringResource(R.string.diagnosis_intro),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(NnSpacing.lg))
                            NnPrimaryButton(text = stringResource(R.string.diagnosis_start), onClick = onStart)
                        }
                    }
                }
                DiagnosisUiState.Running -> {
                    Text(
                        text = stringResource(R.string.diagnosis_running),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                is DiagnosisUiState.Result -> {
                    if (state.report.healthy) {
                        NnCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text(
                                    text = stringResource(R.string.diagnosis_healthy),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Spacer(Modifier.height(NnSpacing.sm))
                                Text(
                                    text = stringResource(R.string.diagnosis_healthy_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        state.report.causes.forEachIndexed { index, cause ->
                            CauseCard(index + 1, cause, formatter)
                        }
                    }
                    if (state.recommendations != null && state.recommendations.primary.isNotEmpty()) {
                        RecommendationsSection(state.recommendations, formatter)
                    }
                    NnPrimaryButton(text = stringResource(R.string.diagnosis_again), onClick = onAgain)
                }
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}

@Composable
private fun CauseCard(rank: Int, cause: DiagnosisCauseData, formatter: Formatters) {
    val confidenceRes = when (cause.confidence) {
        "high" -> R.string.diagnosis_confidence_high
        "medium" -> R.string.diagnosis_confidence_medium
        else -> R.string.diagnosis_confidence_low
    }
    NnCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatter.digits(rank.toString())}. ${stringResource(causeTitle(cause.causeId))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                NnChip(text = stringResource(confidenceRes), selected = cause.confidence == "high")
            }
            if (cause.evidence.isNotEmpty()) {
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = "${stringResource(R.string.diagnosis_evidence_label)}: " +
                        cause.evidence.joinToString(", ") { "${it.code}=${it.value}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(R.string.diagnosis_fixes_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            cause.fixStepIds.forEach { id ->
                Text(
                    text = "• ${stringResource(fixText(id))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun recTitle(id: String): Int = when (id) {
    "open_captive_login" -> R.string.rec_open_captive_login
    "restore_connection" -> R.string.rec_restore_connection
    "check_router" -> R.string.rec_check_router
    "private_dns" -> R.string.rec_private_dns
    "change_wifi_channel" -> R.string.rec_change_wifi_channel
    "improve_router_spot" -> R.string.rec_improve_router_spot
    "stabilize_link" -> R.string.rec_stabilize_link
    "limit_background" -> R.string.rec_limit_background
    "compare_without_vpn" -> R.string.rec_compare_without_vpn
    "retry_busy_hour" -> R.string.rec_retry_busy_hour
    "check_roaming" -> R.string.rec_check_roaming
    else -> R.string.rec_check_data_saver
}

private fun recEffect(id: String): Int = when (id) {
    "high" -> R.string.rec_effect_high
    "medium" -> R.string.rec_effect_medium
    else -> R.string.rec_effect_low
}

@Composable
private fun RecommendationsSection(recs: RecommendationsData, formatter: Formatters) {
    var showMore by remember { mutableStateOf(false) }
    Text(
        text = stringResource(R.string.rec_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
    recs.primary.forEach { r ->
        RecommendationCard(r, formatter)
    }
    if (recs.more.isNotEmpty()) {
        NnSecondaryButton(
            text = stringResource(R.string.rec_more),
            onClick = { showMore = !showMore },
        )
        if (showMore) {
            recs.more.forEach { r -> RecommendationCard(r, formatter) }
        }
    }
}

@Composable
private fun RecommendationCard(rec: RecommendationData, formatter: Formatters) {
    NnCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
    ) {
        Column {
            Text(
                text = stringResource(recTitle(rec.id)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = "${stringResource(R.string.rec_expected)}: ${stringResource(recEffect(rec.expectedEffect))} · ${stringResource(R.string.rec_effort)}: ${stringResource(recEffect(rec.effort))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            rec.stepIds.forEach { id ->
                Text(
                    text = "• ${stringResource(fixText(id))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.rec_step_verify),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
