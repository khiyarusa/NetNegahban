package com.netnegahban.app.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.netnegahban.app.R
import com.netnegahban.app.core.data.WipeBeforeAfter
import com.netnegahban.app.core.data.WipeInventory
import com.netnegahban.app.core.data.WipeManager
import com.netnegahban.app.core.platform.PermissionPlatform
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WipeStep { IDLE, CONFIRM, WORKING, DONE, FAILED }

data class PrivacyUiState(
    val inventory: WipeInventory = WipeInventory(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val step: WipeStep = WipeStep.IDLE,
    val beforeAfter: WipeBeforeAfter? = null,
)

@Composable
fun PrivacyRoute(onBack: () -> Unit, onOpenExport: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(PrivacyUiState()) }

    fun refreshPermissions() {
        state = state.copy(permissions = PermissionPlatform.snapshot(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val inv = withContext(Dispatchers.IO) { runCatching { WipeManager.inventory(context) }.getOrElse { WipeInventory() } }
        state = state.copy(inventory = inv, permissions = PermissionPlatform.snapshot(context))
    }

    PrivacyScreenContent(
        state = state,
        onBack = onBack,
        onOpenExport = onOpenExport,
        onOpenNotifications = {
            PermissionPlatform.openNotificationSettings(context)
            refreshPermissions()
        },
        onOpenUsage = {
            PermissionPlatform.openUsageAccessSettings(context)
            refreshPermissions()
        },
        onOpenLocation = {
            PermissionPlatform.openLocationSettings(context)
            refreshPermissions()
        },
        onOpenAppDetails = {
            PermissionPlatform.openAppDetails(context)
            refreshPermissions()
        },
        onAskWipe = { state = state.copy(step = WipeStep.CONFIRM, beforeAfter = null) },
        onCancelWipe = { state = state.copy(step = WipeStep.IDLE) },
        onConfirmWipe = {
            scope.launch {
                state = state.copy(step = WipeStep.WORKING)
                val result = withContext(Dispatchers.IO) { WipeManager.wipe(context) }
                state = if (result != null) {
                    state.copy(step = WipeStep.DONE, inventory = result.after, beforeAfter = result)
                } else {
                    state.copy(step = WipeStep.FAILED)
                }
            }
        },
        onRetryWipe = { state = state.copy(step = WipeStep.CONFIRM) },
    )
}

@Composable
fun PrivacyScreenContent(
    state: PrivacyUiState,
    onBack: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onAskWipe: () -> Unit,
    onCancelWipe: () -> Unit,
    onConfirmWipe: () -> Unit,
    onRetryWipe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appSettings = LocalAppSettings.current
    val formatter = remember(appSettings.language, appSettings.numerals) {
        Formatters(appSettings.language, appSettings.numerals)
    }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.privacy_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.privacy_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NnCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.privacy_promise),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            PrivacyStoredCard(inventory = state.inventory, formatter = formatter)
            PrivacyEgressCard()
            PrivacyPermissionsCard(
                permissions = state.permissions,
                onOpenNotifications = onOpenNotifications,
                onOpenUsage = onOpenUsage,
                onOpenLocation = onOpenLocation,
                onOpenAppDetails = onOpenAppDetails,
            )
            WipePanel(
                state = state,
                formatter = formatter,
                onOpenExport = onOpenExport,
                onAskWipe = onAskWipe,
                onCancelWipe = onCancelWipe,
                onConfirmWipe = onConfirmWipe,
                onRetryWipe = onRetryWipe,
            )
            Text(
                text = stringResource(R.string.privacy_encryption_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { heading() }) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.size(NnSpacing.sm))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun PrivacyStoredCard(
    inventory: WipeInventory,
    formatter: Formatters,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
            SectionHeader(Icons.Default.Info, stringResource(R.string.privacy_stored_title))
            Spacer(Modifier.height(NnSpacing.xs))
            Text(
                stringResource(R.string.privacy_stored_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xs))
            Text(stringResource(R.string.privacy_stored_tests, formatter.digits(inventory.tests.toString())), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.privacy_stored_usage, formatter.digits(inventory.usageDays.toString())), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(if (inventory.planConfigured) R.string.privacy_stored_plan_on else R.string.privacy_stored_plan_off),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.privacy_stored_outages, formatter.digits(inventory.outages.toString())), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.privacy_stored_diagnoses, formatter.digits(inventory.diagnoses.toString())), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(if (inventory.guardianEnabled) R.string.privacy_stored_guardian_on else R.string.privacy_stored_guardian_off),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.privacy_stored_settings), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(NnSpacing.sm))
            Text(
                stringResource(R.string.privacy_stored_retention),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PrivacyEgressCard(modifier: Modifier = Modifier) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
            SectionHeader(Icons.Default.Info, stringResource(R.string.privacy_egress_title))
            Spacer(Modifier.height(NnSpacing.xs))
            listOf(
                R.string.privacy_egress_none,
                R.string.privacy_egress_speed,
                R.string.privacy_egress_dns,
                R.string.privacy_egress_ping,
                R.string.privacy_egress_ip,
                R.string.privacy_egress_share,
            ).forEach { res ->
                Text(stringResource(res), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PrivacyPermissionsCard(
    permissions: PermissionSnapshot,
    onOpenNotifications: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.md)) {
            SectionHeader(Icons.Default.Settings, stringResource(R.string.privacy_permissions_title))
            Text(
                stringResource(R.string.privacy_permissions_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PermissionRow(
                title = stringResource(R.string.privacy_perm_notifications_title),
                body = stringResource(R.string.privacy_perm_notifications_body),
                granted = permissions.notifications,
                onOpen = onOpenNotifications,
            )
            PermissionRow(
                title = stringResource(R.string.privacy_perm_usage_title),
                body = stringResource(R.string.privacy_perm_usage_body),
                granted = permissions.usageAccess,
                onOpen = onOpenUsage,
            )
            PermissionRow(
                title = stringResource(R.string.privacy_perm_location_title),
                body = stringResource(R.string.privacy_perm_location_body),
                granted = permissions.location,
                onOpen = onOpenLocation,
            )
            Text(
                stringResource(R.string.privacy_perm_install_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.privacy_perm_install_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NnSecondaryButton(text = stringResource(R.string.privacy_perm_app_details), onClick = onOpenAppDetails)
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    body: String,
    granted: Boolean,
    onOpen: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(NnRadius.pill))
                    .background(
                        if (granted) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .padding(horizontal = NnSpacing.md, vertical = NnSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (granted) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                }
                Text(
                    text = stringResource(if (granted) R.string.privacy_perm_granted else R.string.privacy_perm_denied),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        NnSecondaryButton(text = stringResource(R.string.privacy_perm_open), onClick = onOpen)
    }
}

@Composable
fun WipePanel(
    state: PrivacyUiState,
    formatter: Formatters,
    onOpenExport: () -> Unit,
    onAskWipe: () -> Unit,
    onCancelWipe: () -> Unit,
    onConfirmWipe: () -> Unit,
    onRetryWipe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NnCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
            SectionHeader(Icons.Default.Info, stringResource(R.string.privacy_wipe_title))
            Text(
                stringResource(R.string.privacy_wipe_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state.step) {
                WipeStep.IDLE -> {
                    NnSecondaryButton(text = stringResource(R.string.privacy_wipe_export_first), onClick = onOpenExport)
                    NnPrimaryButton(text = stringResource(R.string.privacy_wipe_ask), onClick = onAskWipe)
                }
                WipeStep.CONFIRM -> {
                    Text(
                        text = stringResource(R.string.privacy_wipe_confirm_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(
                            R.string.privacy_wipe_confirm_list,
                            formatter.digits(state.inventory.tests.toString()),
                            formatter.digits(state.inventory.usageDays.toString()),
                            formatter.digits(state.inventory.outages.toString()),
                            formatter.digits(state.inventory.diagnoses.toString()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    NnSecondaryButton(text = stringResource(R.string.privacy_wipe_cancel), onClick = onCancelWipe)
                    NnPrimaryButton(text = stringResource(R.string.privacy_wipe_confirm), onClick = onConfirmWipe)
                }
                WipeStep.WORKING -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.privacy_wipe_working), style = MaterialTheme.typography.bodyMedium)
                }
                WipeStep.DONE -> {
                    val before = state.beforeAfter?.before ?: state.inventory
                    Text(
                        text = stringResource(R.string.privacy_wipe_done_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.privacy_wipe_done_body,
                            formatter.digits(before.tests.toString()),
                            formatter.digits(before.usageDays.toString()),
                            formatter.digits(before.outages.toString()),
                            formatter.digits(before.diagnoses.toString()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                WipeStep.FAILED -> {
                    Text(
                        text = stringResource(R.string.privacy_wipe_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    NnSecondaryButton(text = stringResource(R.string.privacy_wipe_retry), onClick = onRetryWipe)
                }
            }
        }
    }
}
