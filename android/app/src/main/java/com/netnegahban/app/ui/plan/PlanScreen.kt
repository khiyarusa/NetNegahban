package com.netnegahban.app.ui.plan

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.widget.WidgetUpdateBus
import com.netnegahban.app.tile.GuardianTileService
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.PlanPresetData
import com.netnegahban.app.core.model.PlanStatusData
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.LocalMotionEnabled
import com.netnegahban.app.ui.theme.NnMotion
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.launch

private val fallbackPresets = listOf(
    PlanPresetData("mci", "plan.preset_mci", 20_000_000_000, 30, 2, 8, 0, "plan_guidance"),
    PlanPresetData("irancell", "plan.preset_irancell", 25_000_000_000, 30, 0, 8, 0, "plan_guidance"),
    PlanPresetData("rightel", "plan.preset_rightel", 15_000_000_000, 30, 2, 8, 0, "plan_guidance"),
    PlanPresetData("shatel_mobile", "plan.preset_shatel", 10_000_000_000, 30, 0, 8, 0, "plan_guidance"),
)

@Composable
fun PlanRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember(context.applicationContext) { PlanRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf<PlanDraft?>(null) }
    var editing by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        repo.draft.collect { loaded ->
            if (draft == null) {
                draft = loaded
                editing = !loaded.isConfigured
            }
        }
    }
    val current = draft
    if (current == null) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            NnTopBar(title = stringResource(R.string.plan_title), onBack = onBack)
        }
    } else if (editing) {
        PlanWizardContent(
            draft = current,
            presets = CoreFacade.planPresets().ifEmpty { fallbackPresets },
            onDraftChange = { draft = it },
            onSave = {
                scope.launch {
                    repo.save(it)
                    WidgetUpdateBus.requestRefresh(context, force = true)
                    GuardianTileService.requestSync(context)
                }
                draft = it
                editing = false
            },
            onBack = onBack,
        )
    } else {
        val today = CoreFacade.todayJalali()
        val gcal = remember { java.util.Calendar.getInstance() }
        val status = CoreFacade.computePlanStatus(
            current,
            gcal.get(java.util.Calendar.YEAR),
            gcal.get(java.util.Calendar.MONTH) + 1,
            gcal.get(java.util.Calendar.DAY_OF_MONTH),
        )
        PlanRingContent(
            draft = current,
            status = status,
            todayJalali = today,
            onEdit = { editing = true },
            onBack = onBack,
        )
    }
}

