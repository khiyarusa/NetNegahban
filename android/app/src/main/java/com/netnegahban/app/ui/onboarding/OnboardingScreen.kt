package com.netnegahban.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.OnboardingPolicy
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.permissions.PermissionEducationCard
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.LocalWeakPhoneMode
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing

@Composable
fun OnboardingScreen(
    settings: AppSettings,
    permissions: PermissionSnapshot,
    initialStep: Int = 0,
    onStepChange: (Int) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
    onNumeralsChange: (NumeralStyle) -> Unit = {},
    onRequestUsageAccess: () -> Boolean = { true },
    onRequestNotifications: () -> Boolean = { true },
    onRequestLocation: () -> Boolean = { true },
    onFinish: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionEnabled.current
    var step by rememberSaveable { mutableIntStateOf(OnboardingPolicy.sanitizeStep(initialStep)) }

    fun go(next: Int) {
        val clamped = OnboardingPolicy.sanitizeStep(next)
        step = clamped
        onStepChange(clamped)
    }

    if (step > 0) {
        BackHandler { go(step - 1) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = NnSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(OnboardingPolicy.STEP_COUNT) { index ->
                    val selected = index == step
                    val width by animateDpAsState(
                        targetValue = if (selected) 28.dp else 10.dp,
                        animationSpec = tween(if (motion) NnMotion.MICRO_MS else 0),
                        label = "dotWidth",
                    )
                    val color by animateColorAsState(
                        targetValue = if (index <= step) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = tween(if (motion) NnMotion.MICRO_MS else 0),
                        label = "dotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(10.dp)
                            .width(width)
                            .clip(RoundedCornerShape(NnRadius.pill))
                            .background(color),
                    )
                }
            }
            TextButton(onClick = onFinish) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                val spec = if (motion) {
                    (fadeIn(tween(NnMotion.STANDARD_MS)) + slideInVertically(tween(NnMotion.STANDARD_MS)) { it / 12 })
                        .togetherWith(
                            fadeOut(tween(NnMotion.MICRO_MS)) + slideOutVertically(tween(NnMotion.MICRO_MS)) { -it / 12 },
                        )
                } else {
                    fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                }
                spec
            },
            label = "onboardingStep",
        ) { current ->
            when (current) {
                0 -> WelcomeStep()
                1 -> LanguageStep(
                    settings = settings,
                    onLanguageChange = onLanguageChange,
                    onNumeralsChange = onNumeralsChange,
                )
                else -> PermissionsStep(
                    permissions = permissions,
                    onRequestUsageAccess = onRequestUsageAccess,
                    onRequestNotifications = onRequestNotifications,
                    onRequestLocation = onRequestLocation,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.lg),
        ) {
            if (step < OnboardingPolicy.STEP_COUNT - 1) {
                NnPrimaryButton(
                    text = stringResource(R.string.onboarding_next),
                    onClick = { go(step + 1) },
                )
            } else {
                NnPrimaryButton(
                    text = stringResource(R.string.onboarding_finish),
                    onClick = onFinish,
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    val motion = LocalMotionEnabled.current
    val weakPhone = LocalWeakPhoneMode.current
    val rotation = if (motion && !weakPhone) {
        val transition = rememberInfiniteTransition(label = "welcomeRing")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(NnMotion.WELCOME_RING_MS, easing = LinearEasing),
            ),
            label = "welcomeRingRotation",
        )
        value
    } else {
        0f
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(168.dp)
                .padding(NnSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            val tertiary = MaterialTheme.colorScheme.tertiary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                val inset = stroke / 2
                rotate(rotation) {
                    drawArc(
                        color = primary,
                        startAngle = 0f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = secondary,
                        startAngle = 125f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    color = tertiary.copy(alpha = 0.35f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(NnSpacing.xl))
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(NnSpacing.md))
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(NnSpacing.xxl))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.md),
        ) {
            PromiseRow(stringResource(R.string.onboarding_promise_no_account))
            PromiseRow(stringResource(R.string.onboarding_promise_no_tracking))
            PromiseRow(stringResource(R.string.onboarding_promise_offline))
        }
        Spacer(Modifier.height(NnSpacing.xl))
    }
}

