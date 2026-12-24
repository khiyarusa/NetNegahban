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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.theme.NnSpacing

@Composable
fun PerformanceSettingsCard(
    mode: WeakPhoneMode,
    weakActive: Boolean,
    onModeChange: (WeakPhoneMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(R.string.settings_perf_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_perf_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                NnChip(
                    text = stringResource(R.string.settings_perf_auto),
                    selected = mode == WeakPhoneMode.AUTO,
                    onClick = { onModeChange(WeakPhoneMode.AUTO) },
                )
                NnChip(
                    text = stringResource(R.string.settings_perf_on),
                    selected = mode == WeakPhoneMode.ON,
                    onClick = { onModeChange(WeakPhoneMode.ON) },
                )
                NnChip(
                    text = stringResource(R.string.settings_perf_off),
                    selected = mode == WeakPhoneMode.OFF,
                    onClick = { onModeChange(WeakPhoneMode.OFF) },
                )
            }
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(
                    if (weakActive) R.string.settings_perf_current_weak else R.string.settings_perf_current_normal,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_perf_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
