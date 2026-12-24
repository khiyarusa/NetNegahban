package com.netnegahban.app.core.platform

import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import java.util.Calendar
import java.util.TimeZone

data class UsageAppRaw(
    val packageName: String,
    val totalBytes: Long,
    val foregroundBytes: Long,
    val backgroundBytes: Long,
)

data class UsageRawSnapshot(
    val permissionGranted: Boolean,
    val mobileBytes: Long = 0,
    val wifiBytes: Long = 0,
    val apps: List<UsageAppRaw> = emptyList(),
    val periodDays: Int = 30,
)

/** Device-measured usage via NetworkStatsManager; degrades honestly when access is denied. */
object UsagePlatform {
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun query(context: Context, periodDays: Int = 30): UsageRawSnapshot {
        if (!PermissionPlatform.hasUsageAccess(context)) {
            return UsageRawSnapshot(permissionGranted = false, periodDays = periodDays)
        }
        val ns = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            ?: return UsageRawSnapshot(permissionGranted = true, periodDays = periodDays)
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = System.currentTimeMillis()
        val start = cal.timeInMillis - (periodDays - 1).coerceAtLeast(0) * DAY_MS

        fun total(type: Int): Long = runCatching {
            val bucket = ns.querySummaryForDevice(type, null, start, end)
            (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0)
        }.getOrDefault(0)

        val mobile = total(ConnectivityManager.TYPE_MOBILE)
        val wifi = total(ConnectivityManager.TYPE_WIFI)
        val pm = context.packageManager
        val apps = runCatching {
            pm.getInstalledApplications(0)
                .take(250)
                .mapNotNull { info ->
                    val uid = info.uid
                    fun perUid(type: Int): Long = runCatching {
                        val s = ns.queryDetailsForUid(type, null, start, end, uid)
                        var sum = 0L
                        val stat = android.app.usage.NetworkStats.Bucket()
                        while (s.hasNextBucket()) {
                            s.getNextBucket(stat)
                            sum += stat.rxBytes + stat.txBytes
                        }
                        s.close()
                        sum.coerceAtLeast(0)
                    }.getOrDefault(0)
                    val bytes = perUid(ConnectivityManager.TYPE_MOBILE) + perUid(ConnectivityManager.TYPE_WIFI)
                    if (bytes <= 0) null
                    else UsageAppRaw(info.packageName, bytes, 0, bytes)
                }
                .sortedByDescending { it.totalBytes }
        }.getOrDefault(emptyList())
        return UsageRawSnapshot(
            permissionGranted = true,
            mobileBytes = mobile,
            wifiBytes = wifi,
            apps = apps,
            periodDays = periodDays,
        )
    }
}
