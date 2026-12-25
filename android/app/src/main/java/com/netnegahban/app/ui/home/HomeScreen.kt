package com.netnegahban.app.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.data.OutageRecorder
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.connection.rememberConnectionSnapshot
import com.netnegahban.app.ui.components.NnHeroChoiceCard
import com.netnegahban.app.ui.components.NnSectionLabel
import com.netnegahban.app.ui.theme.Amber500
import com.netnegahban.app.ui.theme.Amber600
import com.netnegahban.app.ui.theme.Indigo400
import com.netnegahban.app.ui.theme.Indigo600
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.LocalWeakPhoneMode
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing
import com.netnegahban.app.ui.theme.Teal400
import com.netnegahban.app.ui.theme.Teal600
import kotlinx.coroutines.delay

data class HomeActions(
    val onSpeed: () -> Unit,
    val onUsage: () -> Unit,
    val onDiagnosis: () -> Unit,
    val onHistory: () -> Unit = {},
    val onWifi: () -> Unit = {},
    val onSignal: () -> Unit = {},
    val onDns: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onPing: () -> Unit = {},
    val onHelp: () -> Unit = {},
)

@Composable
fun HomeScreen(
    actions: HomeActions,
    modifier: Modifier = Modifier,
    connectionStatus: String? = null,
    showCoachMarks: Boolean = false,
    onDismissCoachMarks: () -> Unit = {},
) {
    val motion = LocalMotionEnabled.current
    val weakPhone = LocalWeakPhoneMode.current
    val connectionOverride = LocalConnectionOverride.current
    val connection = if (connectionOverride != null) connectionOverride else rememberConnectionSnapshot()
    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(connection) { OutageRecorder.observe(appContext, connection) }
    var visible by remember { mutableStateOf(!motion) }
    LaunchedEffect(motion, weakPhone) {
        if (!motion || weakPhone) {
            visible = true
        } else {
            delay(NnMotion.STAGGER_STEP_MS.toLong())
            visible = true
        }
    }
    val entryAlpha = if (visible) 1f else 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = NnSpacing.screenHorizontal,
            end = NnSpacing.screenHorizontal,
            top = NnSpacing.screenTop,
            bottom = NnSpacing.xxxl,
        ),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.cardGap),
    ) {
        item(key = "header") {
            Column(Modifier.alpha(entryAlpha)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(R.string.home_question),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(NnSpacing.sm))
                Text(
                    text = stringResource(R.string.home_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (showCoachMarks) {
            item(key = "coach_marks") {
                CoachMarksCard(
                    onDismiss = onDismissCoachMarks,
                    modifier = Modifier.alpha(entryAlpha),
                )
            }
        }

        item(key = "connection") {
            ConnectionHeroLive(
                snapshot = connection,
                onTap = actions.onSignal,
                modifier = Modifier.alpha(entryAlpha),
            )
        }

        item(key = "speed") {
            NnHeroChoiceCard(
                title = stringResource(R.string.home_speed_title),
                subtitle = stringResource(R.string.home_speed_subtitle),
                icon = Icons.Default.PlayArrow,
                gradient = listOf(Teal600, Teal400),
                onClick = actions.onSpeed,
                modifier = Modifier.alpha(entryAlpha),
            )
        }

        item(key = "usage") {
            NnHeroChoiceCard(
                title = stringResource(R.string.home_usage_title),
                subtitle = stringResource(R.string.home_usage_subtitle),
                icon = Icons.Default.List,
                gradient = listOf(Amber600, Amber500),
                onClick = actions.onUsage,
                modifier = Modifier.alpha(entryAlpha),
            )
        }

        item(key = "diagnose") {
            NnHeroChoiceCard(
                title = stringResource(R.string.home_diagnose_title),
                subtitle = stringResource(R.string.home_diagnose_subtitle),
                icon = Icons.Default.Build,
                gradient = listOf(Indigo600, Indigo400),
                onClick = actions.onDiagnosis,
                modifier = Modifier.alpha(entryAlpha),
            )
        }

        item(key = "more") {
            Column(Modifier.padding(top = NnSpacing.lg).alpha(entryAlpha)) {
                NnSectionLabel(stringResource(R.string.home_more))
                Spacer(Modifier.height(NnSpacing.md))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm),
                ) {
                    QuietChip(Icons.Default.DateRange, stringResource(R.string.home_history), actions.onHistory)
                    QuietChip(Icons.Default.PlayArrow, stringResource(R.string.home_ping), actions.onPing)
                    QuietChip(Icons.Default.Info, stringResource(R.string.home_help), actions.onHelp)
                    QuietChip(Icons.Default.Info, stringResource(R.string.home_wifi), actions.onWifi)
                    QuietChip(Icons.Default.Star, stringResource(R.string.home_signal), actions.onSignal)
                    QuietChip(Icons.Default.Search, stringResource(R.string.home_dns), actions.onDns)
                    QuietChip(Icons.Default.Settings, stringResource(R.string.home_settings), actions.onSettings)
                }
            }
        }
    }
}

@Composable
private fun QuietChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    NnChip(text = label, onClick = onClick)
}

@Composable
fun ConnectionHero(
    statusText: String,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    val weakPhone = LocalWeakPhoneMode.current
    val pulse = if (motion && !weakPhone) {
        val transition = rememberInfiniteTransition(label = "heroPulse")
        val value by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(NnMotion.EMPHASIS_MS * 4),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "heroPulseAlpha",
        )
        value
    } else {
        1f
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NnRadius.lg))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ),
                ),
            )
            .padding(horizontal = NnSpacing.xl, vertical = NnSpacing.xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .alpha(pulse)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            Spacer(Modifier.width(NnSpacing.lg))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_live_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
