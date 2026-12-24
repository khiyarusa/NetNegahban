package com.netnegahban.app.core.model

enum class SpeedModeOption(val capBytes: Long) {
    LOW(5_000_000),
    NORMAL(25_000_000),
    FULL(100_000_000),
}

enum class SpeedPhaseOption {
    SELECTING_SERVER,
    PING,
    DOWNLOAD,
    UPLOAD,
    FINISHING,
}

enum class ResultConfidence {
    HIGH,
    MEDIUM,
    LOW,
}

enum class BufferbloatGrade {
    A,
    B,
    C,
    D,
    E,
    F,
}

data class SpeedProgress(
    val phase: SpeedPhaseOption,
    val elapsedMs: Long,
    val instantBps: Long,
    val bytesSoFar: Long,
    val connectionsActive: Int,
    val dataCapBytes: Long,
    val partialBps: Long?,
    val loadedPingUs: Long? = null,
)

data class SpeedResult(
    val serverId: String,
    val serverCity: String,
    val downloadBps: Long,
    val samples: Int,
    val bytesUsed: Long,
    val durationMs: Long,
    val confidence: ResultConfidence,
    val connectionsPeak: Int,
    val uploadBps: Long? = null,
    val uploadSamples: Int = 0,
    val uploadBytes: Long = 0,
    val uploadFailed: Boolean = false,
    val idlePingUs: Long? = null,
    val loadedDownUs: Long? = null,
    val loadedUpUs: Long? = null,
    val bloatDeltaUs: Long? = null,
    val grade: BufferbloatGrade? = null,
)

data class SpeedServer(
    val id: String,
    val nameKey: String,
    val city: String,
    val host: String,
    val protocol: String,
    val tls: Boolean,
)

data class SpeedRunConfig(
    val serverId: String = "cloudflare",
    val mode: SpeedModeOption = SpeedModeOption.LOW,
    val maxConnections: Int = 4,
    val phaseTimeoutMs: Long = 15_000L,
    val meteredConfirmed: Boolean = true,
)
