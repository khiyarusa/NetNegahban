package com.netnegahban.app.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.BuildConfig
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing

private fun effectiveLanguage(setting: AppLanguage, systemTag: String): AppLanguage = when (setting) {
    AppLanguage.SYSTEM -> when {
        systemTag.startsWith("en") -> AppLanguage.ENGLISH
        systemTag.startsWith("ru") -> AppLanguage.RUSSIAN
        else -> AppLanguage.PERSIAN
    }
    else -> setting
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNumeralsChange: (NumeralStyle) -> Unit,
    modifier: Modifier = Modifier,
    onOpenExport: () -> Unit = {},
    onOpenShare: () -> Unit = {},
    onOpenReport: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
    onWeakPhoneModeChange: (WeakPhoneMode) -> Unit = {},
    weakPhoneActive: Boolean = false,
) {
    val systemTag = LocalConfiguration.current.locales[0]?.language ?: "fa"
    val effective = effectiveLanguage(settings.language, systemTag)
    val formatter = remember(effective, settings.numerals) { Formatters(effective, settings.numerals) }
    var previewNumerals by remember(settings.numerals) { mutableStateOf(settings.numerals) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NnTopBar(title = stringResource(R.string.home_settings), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        text = stringResource(R.string.settings_language_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(NnSpacing.lg))
                    LanguageOption(
                        label = stringResource(R.string.language_system),
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { onLanguageChange(AppLanguage.SYSTEM) },
                    )
                    LanguageOption(
                        label = stringResource(R.string.language_persian),
                        selected = settings.language == AppLanguage.PERSIAN,
                        onClick = { onLanguageChange(AppLanguage.PERSIAN) },
                    )
                    LanguageOption(
                        label = stringResource(R.string.language_english),
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                    )
                    LanguageOption(
                        label = stringResource(R.string.language_russian),
                        selected = settings.language == AppLanguage.RUSSIAN,
                        onClick = { onLanguageChange(AppLanguage.RUSSIAN) },
                    )
                    Spacer(Modifier.height(NnSpacing.sm))
                    Text(
                        text = stringResource(R.string.settings_language_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_numerals_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(NnSpacing.xs))
                    Text(
                        text = stringResource(R.string.settings_numerals_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(NnSpacing.lg))
                    Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                        NnChip(
                            text = stringResource(R.string.numerals_latin),
                            selected = previewNumerals == NumeralStyle.LATIN,
                            onClick = {
                                previewNumerals = NumeralStyle.LATIN
                                onNumeralsChange(NumeralStyle.LATIN)
                            },
                        )
                        NnChip(
                            text = stringResource(R.string.numerals_persian),
                            selected = previewNumerals == NumeralStyle.PERSIAN,
                            onClick = {
                                previewNumerals = NumeralStyle.PERSIAN
                                onNumeralsChange(NumeralStyle.PERSIAN)
                            },
                        )
                    }
                    Spacer(Modifier.height(NnSpacing.lg))
                    Text(
                        text = stringResource(R.string.settings_numerals_preview),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(NnSpacing.sm))
                    val previewFormatter = Formatters(effective, previewNumerals)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NnRadius.md))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.lg),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
                            Text(
                                text = previewFormatter.bytes(1_250_000_000L),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = previewFormatter.latency(24.5),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            AccessibilitySettingsCard(
                reduceMotion = settings.reduceMotion,
                onReduceMotionChange = onReduceMotionChange,
            )
            PerformanceSettingsCard(
                mode = settings.weakPhoneMode,
                weakActive = weakPhoneActive,
                onModeChange = onWeakPhoneModeChange,
            )
            PlanWarningSettingsCard()
            GuardianSettingsCard()
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.md)) {
                    Text(
                        text = stringResource(R.string.settings_data_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    NnSecondaryButton(text = stringResource(R.string.settings_open_export), onClick = onOpenExport)
                    NnSecondaryButton(text = stringResource(R.string.settings_open_share), onClick = onOpenShare)
                    NnSecondaryButton(text = stringResource(R.string.settings_open_report), onClick = onOpenReport)
                    NnSecondaryButton(text = stringResource(R.string.settings_open_help), onClick = onOpenHelp)
                    NnSecondaryButton(text = stringResource(R.string.settings_open_privacy), onClick = onOpenPrivacy)
                    NnSecondaryButton(text = stringResource(R.string.settings_open_about), onClick = onOpenAbout)
                }
            }
            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = NnSpacing.lg),
            )
        }
    }
}

@Composable
private fun LanguageOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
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
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            }
            .padding(horizontal = NnSpacing.lg, vertical = NnSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
