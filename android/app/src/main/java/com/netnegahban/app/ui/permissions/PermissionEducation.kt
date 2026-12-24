package com.netnegahban.app.ui.permissions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing

/**
 * Reusable permission education card: why we ask, what is read, what is never collected
 * and how to revoke — four short lines, honest degradation text, no nagging.
 */
@Composable
fun PermissionEducationCard(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    why: String,
    whatSeen: String,
    whatNever: String,
    revokePath: String,
    degradesTo: String,
    actionLabel: String,
    onAction: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    var showFallback by remember { mutableStateOf(false) }
    val stateText = stringResource(
        if (granted) R.string.permission_active else R.string.permission_inactive,
    )
    NnCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = "$title — $stateText" },
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(NnSpacing.md))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                val chipColor = if (granted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val chipContent = if (granted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(NnRadius.pill))
                        .background(chipColor)
                        .padding(horizontal = NnSpacing.md, vertical = NnSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (granted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = chipContent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(text = stateText, style = MaterialTheme.typography.labelSmall, color = chipContent)
                }
            }
            Spacer(Modifier.height(NnSpacing.lg))
            EducationLine(stringResource(R.string.permission_why_label), why)
            EducationLine(stringResource(R.string.permission_seen_label), whatSeen)
            EducationLine(stringResource(R.string.permission_never_label), whatNever)
            EducationLine(stringResource(R.string.permission_revoke_label), revokePath)
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = degradesTo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.lg))
            if (granted) {
                NnSecondaryButton(
                    text = stringResource(R.string.permission_manage),
                    onClick = {
                        showFallback = !onAction() || showFallback && !onAction()
                    },
                )
            } else {
                NnPrimaryButton(
                    text = actionLabel,
                    onClick = {
                        showFallback = !onAction()
                    },
                )
            }
            AnimatedVisibility(
                visible = showFallback,
                enter = fadeIn(tween(if (motion) NnMotion.GAUGE_MS else 0)),
                exit = fadeOut(tween(if (motion) NnMotion.GAUGE_MS else 0)),
            ) {
                Column {
                    Spacer(Modifier.height(NnSpacing.md))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(NnSpacing.sm))
                        Text(
                            text = stringResource(R.string.permission_fallback),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EducationLine(label: String, value: String) {
    Column(Modifier.padding(bottom = NnSpacing.md)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
