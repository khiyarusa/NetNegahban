package com.netnegahban.app.core.model

data class PlanPresetData(
    val id: String,
    val nameKey: String,
    val templateVolumeBytes: Long,
    val templatePeriodDays: Int,
    val nightStartHour: Int,
    val nightEndHour: Int,
    val nightVolumeBytes: Long,
    val guidanceKey: String,
)

data class PlanDraft(
    val operatorId: String = "custom",
    val volumeBytes: Long = 0L,
    val rolloverBytes: Long = 0L,
    val rolloverCapBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val manualOffsetBytes: Long = 0L,
    val periodDays: Int = 30,
    val elapsedDays: Int = 0,
    val nightStartHour: Int = 2,
    val nightEndHour: Int = 8,
    val nightVolumeBytes: Long = 0L,
    val nightUsedBytes: Long = 0L,
) {
    val isConfigured: Boolean get() = volumeBytes > 0L
}

data class PlanStatusData(
    val effectiveVolumeBytes: Long,
    val effectiveUsedBytes: Long,
    val remainingBytes: Long,
    val daysLeft: Int,
    val dailyPaceBytes: Long,
    val predictedDaysToEmpty: Int,
    val requiredDailyBytes: Long,
    val exhausted: Boolean,
    val predictedEndYear: Int,
    val predictedEndMonth: Int,
    val predictedEndDay: Int,
)

data class PlanWarningEventData(
    val id: String,
    val kind: String,
    val thresholdPercent: Int,
    val deliverNotification: Boolean,
    val quietSuppressed: Boolean,
    val critical: Boolean,
)

data class PlanWarningsData(
    val events: List<PlanWarningEventData>,
    val newThresholds: List<Int>,
    val paceFired: Boolean,
)
