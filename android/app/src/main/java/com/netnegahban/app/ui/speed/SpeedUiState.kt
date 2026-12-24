package com.netnegahban.app.ui.speed

import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedProgress
import com.netnegahban.app.core.model.SpeedResult

enum class SpeedVerdict {
    NONE,
    SIMPLE_TASKS,
    HD_VIDEO,
    FOUR_K_GAMING,
    EXCELLENT,
}

enum class UseVerdict { GOOD, OK, NOT }

/** Plain verdict thresholds in Mbps; shown with raw Mbps always. */
object SpeedVerdicts {
    fun streamingVerdict(downloadBps: Long): UseVerdict {
        val mbps = downloadBps.coerceAtLeast(0L) / 1_000_000.0
        return when {
            mbps >= 20.0 -> UseVerdict.GOOD
            mbps >= 5.0 -> UseVerdict.OK
            else -> UseVerdict.NOT
        }
    }

    fun callVerdict(downloadBps: Long, uploadBps: Long?, idlePingUs: Long?): UseVerdict {
        val down = downloadBps.coerceAtLeast(0L) / 1_000_000.0
        val up = uploadBps?.let { it.coerceAtLeast(0L) / 1_000_000.0 }
        val pingMs = idlePingUs?.let { it / 1000.0 }
        return when {
            down >= 5.0 && (up == null || up >= 3.0) && (pingMs == null || pingMs <= 120.0) -> UseVerdict.GOOD
            down >= 2.0 && (up == null || up >= 1.5) && (pingMs == null || pingMs <= 250.0) -> UseVerdict.OK
            else -> UseVerdict.NOT
        }
    }

    fun gamingVerdict(downloadBps: Long, idlePingUs: Long?): UseVerdict {
        val down = downloadBps.coerceAtLeast(0L) / 1_000_000.0
        val pingMs = idlePingUs?.let { it / 1000.0 }
        return when {
            pingMs != null && pingMs <= 70.0 && down >= 10.0 -> UseVerdict.GOOD
            pingMs != null && pingMs <= 130.0 && down >= 5.0 -> UseVerdict.OK
            pingMs == null && down >= 10.0 -> UseVerdict.OK
            else -> UseVerdict.NOT
        }
    }

    fun verdictForBps(bps: Long): SpeedVerdict {
        val mbps = bps.coerceAtLeast(0L) / 1_000_000.0
        return when {
            mbps < 5.0 -> SpeedVerdict.SIMPLE_TASKS
            mbps < 20.0 -> SpeedVerdict.HD_VIDEO
            mbps < 50.0 -> SpeedVerdict.FOUR_K_GAMING
            else -> SpeedVerdict.EXCELLENT
        }
    }

    fun verdictForConfidence(confidence: ResultConfidence): Double = when (confidence) {
        ResultConfidence.HIGH -> 1.0
        ResultConfidence.MEDIUM -> 0.75
        ResultConfidence.LOW -> 0.5
    }
}

sealed interface SpeedUiState {
    data class PreTest(
        val mode: SpeedModeOption = SpeedModeOption.LOW,
        val metered: Boolean = false,
        val serverId: String = "cloudflare",
        val serverLabel: String = "Cloudflare",
        val serverCity: String = "Anycast (Global)",
    ) : SpeedUiState

    data class Running(
        val mode: SpeedModeOption,
        val progress: SpeedProgress = SpeedProgress(
            phase = com.netnegahban.app.core.model.SpeedPhaseOption.DOWNLOAD,
            elapsedMs = 0,
            instantBps = 0,
            bytesSoFar = 0,
            connectionsActive = 0,
            dataCapBytes = mode.capBytes,
            partialBps = null,
        ),
        val history: List<Float> = emptyList(),
    ) : SpeedUiState

    data class Result(
        val mode: SpeedModeOption,
        val result: SpeedResult,
        val verdict: SpeedVerdict,
    ) : SpeedUiState

    data class Partial(
        val mode: SpeedModeOption,
        val partialBps: Long?,
    ) : SpeedUiState

    data class Failed(
        val mode: SpeedModeOption,
        val code: Int,
        val errorKey: String,
    ) : SpeedUiState
}
