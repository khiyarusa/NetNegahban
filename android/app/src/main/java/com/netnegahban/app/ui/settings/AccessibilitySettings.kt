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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.theme.NnSpacing

@Composable
fun AccessibilitySettingsCard(
    reduceMotion: Boolean,
    onReduceMotionChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    AccessibilitySettingsContent(
        reduceMotion = reduceMotion,
        onReduceMotionChange = onReduceMotionChange,
        onOpenAccessibility = { PermissionPlatform.openAccessibilitySettings(context) },
        onOpenDisplay = { PermissionPlatform.openDisplaySettings(context) },
    )
}

@Composable
fun AccessibilitySettingsContent(
    reduceMotion: Boolean,
    onReduceMotionChange: (Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenDisplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(R.string.settings_a11y_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_a11y_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                NnChip(
                    text = stringResource(R.string.settings_motion_normal),
                    selected = !reduceMotion,
                    onClick = { onReduceMotionChange(false) },
                )
                NnChip(
                    text = stringResource(R.string.settings_motion_reduced),
                    selected = reduceMotion,
                    onClick = { onReduceMotionChange(true) },
                )
            }
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_motion_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = stringResource(R.string.settings_text_size_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_text_size_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.sm))
            NnSecondaryButton(
                text = stringResource(R.string.settings_open_display),
                onClick = onOpenDisplay,
            )
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = stringResource(R.string.settings_talkback_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.settings_talkback_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.sm))
            NnSecondaryButton(
                text = stringResource(R.string.settings_open_accessibility),
                onClick = onOpenAccessibility,
            )
        }
    }
}
