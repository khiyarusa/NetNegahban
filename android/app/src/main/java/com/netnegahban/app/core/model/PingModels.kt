package com.netnegahban.app.core.model

enum class PingMethod { ICMP, UDP_ECHO, TCP_CONNECT }

data class PingTarget(
    val id: String,
    val host: String,
    val port: Int,
    val preferUdp: Boolean?,
)

data class PingSessionConfig(
    val targetLabel: String,
    val host: String,
    val port: Int,
    val count: Int = 10,
    val intervalMs: Long = 500,
    val timeoutMs: Long = 1_000,
    val preferUdp: Boolean? = null,
)

data class PingProgressData(
    val seq: Int,
    val total: Int,
    val rttUs: Long?,
    val method: PingMethod,
    val received: Int,
    val sent: Int,
)

data class PingSampleData(val seq: Int, val rttUs: Long?)

data class PingResultData(
    val targetLabel: String,
    val host: String,
    val method: PingMethod,
    val sent: Int,
    val received: Int,
    val lossBp: Int,
    val minUs: Long?,
    val p50Us: Long?,
    val p95Us: Long?,
    val maxUs: Long?,
    val jitterUs: Double?,
    val samples: List<PingSampleData>,
)

sealed interface PingRunOutcome {
    data class Completed(val result: PingResultData) : PingRunOutcome
    object Cancelled : PingRunOutcome
    data class Failed(val code: Int, val i18nKey: String) : PingRunOutcome
}

enum class TargetError { EMPTY, INVALID }

/** Strict single-target validation; rejects schemes, spaces, paths and multi-target input. */
object PingValidation {
    private val allowed = Regex("^[A-Za-z0-9._:\\-\\[\\]]+$")

    fun validateHost(raw: String): TargetError? {
        val value = raw.trim()
        if (value.isEmpty()) return TargetError.EMPTY
        if (value.length > 253) return TargetError.INVALID
        if (value.contains("://") || value.contains('/') || value.contains(',') || value.contains(' ')) {
            return TargetError.INVALID
        }
        if (!allowed.matches(value)) return TargetError.INVALID
        if (value.startsWith("-") || value.endsWith("-") || value.contains("..")) return TargetError.INVALID
        return null
    }

    fun presets(gatewayHost: String?): List<PingTarget> {
        val list = mutableListOf<PingTarget>()
        if (!gatewayHost.isNullOrBlank() && validateHost(gatewayHost) == null) {
            list += PingTarget("gateway", gatewayHost, 80, false)
        }
        list += PingTarget("cloudflare_dns", "1.1.1.1", 53, null)
        list += PingTarget("google_dns", "8.8.8.8", 53, null)
        return list
    }
}

object PingVerdicts {
    fun verdict(p50Us: Long?, jitterUs: Double?, lossBp: Int): Int {
        // 0 = stable, 1 = ok, 2 = spiky
        if (lossBp >= 500) return 2
        if (p50Us != null && p50Us > 120_000) return 2
        if ((jitterUs != null && jitterUs > 30_000.0) || lossBp >= 100) return 2
        if ((p50Us != null && p50Us > 60_000) || (jitterUs != null && jitterUs > 15_000.0)) return 1
        return 0
    }
}

data class GamingScoreData(
    val score: Int,
    val band: String,
    val pingComponent: Int,
    val jitterComponent: Int,
    val lossComponent: Int,
    val spikeComponent: Int,
)

data class ReadinessItemData(
    val id: String,
    val score: Int,
    val verdict: String,
    val limitingFactor: String,
)