@Composable
fun PlanWizardContent(
    draft: PlanDraft,
    presets: List<PlanPresetData>,
    onDraftChange: (PlanDraft) -> Unit,
    onSave: (PlanDraft) -> Unit,
    onBack: () -> Unit,
    initialStep: Int = 0,
) {
    var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 2)) }
    val formatter = Formatters(LocalAppSettings.current.language, LocalAppSettings.current.numerals)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.plan_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                text = stringResource(
                    when (step) {
                        0 -> R.string.plan_wizard_operator
                        1 -> R.string.plan_wizard_volume
                        else -> R.string.plan_wizard_review
                    },
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (step == 0) {
                Text(
                    text = stringResource(R.string.plan_template_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NnChip(
                    text = stringResource(R.string.plan_preset_custom),
                    selected = draft.operatorId == "custom",
                    onClick = { onDraftChange(draft.copy(operatorId = "custom")) },
                )
                presets.forEach { preset ->
                    val label = when (preset.id) {
                        "mci" -> stringResource(R.string.plan_preset_mci)
                        "irancell" -> stringResource(R.string.plan_preset_irancell)
                        "rightel" -> stringResource(R.string.plan_preset_rightel)
                        "shatel_mobile" -> stringResource(R.string.plan_preset_shatel)
                        else -> preset.id
                    }
                    NnCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onDraftChange(
                                draft.copy(
                                    operatorId = preset.id,
                                    volumeBytes = preset.templateVolumeBytes,
                                    periodDays = preset.templatePeriodDays,
                                    nightStartHour = preset.nightStartHour,
                                    nightEndHour = preset.nightEndHour,
                                ),
                            )
                        },
                    ) {
                        Column {
                            Text(label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            if (draft.operatorId == preset.id) {
                                Text(
                                    text = formatter.bytes(preset.templateVolumeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            } else if (step == 1) {
                var gb by remember { mutableStateOf(true) }
                var volumeText by remember(draft.volumeBytes, gb) {
                    mutableStateOf(
                        if (draft.volumeBytes <= 0) "" else formatter.digits(
                            if (gb) (draft.volumeBytes / 1_000_000_000L).toString()
                            else (draft.volumeBytes / 1_000_000L).toString(),
                        ),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(NnSpacing.sm)) {
                    NnChip(text = stringResource(R.string.plan_unit_gb), selected = gb, onClick = { gb = true })
                    NnChip(text = stringResource(R.string.plan_unit_mb), selected = !gb, onClick = { gb = false })
                }
                OutlinedTextField(
                    value = volumeText,
                    onValueChange = { raw ->
                        val digits = raw.filter { c -> c in '0'..'9' || c in '۰'..'۹' || c == '.' || c == '٫' }
                        volumeText = digits
                        val normalized = digits.map { c -> if (c in '۰'..'۹') ('0' + (c - '۰')) else if (c == '٫') '.' else c }.joinToString("")
                        val n = normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val bytes = (if (gb) n * 1_000_000_000.0 else n * 1_000_000.0).toLong()
                        onDraftChange(draft.copy(volumeBytes = bytes))
                    },
                    label = { Text(stringResource(R.string.plan_volume_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                var usedText by remember(draft.usedBytes) {
                    mutableStateOf(
                        if (draft.usedBytes <= 0) "" else formatter.digits((draft.usedBytes / 1_000_000_000L).toString()),
                    )
                }
                OutlinedTextField(
                    value = usedText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { c -> c in '0'..'9' || c in '۰'..'۹' || c == '.' || c == '٫' }
                        usedText = cleaned
                        val normalized = cleaned.map { c -> if (c in '۰'..'۹') ('0' + (c - '۰')) else if (c == '٫') '.' else c }.joinToString("")
                        val n = normalized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onDraftChange(draft.copy(usedBytes = (n * 1_000_000_000.0).toLong()))
                    },
                    label = { Text(stringResource(R.string.plan_used_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                var periodText by remember(draft.periodDays) { mutableStateOf(formatter.digits(draft.periodDays.toString())) }
                OutlinedTextField(
                    value = periodText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { c -> c in '0'..'9' || c in '۰'..'۹' }
                        periodText = cleaned
                        val n = cleaned.map { c -> if (c in '۰'..'۹') ('0' + (c - '۰')) else c }.joinToString("").toIntOrNull() ?: 30
                        onDraftChange(draft.copy(periodDays = n.coerceIn(1, 400), elapsedDays = draft.elapsedDays.coerceAtMost(n.coerceIn(1, 400))))
                    },
                    label = { Text(stringResource(R.string.plan_period_days)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                var elapsedText by remember(draft.elapsedDays) { mutableStateOf(formatter.digits(draft.elapsedDays.toString())) }
                OutlinedTextField(
                    value = elapsedText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { c -> c in '0'..'9' || c in '۰'..'۹' }
                        elapsedText = cleaned
                        val n = cleaned.map { c -> if (c in '۰'..'۹') ('0' + (c - '۰')) else c }.joinToString("").toIntOrNull() ?: 0
                        onDraftChange(draft.copy(elapsedDays = n.coerceIn(0, draft.periodDays)))
                    },
                    label = { Text(stringResource(R.string.plan_elapsed_days)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val nightOn = draft.nightVolumeBytes > 0L
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(R.string.plan_review_volume, formatter.bytes(draft.volumeBytes)),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(NnSpacing.sm))
                        Text(
                            text = stringResource(
                                R.string.plan_review_period,
                                formatter.digits(draft.periodDays.toString()),
                                formatter.digits(draft.elapsedDays.toString()),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(NnSpacing.md))
                        NnChip(
                            text = stringResource(R.string.plan_night_toggle),
                            selected = nightOn,
                            onClick = {
                                onDraftChange(
                                    if (nightOn) draft.copy(nightVolumeBytes = 0L)
                                    else draft.copy(nightVolumeBytes = 2_000_000_000L),
                                )
                            },
                        )
                        if (nightOn) {
                            Spacer(Modifier.height(NnSpacing.sm))
                            Text(
                                text = stringResource(
                                    R.string.plan_night_hours,
                                    formatter.digits(draft.nightStartHour.toString()),
                                    formatter.digits(draft.nightEndHour.toString()),
                                    formatter.bytes(draft.nightVolumeBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(NnSpacing.sm))
                        Text(
                            text = stringResource(R.string.plan_guidance),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (step > 0) {
                NnSecondaryButton(text = stringResource(R.string.plan_back), onClick = { step -= 1 })
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.lg),
        ) {
            NnPrimaryButton(
                text = stringResource(if (step < 2) R.string.plan_next else R.string.plan_save),
                enabled = step < 1 || draft.volumeBytes > 0L,
                onClick = { if (step < 2) step += 1 else onSave(draft) },
            )
        }
    }
}

@Composable
fun PlanRingContent(
    draft: PlanDraft,
    status: PlanStatusData?,
    todayJalali: Triple<Int, Int, Int>? = null,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    val motion = LocalMotionEnabled.current
    val fraction = if (status == null || status.effectiveVolumeBytes <= 0L) 0f
    else (status.remainingBytes.toFloat() / status.effectiveVolumeBytes.toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(if (motion) NnMotion.STANDARD_MS else 0),
        label = "planRing",
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.plan_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            val accent = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceVariant
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(220.dp)) {
                    val stroke = 22.dp.toPx()
                    drawArc(
                        color = track,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
                        startAngle = 135f,
                        sweepAngle = 270f * animated,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.plan_remaining_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatter.bytes(status?.remainingBytes ?: 0L),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.plan_days_left,
                            formatter.digits((status?.daysLeft ?: 0).toString()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (status != null && status.effectiveVolumeBytes > 0L && status.effectiveUsedBytes * 100 >= status.effectiveVolumeBytes * 50) {
                val pct = (status.effectiveUsedBytes * 100 / status.effectiveVolumeBytes).coerceIn(0L, 100L)
                NnCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                ) {
                    Text(
                        text = stringResource(
                            R.string.warning_banner_threshold,
                            formatter.digits(pct.toString()),
                            formatter.bytes(status.remainingBytes),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (status?.exhausted == true) {
                Text(
                    text = stringResource(R.string.plan_exhausted),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { heading() },
                )
            } else if (status != null) {
                val predicted = formatter.jalali(
                    JalaliParts(status.predictedEndYear, status.predictedEndMonth, status.predictedEndDay),
                )
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.plan_predicted, predicted),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            NnChip(text = stringResource(R.string.plan_estimate_chip))
                        }
                        Spacer(Modifier.height(NnSpacing.sm))
                        Text(
                            text = stringResource(
                                R.string.plan_pace_line,
                                formatter.bytes(status.dailyPaceBytes),
                                formatter.bytes(status.requiredDailyBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (todayJalali != null) {
                Text(
                    text = stringResource(
                        R.string.plan_today_jalali,
                        formatter.jalali(JalaliParts(todayJalali.first, todayJalali.second, todayJalali.third)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NnPrimaryButton(text = stringResource(R.string.plan_edit), onClick = onEdit)
        }
    }
}
