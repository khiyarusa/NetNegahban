package com.netnegahban.app.ui.crash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import com.netnegahban.app.R
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnGhostButton
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing

private fun Modifier.screenPadding(): Modifier =
    this.padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.xxl)

@Composable
private fun ReportCard(
    report: String,
    initiallyExpanded: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    embedded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val columnModifier = if (embedded) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .screenPadding()
    }
    Column(
        modifier = columnModifier,
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.md)) {
                Text(
                    text = stringResource(R.string.crash_prompt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.crash_prompt_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (expanded) {
                    Text(
                        text = report,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NnRadius.md))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(NnSpacing.md),
                    )
                }
            }
        }
        NnSecondaryButton(
            text = stringResource(if (expanded) R.string.crash_hide else R.string.crash_view),
            onClick = { expanded = !expanded },
        )
        NnPrimaryButton(text = stringResource(R.string.crash_share), onClick = onShare)
        NnSecondaryButton(text = stringResource(R.string.crash_delete), onClick = onDelete)
        if (extraActionLabel != null && onExtraAction != null) {
            NnPrimaryButton(text = extraActionLabel, onClick = onExtraAction)
        }
        if (dismissLabel != null && onDismiss != null) {
            NnGhostButton(text = dismissLabel, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(NnSpacing.md))
    }
}

@Composable
fun CrashReportPrompt(
    report: String,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReportCard(
            report = report,
            initiallyExpanded = false,
            onShare = onShare,
            onDelete = onDelete,
            dismissLabel = stringResource(R.string.crash_dismiss),
            onDismiss = onDismiss,
        )
    }
}

@Composable
fun SafeModeScreen(
    report: String?,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .screenPadding(),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        NnCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                Text(
                    text = stringResource(R.string.safe_mode_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.safe_mode_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (report != null) {
            ReportCard(
                report = report,
                initiallyExpanded = false,
                onShare = onShare,
                onDelete = onDelete,
                embedded = true,
            )
        }
        NnPrimaryButton(text = stringResource(R.string.safe_mode_continue), onClick = onContinue)
        Spacer(Modifier.height(NnSpacing.md))
    }
}
