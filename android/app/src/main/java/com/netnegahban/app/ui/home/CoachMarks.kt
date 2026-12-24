package com.netnegahban.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.theme.NnSpacing

@Composable
fun CoachMarksCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) {
        Formatters(settings.language, settings.numerals)
    }
    val titles = listOf(
        stringResource(R.string.coach_1_title),
        stringResource(R.string.coach_2_title),
        stringResource(R.string.coach_3_title),
    )
    val bodies = listOf(
        stringResource(R.string.coach_1_body),
        stringResource(R.string.coach_2_body),
        stringResource(R.string.coach_3_body),
    )
    NnCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.coach_progress,
                        formatter.digits((index + 1).toString()),
                        formatter.digits("3"),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.coach_skip))
                }
            }
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = titles[index],
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = bodies[index],
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (index < 2) {
                    NnChip(text = stringResource(R.string.coach_next), onClick = { index += 1 })
                }
                NnChip(
                    text = stringResource(R.string.coach_got_it),
                    selected = true,
                    onClick = onDismiss,
                )
            }
        }
    }
}
