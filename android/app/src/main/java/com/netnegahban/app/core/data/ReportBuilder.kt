package com.netnegahban.app.core.data

import android.content.Context
import com.netnegahban.app.R
import com.netnegahban.app.core.model.ExportBundleData

/** Offline text/HTML report; no remote renderer and no user identifiers. */
object ReportBuilder {
    fun plainText(context: Context, bundle: ExportBundleData): String {
        val totalTests = bundle.tests.size
        val totalMobile = bundle.usageDays.sumOf { it.mobileBytes }
        val totalWifi = bundle.usageDays.sumOf { it.wifiBytes }
        val outages = bundle.outages.size
        val diagnoses = bundle.diagnoses.size
        return buildString {
            append(context.getString(R.string.report_title)).append('\n')
            append(context.getString(R.string.report_tests, totalTests.toString())).append('\n')
            append(context.getString(R.string.report_usage, totalMobile.toString(), totalWifi.toString())).append('\n')
            append(context.getString(R.string.report_outages, outages.toString())).append('\n')
            append(context.getString(R.string.report_diagnoses, diagnoses.toString())).append('\n')
            append(context.getString(R.string.report_privacy)).append('\n')
            if (bundle.plan != null) {
                append(context.getString(R.string.report_plan, bundle.plan.operatorId, bundle.plan.volumeBytes.toString())).append('\n')
            }
            for (diagnosis in bundle.diagnoses.takeLast(5)) {
                append(context.getString(R.string.report_diagnosis_item, diagnosis.createdAtMs.toString(), diagnosis.causeIds.joinToString(","))).append('\n')
            }
        }
    }

    fun html(context: Context, bundle: ExportBundleData): String {
        val text = plainText(context, bundle)
        val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        return "<!doctype html><html lang=\"fa\" dir=\"rtl\"><meta charset=\"utf-8\"><title>${context.getString(R.string.report_title)}</title><body style=\"font-family:sans-serif;line-height:1.9;padding:24px\"><pre>$escaped</pre></body></html>"
    }
}

suspend fun buildReport(context: Context): String {
    val bundle = ExportRepository(context).buildBundle()
    return ReportBuilder.html(context, bundle)
}
