package com.netnegahban.app.core.data

import android.content.Context
import com.netnegahban.app.core.ffi.CoreFacade
import java.util.Calendar

data class ReportData(
    val usageDays: Int,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val testsCount: Int,
    val medianDownloadBps: Long?,
    val outagesCount: Int,
    val outageDurationMs: Long,
    val diagnosesCount: Int,
    val lastDiagnosisHealthy: Boolean?,
    val hasPlan: Boolean,
    val planRemainingBytes: Long,
    val planDaysLeft: Int,
    val planExhausted: Boolean,
    val generatedAtMs: Long,
)

object ReportRepository {
    suspend fun build(context: Context, nowMs: Long = System.currentTimeMillis()): ReportData {
        val app = context.applicationContext
        val export = ExportRepository(app)
        val bundle = export.buildBundle(nowMs)
        val activeUsage = bundle.usageDays.takeLast(30)
        val mobile = activeUsage.sumOf { it.mobileBytes }
        val wifi = activeUsage.sumOf { it.wifiBytes }
        val downloads = bundle.tests.map { it.downloadBps.toDouble() }
        val median = runCatching {
            CoreFacade.computeStatsSummary(downloads)?.median?.toLong()
        }.getOrNull()
        val outagesCount = bundle.outages.size
        val outageMs = bundle.outages.sumOf { e ->
            ((e.endMs ?: nowMs).coerceAtLeast(e.startMs) - e.startMs)
        }
        val lastDiag = bundle.diagnoses.maxByOrNull { it.createdAtMs }
        val plan = bundle.plan
        val status = if (plan != null) {
            val cal = Calendar.getInstance()
            runCatching {
                CoreFacade.computePlanStatus(
                    plan,
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                )
            }.getOrNull()
        } else {
            null
        }
        return ReportData(
            usageDays = activeUsage.size,
            mobileBytes = mobile,
            wifiBytes = wifi,
            testsCount = bundle.tests.size,
            medianDownloadBps = median,
            outagesCount = outagesCount,
            outageDurationMs = outageMs,
            diagnosesCount = bundle.diagnoses.size,
            lastDiagnosisHealthy = lastDiag?.healthy,
            hasPlan = status != null,
            planRemainingBytes = status?.remainingBytes ?: 0L,
            planDaysLeft = status?.daysLeft ?: 0,
            planExhausted = status?.exhausted ?: false,
            generatedAtMs = nowMs,
        )
    }
}
