package com.netnegahban.app.core.platform

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.netnegahban.app.core.data.WeakPhoneMode

data class DeviceTier(
    val totalRamMb: Long,
    val cpuCores: Int,
    val sdkInt: Int,
    val lowRamFlag: Boolean,
)

/**
 * Stage 28 performance law: weak phones are first-class. AUTO uses conservative thresholds
 * (low-RAM flag, RAM <= 3 GB, or old low-core device); the user can always override ON/OFF.
 */
object WeakPhonePolicy {
    const val RAM_THRESHOLD_MB: Long = 3_072L
    const val NORMAL_GRAPH_POINTS: Int = 120
    const val WEAK_GRAPH_POINTS: Int = 60
    const val NORMAL_PROBE_CONNECTIONS: Int = 8
    const val WEAK_PROBE_CONNECTIONS: Int = 4
    const val NORMAL_PROGRESS_HZ: Int = 10
    const val WEAK_PROGRESS_HZ: Int = 5
    const val WEAK_SKELETON_LINES: Int = 3

    fun shouldUseWeakMode(mode: WeakPhoneMode, device: DeviceTier): Boolean = when (mode) {
        WeakPhoneMode.ON -> true
        WeakPhoneMode.OFF -> false
        WeakPhoneMode.AUTO ->
            device.lowRamFlag ||
                (device.totalRamMb in 1..RAM_THRESHOLD_MB) ||
                (device.cpuCores <= 4 && device.sdkInt <= Build.VERSION_CODES.R)
    }

    fun maxGraphPoints(weak: Boolean): Int = if (weak) WEAK_GRAPH_POINTS else NORMAL_GRAPH_POINTS

    fun maxProbeConnections(weak: Boolean): Int =
        if (weak) WEAK_PROBE_CONNECTIONS else NORMAL_PROBE_CONNECTIONS

    fun progressUpdateHz(weak: Boolean): Int =
        if (weak) WEAK_PROGRESS_HZ else NORMAL_PROGRESS_HZ

    fun progressMinIntervalMs(weak: Boolean): Long = (1_000L / progressUpdateHz(weak))

    fun skeletonLines(weak: Boolean, requested: Int): Int =
        if (weak) requested.coerceAtMost(WEAK_SKELETON_LINES) else requested

    fun detect(context: Context): DeviceTier {
        val app = context.applicationContext
        val activityManager = runCatching {
            app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val mem = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(mem) }
        val totalRamMb = if (mem.totalMem > 0) mem.totalMem / (1024L * 1024L) else 0L
        return DeviceTier(
            totalRamMb = totalRamMb,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            sdkInt = Build.VERSION.SDK_INT,
            lowRamFlag = runCatching { activityManager?.isLowRamDevice == true }.getOrDefault(false),
        )
    }
}
