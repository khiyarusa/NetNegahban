package com.netnegahban.app.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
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
import com.netnegahban.app.core.data.GuardianDayPolicy
import com.netnegahban.app.core.data.GuardianHealth
import com.netnegahban.app.core.data.GuardianPrefs
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.notify.PlanWarningNotifier
import com.netnegahban.app.service.AndroidGuardianPlatform
import com.netnegahban.app.service.GuardianController
import com.netnegahban.app.service.GuardianMode
import com.netnegahban.app.service.OemGuidance
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.launch

@Composable
fun GuardianSettingsCard() {
    val context = LocalContext.current.applicationContext
    val repo = remember(context) { GuardianRepository(context) }
    val scope = rememberCoroutineScope()
    var prefs by remember { mutableStateOf(GuardianPrefs()) }
    var oemOpenFailed by remember { mutableStateOf(false) }
    LaunchedEffect(repo) { repo.prefs.collect { prefs = it } }
    val now = System.currentTimeMillis()
    val counters = GuardianDayPolicy.counters(prefs, now)
    val displayed = prefs.copy(wakeCount = counters.wakeCount, localChecks = counters.localChecks)
    val oemBrand = OemGuidance.brand(android.os.Build.MANUFACTURER)
    val notificationsAllowed = PlanWarningNotifier.canNotify(context)
    Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.lg)) {
        GuardianSettingsContent(
            prefs = displayed,
            health = GuardianController.health(prefs, now),
            notificationsAllowed = notificationsAllowed,
            onEnabled = { enabled ->
                scope.launch {
                    repo.setEnabled(enabled)
                    val current = repo.current()
                    val platform = AndroidGuardianPlatform(context).snapshot()
                    val mode = GuardianController.sync(context, current, platform)
                    if (mode == GuardianMode.FALLBACK && current.enabled) {
                        repo.setFallbackOnly(true)
                    }
                }
            },
            onSaver = { enabled ->
                scope.launch {
                    repo.setSaverMode(enabled)
                    val current = repo.current()
                    val platform = AndroidGuardianPlatform(context).snapshot()
                    GuardianController.sync(context, current, platform)
                }
            },
            onQuality = { scope.launch { repo.setQualityAlerts(it) } },
            onDaily = { scope.launch { repo.setDailySummary(it) } },
            onQuietStart = { hour ->
                scope.launch { repo.setQuietHours((hour + 24) % 24, prefs.quietEndHour) }
            },
            onQuietEnd = { hour ->
                scope.launch { repo.setQuietHours(prefs.quietStartHour, (hour + 24) % 24) }
            },
        )
        GuardianOemGuidanceContent(
            oemBrand = oemBrand,
            openFailed = oemOpenFailed,
            onOem = { oemOpenFailed = !OemGuidance.openBatterySettings(context) },
        )
    }
}

