package com.netnegahban.app.ui.dns

import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.ffi.CancelHandle
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.DnsMethodOption
import com.netnegahban.app.core.model.DnsRanking
import com.netnegahban.app.core.model.DnsResolverResultData
import com.netnegahban.app.core.model.DnsRunOutcome
import com.netnegahban.app.core.model.ResolverInfoData
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.ErrorMessages
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.launch

sealed interface DnsUiState {
    data class PreTest(val selectedIds: Set<String> = emptySet()) : DnsUiState
    object Running : DnsUiState
    data class Result(val results: List<DnsResolverResultData>) : DnsUiState
    data class Failed(val code: Int) : DnsUiState
}

private fun resolverName(id: String): String = when (id) {
    "cloudflare" -> "Cloudflare 1.1.1.1"
    "google" -> "Google 8.8.8.8"
    "quad9" -> "Quad9 9.9.9.9"
    "shecan" -> "Shecan 178.22.122.100"
    "403" -> "403.online 10.202.10.202"
    else -> id
}

private fun purposeRes(id: String): Int = when (id) {
    "shecan" -> R.string.dns_shecan_purpose
    "403" -> R.string.dns_403_purpose
    "quad9" -> R.string.dns_quad9_purpose
    else -> R.string.dns_global_purpose
}

@Composable
fun DnsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val catalogue = remember { CoreFacade.listResolvers() }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<DnsUiState>(DnsUiState.PreTest(catalogue.map { it.id }.toSet())) }
    var handle by remember { mutableStateOf<CancelHandle?>(null) }

    val start = {
        val cur = state as? DnsUiState.PreTest
        if (cur != null && cur.selectedIds.isNotEmpty()) {
            state = DnsUiState.Running
            scope.launch {
                val h = CoreFacade.createCancelHandle()
                handle = h
                val outcome = CoreFacade.runDnsBenchmark(cur.selectedIds.toList(), h)
                handle = null
                state = when (outcome) {
                    is DnsRunOutcome.Completed -> DnsUiState.Result(outcome.results)
                    is DnsRunOutcome.Failed -> DnsUiState.Failed(outcome.code)
                    is DnsRunOutcome.Cancelled -> DnsUiState.PreTest(cur.selectedIds)
                }
            }
        }
    }

    DnsScreenContent(
        state = state,
        catalogue = catalogue,
        onBack = onBack,
        onToggle = { id ->
            val cur = state as? DnsUiState.PreTest
            if (cur != null) {
                val next = if (id in cur.selectedIds) cur.selectedIds - id else cur.selectedIds + id
                if (next.isNotEmpty()) state = cur.copy(selectedIds = next)
            }
        },
        onStart = { start() },
        onCancel = { handle?.cancel() },
        onRetry = {
            handle?.cancel()
            state = DnsUiState.PreTest(catalogue.map { it.id }.toSet())
        },
        context = context,
    )
}

@Composable
fun DnsScreenContent(
    state: DnsUiState,
    catalogue: List<ResolverInfoData>,
    onBack: () -> Unit,
    onToggle: (String) -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    context: android.content.Context? = null,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    var showExplain by rememberSaveable { mutableStateOf(false) }
    var showGuidance by rememberSaveable { mutableStateOf(false) }
    var settingsFallback by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.dns_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.dns_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state) {
                is DnsUiState.PreTest -> {
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                            catalogue.forEach { resolver ->
                                NnChip(
                                    text = resolverName(resolver.id),
                                    selected = resolver.id in state.selectedIds,
                                    onClick = { onToggle(resolver.id) },
                                )
                                Text(
                                    text = stringResource(purposeRes(resolver.id)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.dns_current_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NnPrimaryButton(text = stringResource(R.string.dns_start), onClick = onStart)
                }
                DnsUiState.Running -> {
                    Text(
                        text = stringResource(R.string.dns_running),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    NnSecondaryButton(text = stringResource(R.string.dns_cancel), onClick = onCancel)
                }
                is DnsUiState.Result -> {
                    val ranked = DnsRanking.rank(state.results)
                    val recommended = DnsRanking.recommend(state.results, catalogue)
                    if (recommended != null) {
                        NnCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.dns_recommendation, resolverName(recommended.id)),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.dns_recommendation_reason),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.dns_recommendation_none),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    ranked.forEachIndexed { index, result ->
                        NnCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${index + 1}. ${resolverName(result.resolverId)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = result.medianUs?.let { formatter.latency(it / 1000.0) } ?: "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = "${stringResource(R.string.dns_worst)}: " +
                                        (result.worstUs?.let { formatter.latency(it / 1000.0) } ?: "—"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.dns_reliability,
                                        formatter.digits(result.successes.toString()),
                                        formatter.digits((result.successes + result.failures).toString()),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                                    NnChip(
                                        text = stringResource(
                                            when (result.method) {
                                                DnsMethodOption.UDP -> R.string.dns_method_udp
                                                DnsMethodOption.TCP_FALLBACK -> R.string.dns_method_tcp
                                                DnsMethodOption.SKIPPED -> R.string.dns_method_skipped
                                            },
                                        ),
                                    )
                                    if (result.hijackSuspected) {
                                        NnChip(text = stringResource(R.string.dns_hijack_chip), selected = true)
                                    }
                                }
                                Spacer(Modifier.height(NnSpacing.xs))
                                Text(
                                    text = stringResource(purposeRes(result.resolverId)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    NnPrimaryButton(text = stringResource(R.string.dns_retry), onClick = onRetry)
                    TextButton(onClick = { showGuidance = !showGuidance }) {
                        Text(stringResource(R.string.dns_guidance_title))
                    }
                    if (showGuidance) {
                        Column {
                            Text(
                                text = stringResource(R.string.dns_guidance_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.sm))
                            NnSecondaryButton(
                                text = stringResource(R.string.dns_open_settings),
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                        Intent("android.settings.PRIVATE_DNS_SETTINGS")
                                    } else {
                                        Intent(Settings.ACTION_WIRELESS_SETTINGS)
                                    }
                                    settingsFallback = context == null || !runCatching {
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }.isSuccess
                                },
                            )
                            if (settingsFallback) {
                                Text(
                                    text = stringResource(R.string.dns_settings_fallback),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                is DnsUiState.Failed -> {
                    Text(
                        text = stringResource(R.string.dns_failed),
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
                    NnPrimaryButton(text = stringResource(R.string.dns_retry), onClick = onRetry)
                }
            }
            TextButton(onClick = { showExplain = !showExplain }) {
                Text(stringResource(R.string.dns_explain_title))
            }
            if (showExplain) {
                Text(
                    text = stringResource(R.string.dns_explain_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}
