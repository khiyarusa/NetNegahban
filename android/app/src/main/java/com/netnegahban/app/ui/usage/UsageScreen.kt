package com.netnegahban.app.ui.usage

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.data.UsageDayRecord
import com.netnegahban.app.core.data.UsageHistoryStore
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.RankedAppData
import com.netnegahban.app.core.model.UsageSummaryData
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.core.platform.UsagePlatform
import com.netnegahban.app.core.platform.UsageRawSnapshot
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

sealed interface UsageUiState {
    object Loading : UsageUiState
    data class Denied(val fallback: Boolean = false) : UsageUiState
    data class Empty(val summary: UsageSummaryData, val raw: UsageRawSnapshot) : UsageUiState
    data class Content(val summary: UsageSummaryData, val raw: UsageRawSnapshot) : UsageUiState
}

@Composable
fun UsageRoute(onBack: () -> Unit, onOpenPlan: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UsageUiState>(UsageUiState.Loading) }
    var fallback by remember { mutableStateOf(false) }

    fun load() {
        state = UsageUiState.Loading
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val raw = UsagePlatform.query(context, 30)
                if (!raw.permissionGranted) {
                    UsageUiState.Denied(fallback)
                } else {
                    runCatching {
                        UsageHistoryStore(context).record(
                            UsageDayRecord(
                                epochDay = UsageHistoryStore.tehranEpochDay(),
                                mobileBytes = raw.mobileBytes,
                                wifiBytes = raw.wifiBytes,
                            ),
                        )
                    }
                    val deviceTotal = raw.mobileBytes + raw.wifiBytes
                    val median = raw.apps.map { it.totalBytes }.sorted().let {
                        if (it.isEmpty()) 0L else it[it.size / 2]
                    }
                    val summary = CoreFacade.rankUsageApps(raw.apps, deviceTotal, median)
                    if (summary == null) {
                        UsageUiState.Empty(UsageSummaryData(0, deviceTotal, deviceTotal, emptyList()), raw)
                    } else if (summary.ranked.isEmpty() && deviceTotal == 0L) {
                        UsageUiState.Empty(summary, raw)
                    } else {
                        UsageUiState.Content(summary, raw)
                    }
                }
            }
            state = result
        }
    }

    LaunchedEffect(Unit) { load() }
    UsageScreenContent(
        state = state,
        onBack = onBack,
        onRetry = { load() },
        onOpenPlan = onOpenPlan,
        onOpenSettings = {
            fallback = !PermissionPlatform.openUsageAccessSettings(context)
            load()
        },
    )
}

@Composable
fun UsageScreenContent(
    state: UsageUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPlan: () -> Unit = {},
    appLabel: (String) -> String = { it },
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.usage_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            NnSecondaryButton(text = stringResource(R.string.usage_open_plan), onClick = onOpenPlan)
            when (state) {
                UsageUiState.Loading -> {
                    Text(
                        text = stringResource(R.string.usage_loading),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                is UsageUiState.Denied -> {
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                text = stringResource(R.string.usage_denied_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(NnSpacing.sm))
                            Text(
                                text = stringResource(R.string.usage_denied_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.lg))
                            NnPrimaryButton(
                                text = stringResource(R.string.usage_open_settings),
                                onClick = onOpenSettings,
                            )
                            if (state.fallback) {
                                Spacer(Modifier.height(NnSpacing.sm))
                                Text(
                                    text = stringResource(R.string.usage_fallback),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(NnSpacing.sm))
                            NnSecondaryButton(text = stringResource(R.string.usage_no_permission_retry), onClick = onRetry)
                        }
                    }
                }
                is UsageUiState.Empty -> {
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                text = stringResource(R.string.usage_empty),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(NnSpacing.sm))
                            Text(
                                text = stringResource(R.string.usage_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.lg))
                            NnSecondaryButton(text = stringResource(R.string.usage_retry), onClick = onRetry)
                        }
                    }
                }
                is UsageUiState.Content -> {
                    NnCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.usage_total_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.xs))
                            Text(
                                text = formatter.bytes(
                                    state.summary.deviceTotalBytes.takeIf { it > 0 }
                                        ?: state.raw.mobileBytes + state.raw.wifiBytes,
                                ),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    R.string.usage_period,
                                    formatter.digits(state.raw.periodDays.toString()),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(NnSpacing.md))
                            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                                NnChip(
                                    text = "${stringResource(R.string.usage_mobile)}: ${formatter.bytes(state.raw.mobileBytes)}",
                                )
                                NnChip(
                                    text = "${stringResource(R.string.usage_wifi)}: ${formatter.bytes(state.raw.wifiBytes)}",
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.usage_estimate_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.usage_top_apps),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    state.summary.ranked.take(15).forEach { app ->
                        UsageAppRow(app, formatter, appLabel = appLabel(app.packageName))
                    }
                    if (state.summary.reconciliationDiffBytes != 0L) {
                        Text(
                            text = stringResource(
                                R.string.usage_reconciliation,
                                formatter.bytes(kotlin.math.abs(state.summary.reconciliationDiffBytes)),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    NnSecondaryButton(text = stringResource(R.string.usage_retry), onClick = onRetry)
                }
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}

@Composable
private fun UsageAppRow(app: RankedAppData, formatter: Formatters, appLabel: String) {
    val share = (app.shareBp / 100.0).coerceIn(0.0, 100.0)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = appLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (app.spike) {
                NnChip(text = stringResource(R.string.usage_spike_chip), selected = true)
                Spacer(Modifier.width(NnSpacing.sm))
            }
            Text(
                text = formatter.bytes(app.totalBytes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(NnSpacing.xs))
        Box(
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((share / 100.0).toFloat().coerceAtLeast(0.02f))
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Text(
            text = stringResource(
                R.string.usage_app_share,
                formatter.percent(app.shareBp / 10_000.0),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(NnSpacing.md))
    }
}