@Composable
fun GuardianSettingsContent(
    prefs: GuardianPrefs,
    health: GuardianHealth,
    notificationsAllowed: Boolean,
    onEnabled: (Boolean) -> Unit,
    onSaver: (Boolean) -> Unit,
    onQuality: (Boolean) -> Unit,
    onDaily: (Boolean) -> Unit,
    onQuietStart: (Int) -> Unit,
    onQuietEnd: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appSettings = LocalAppSettings.current
    val formatter = remember(appSettings.language, appSettings.numerals) {
        Formatters(appSettings.language, appSettings.numerals)
    }
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(R.string.guardian_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.guardian_education),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.md))
            AnimatedContent(
                targetState = prefs.enabled,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "guardian_toggle",
            ) { enabled ->
                NnChip(
                    text = stringResource(if (enabled) R.string.guardian_on else R.string.guardian_off),
                    selected = enabled,
                    onClick = { onEnabled(!enabled) },
                )
            }
            Spacer(Modifier.height(NnSpacing.md))
            if (prefs.enabled) {
                Text(
                    text = stringResource(R.string.guardian_sampling_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                    NnChip(
                        text = stringResource(R.string.guardian_saver),
                        selected = prefs.saverMode,
                        onClick = { onSaver(true) },
                    )
                    NnChip(
                        text = stringResource(R.string.guardian_normal),
                        selected = !prefs.saverMode,
                        onClick = { onSaver(false) },
                    )
                }
                Spacer(Modifier.height(NnSpacing.sm))
                NnChip(
                    text = stringResource(R.string.guardian_quality_alerts),
                    selected = prefs.qualityAlerts,
                    onClick = { onQuality(!prefs.qualityAlerts) },
                )
                Spacer(Modifier.height(NnSpacing.sm))
                NnChip(
                    text = stringResource(R.string.guardian_daily_summary),
                    selected = prefs.dailySummary,
                    onClick = { onDaily(!prefs.dailySummary) },
                )
                Spacer(Modifier.height(NnSpacing.md))
                Text(
                    text = stringResource(R.string.guardian_quiet_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NnSpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                    NnChip(
                        text = "${stringResource(R.string.guardian_quiet_start)} ${formatter.digits(prefs.quietStartHour.toString())}",
                        onClick = { onQuietStart(prefs.quietStartHour - 1) },
                    )
                    NnChip(
                        text = "${stringResource(R.string.guardian_quiet_end)} ${formatter.digits(prefs.quietEndHour.toString())}",
                        onClick = { onQuietEnd(prefs.quietEndHour + 1) },
                    )
                }
            }
            Spacer(Modifier.height(NnSpacing.md))
            Text(
                text = stringResource(
                    when (health) {
                        GuardianHealth.OFF -> R.string.guardian_status_off
                        GuardianHealth.ACTIVE -> R.string.guardian_status_active
                        GuardianHealth.STALE -> R.string.guardian_status_stale
                        GuardianHealth.FALLBACK -> R.string.guardian_status_fallback
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = when (health) {
                    GuardianHealth.STALE -> MaterialTheme.colorScheme.tertiary
                    GuardianHealth.FALLBACK -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary
                },
            )
            if (health == GuardianHealth.STALE) {
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(R.string.guardian_stale_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (health == GuardianHealth.FALLBACK) {
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(R.string.guardian_fallback_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (prefs.enabled && !notificationsAllowed) {
                Spacer(Modifier.height(NnSpacing.xs))
                Text(
                    text = stringResource(R.string.guardian_notifications_denied_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(
                    R.string.guardian_battery_report,
                    formatter.digits(prefs.wakeCount.toString()),
                    formatter.digits(prefs.localChecks.toString()),
                    formatter.digits(prefs.networkProbeBytes.toString()),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(R.string.guardian_battery_unverified),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun GuardianOemGuidanceContent(
    oemBrand: String,
    openFailed: Boolean,
    onOem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(R.string.guardian_oem_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                text = stringResource(
                    when (oemBrand) {
                        "xiaomi" -> R.string.guardian_oem_xiaomi_steps
                        "samsung" -> R.string.guardian_oem_samsung_steps
                        "huawei" -> R.string.guardian_oem_huawei_steps
                        else -> R.string.guardian_oem_generic_steps
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                text = stringResource(R.string.guardian_oem_fallback),
                style = MaterialTheme.typography.bodySmall,
                color = if (openFailed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.md))
            Button(onClick = onOem) {
                Text(stringResource(R.string.guardian_oem_action, oemLabel(oemBrand)))
            }
        }
    }
}

@Composable
private fun oemLabel(brand: String): String = when (brand) {
    "xiaomi" -> stringResource(R.string.guardian_oem_xiaomi)
    "samsung" -> stringResource(R.string.guardian_oem_samsung)
    "huawei" -> stringResource(R.string.guardian_oem_huawei)
    else -> stringResource(R.string.guardian_oem_generic)
}
