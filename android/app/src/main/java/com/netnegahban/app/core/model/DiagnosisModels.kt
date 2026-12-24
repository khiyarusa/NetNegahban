package com.netnegahban.app.core.model

data class DiagnosisEvidenceData(val code: String, val value: String)

data class DiagnosisCauseData(
    val causeId: String,
    val confidence: String,
    val evidence: List<DiagnosisEvidenceData>,
    val fixStepIds: List<String>,
)

data class DiagnosisReportData(
    val healthy: Boolean,
    val causes: List<DiagnosisCauseData>,
)

data class DiagnosisInputData(
    val transport: String,
    val validated: Boolean,
    val captivePortal: Boolean,
    val vpn: Boolean,
    val roaming: Boolean,
    val dataSaver: Boolean = false,
    val signalPoor: Boolean = false,
    val wifiCongested: Boolean = false,
    val dnsFailing: Boolean = false,
    val dnsSlow: Boolean = false,
    val pingHighUs: Long? = null,
    val jitterHigh: Boolean = false,
    val packetLossBp: Int? = null,
    val backgroundConsumer: String? = null,
    val busyHour: Boolean = false,
)

data class RecommendationData(
    val id: String,
    val rationaleCauseIds: List<String>,
    val expectedEffect: String,
    val effort: String,
    val risk: String,
    val stepIds: List<String>,
    val deepLinkKind: String,
)

data class RecommendationsData(
    val primary: List<RecommendationData>,
    val more: List<RecommendationData>,
)
