package com.netnegahban.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.netnegahban.app.R
import com.netnegahban.app.core.data.WarningPrefs
import com.netnegahban.app.core.data.WarningRepository
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.launch

@Composable
fun PlanWarningSettingsCard() {
    val context = LocalContext.current
    val repo = remember(context.applicationContext) { WarningRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var prefs by remember { mutableStateOf(WarningPrefs()) }
    LaunchedEffect(repo) { repo.prefs.collect { prefs = it } }
    PlanWarningSettingsContent(
        prefs = prefs,
        onEnabled = { enabled -> scope.launch { repo.setEnabled(enabled) } },
        onToggleThreshold = { p -> scope.launch { repo.toggleThreshold(p) } },
        onPace = { enabled -> scope.launch { repo.setPaceWarning(enabled) } },
        onQuietStart = { h -> scope.launch { repo.setQuietHours((h + 24) % 24, prefs.quietEndHour) } },
        onQuietEnd = { h -> scope.launch { repo.setQuietHours(prefs.quietStartHour, (h + 24) % 24) } },
    )
}

@Composable
fun PlanWarningSettingsContent(
    prefs: WarningPrefs,
    onEnabled: (Boolean) -> Unit,
    onToggleThreshold: (Int) -> Unit,
    onPace: (Boolean) -> Unit,
    onQuietStart: (Int) -> Unit,
    onQuietEnd: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val twoDaysMs = 2L * 24 * 60 * 60 * 1000
    val delayed = prefs.lastCheckEpochMs > 0L && System.currentTimeMillis() - prefs.lastCheckEpochMs > twoDaysMs
    val previewPercent = prefs.thresholds.minOrNull()
    val appSettings = LocalAppSettings.current
    val formatter = remember(appSettings.language, appSettings.numerals) {
        Formatters(appSettings.language, appSettings.numerals)
    }
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(R.string.warning_settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.warning_settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.md))
            NnChip(
                text = stringResource(R.string.warning_enabled),
                selected = prefs.enabled,
                onClick = { onEnabled(!prefs.enabled) },
            )
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(R.string.warning_thresholds_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                listOf(50, 80, 90, 100).forEach { p ->
                    NnChip(
                        text = formatter.digits("$p٪"),
                        selected = p in prefs.thresholds,
                        onClick = { onToggleThreshold(p) },
                    )
                }
            }
            Spacer(Modifier.height(NnSpacing.sm))
            NnChip(
                text = stringResource(R.string.warning_pace_toggle),
                selected = prefs.paceWarning,
                onClick = { onPace(!prefs.paceWarning) },
            )
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = stringResource(R.string.warning_quiet_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                NnChip(
                    text = "${stringResource(R.string.warning_quiet_start)} ${formatter.digits(prefs.quietStartHour.toString())}",
                    onClick = { onQuietStart(prefs.quietStartHour - 1) },
                )
                NnChip(
                    text = "${stringResource(R.string.warning_quiet_end)} ${formatter.digits(prefs.quietEndHour.toString())}",
                    onClick = { onQuietEnd(prefs.quietEndHour + 1) },
                )
            }
            Spacer(Modifier.height(NnSpacing.md))
            if (previewPercent != null) {
                Text(
                    text = stringResource(R.string.warning_preview, formatter.digits(previewPercent.toString())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(if (delayed) R.string.warning_delayed else R.string.warning_check_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
