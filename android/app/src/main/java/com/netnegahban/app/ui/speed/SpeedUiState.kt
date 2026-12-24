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

/** Plain verdict thresholds in Mbps; shown with raw Mbps always. */
object SpeedVerdicts {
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