@Composable
private fun PromiseRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NnRadius.md))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(NnSpacing.md))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LanguageStep(
    settings: AppSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onNumeralsChange: (NumeralStyle) -> Unit,
) {
    val systemTag = LocalConfiguration.current.locales[0]?.language ?: "fa"
    val effective = when (settings.language) {
        AppLanguage.SYSTEM -> when {
            systemTag.startsWith("en") -> AppLanguage.ENGLISH
            systemTag.startsWith("ru") -> AppLanguage.RUSSIAN
            else -> AppLanguage.PERSIAN
        }
        else -> settings.language
    }
    var numerals by remember(settings.numerals) { mutableStateOf(settings.numerals) }
    val formatter = remember(effective, numerals) { Formatters(effective, numerals) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal),
    ) {
        Text(
            text = stringResource(R.string.onboarding_language_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(NnSpacing.sm))
        Text(
            text = stringResource(R.string.onboarding_language_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(NnSpacing.xl))
        OnboardingCard {
            OnboardingLanguageRow(
                label = stringResource(R.string.language_system),
                selected = settings.language == AppLanguage.SYSTEM,
                onClick = { onLanguageChange(AppLanguage.SYSTEM) },
            )
            OnboardingLanguageRow(
                label = stringResource(R.string.language_persian),
                selected = settings.language == AppLanguage.PERSIAN,
                onClick = { onLanguageChange(AppLanguage.PERSIAN) },
            )
            OnboardingLanguageRow(
                label = stringResource(R.string.language_english),
                selected = settings.language == AppLanguage.ENGLISH,
                onClick = { onLanguageChange(AppLanguage.ENGLISH) },
            )
            OnboardingLanguageRow(
                label = stringResource(R.string.language_russian),
                selected = settings.language == AppLanguage.RUSSIAN,
                onClick = { onLanguageChange(AppLanguage.RUSSIAN) },
            )
        }
        Spacer(Modifier.height(NnSpacing.lg))
        OnboardingCard {
            Text(
                text = stringResource(R.string.settings_numerals_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                NnChip(
                    text = stringResource(R.string.numerals_latin),
                    selected = numerals == NumeralStyle.LATIN,
                    onClick = {
                        numerals = NumeralStyle.LATIN
                        onNumeralsChange(NumeralStyle.LATIN)
                    },
                )
                NnChip(
                    text = stringResource(R.string.numerals_persian),
                    selected = numerals == NumeralStyle.PERSIAN,
                    onClick = {
                        numerals = NumeralStyle.PERSIAN
                        onNumeralsChange(NumeralStyle.PERSIAN)
                    },
                )
            }
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = formatter.bytes(1_250_000_000L),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(NnSpacing.xl))
    }
}

@Composable
private fun OnboardingCard(content: @Composable () -> Unit) {
    NnCard(modifier = Modifier.fillMaxWidth()) { content() }
}

@Composable
private fun OnboardingLanguageRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(NnRadius.md))
            .background(container)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = content,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    permissions: PermissionSnapshot,
    onRequestUsageAccess: () -> Boolean,
    onRequestNotifications: () -> Boolean,
    onRequestLocation: () -> Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NnSpacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.onboarding_permissions_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PermissionEducationCard(
            icon = Icons.Default.List,
            title = stringResource(R.string.permission_usage_title),
            granted = permissions.usageAccess,
            why = stringResource(R.string.permission_usage_why),
            whatSeen = stringResource(R.string.permission_usage_seen),
            whatNever = stringResource(R.string.permission_usage_never),
            revokePath = stringResource(R.string.permission_usage_revoke),
            degradesTo = stringResource(R.string.permission_usage_degrades),
            actionLabel = stringResource(R.string.permission_usage_action),
            onAction = onRequestUsageAccess,
        )
        PermissionEducationCard(
            icon = Icons.Default.Notifications,
            title = stringResource(R.string.permission_notifications_title),
            granted = permissions.notifications,
            why = stringResource(R.string.permission_notifications_why),
            whatSeen = stringResource(R.string.permission_notifications_seen),
            whatNever = stringResource(R.string.permission_notifications_never),
            revokePath = stringResource(R.string.permission_notifications_revoke),
            degradesTo = stringResource(R.string.permission_notifications_degrades),
            actionLabel = stringResource(R.string.permission_notifications_action),
            onAction = onRequestNotifications,
        )
        PermissionEducationCard(
            icon = Icons.Default.LocationOn,
            title = stringResource(R.string.permission_location_title),
            granted = permissions.location,
            why = stringResource(R.string.permission_location_why),
            whatSeen = stringResource(R.string.permission_location_seen),
            whatNever = stringResource(R.string.permission_location_never),
            revokePath = stringResource(R.string.permission_location_revoke),
            degradesTo = stringResource(R.string.permission_location_degrades),
            actionLabel = stringResource(R.string.permission_location_action),
            onAction = onRequestLocation,
        )
        Spacer(Modifier.height(NnSpacing.sm))
    }
}
