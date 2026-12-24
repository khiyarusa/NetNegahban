package com.netnegahban.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.DiagnosisHistoryCodec
import com.netnegahban.app.core.data.ExportParser
import com.netnegahban.app.core.data.OutageArchiveCodec
import com.netnegahban.app.core.data.ReportData
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.CoreResult
import com.netnegahban.app.core.model.ExportBundleData
import com.netnegahban.app.core.model.ExportDiagnosisData
import com.netnegahban.app.core.model.ExportSettingsData
import com.netnegahban.app.core.model.ExportTestData
import com.netnegahban.app.core.model.ExportUsageDayData
import com.netnegahban.app.core.model.OutageEpisodeData
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.export.ExportErrorMessages
import com.netnegahban.app.ui.export.ReportText
import com.netnegahban.app.ui.i18n.Formatters
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExportFfiTest {
    private fun sampleBundle() = ExportBundleData(
        exportedAtMs = 1_700_000_000_000L,
        tests = listOf(
            ExportTestData(
                startedAtMs = 1_700_000_000_000L,
                serverId = "cloudflare",
                serverCity = "تهران، مرکز",
                downloadBps = 42_000_000L,
                uploadBps = 11_000_000L,
                pingUs = 21_500L,
                samples = 18,
                bytesUsed = 25_000_000L,
                confidence = "HIGH",
            ),
        ),
        usageDays = listOf(
            ExportUsageDayData(20_000L, 1_500_000_000L, 3_000_000_000L, false),
            ExportUsageDayData(20_001L, 500_000_000L, 1_000_000_000L, true),
        ),
        plan = PlanDraft(
            operatorId = "irancell",
            volumeBytes = 25_000_000_000L,
            usedBytes = 4_000_000_000L,
            periodDays = 30,
            elapsedDays = 5,
        ),
        outages = listOf(OutageEpisodeData("e0-100", "internet_loss", 100L, 500L, false)),
        diagnoses = listOf(
            ExportDiagnosisData(999L, false, "packet_loss", listOf("packet_loss"), "wifi"),
        ),
        settings = ExportSettingsData("PERSIAN", "PERSIAN", true, listOf(50, 80), true, 23, 7),
    )

    @Test
    fun exportImportRoundTripDedupesAndScrubsPrivateFields() {
        val bundle = sampleBundle()
        val json = (CoreFacade.exportBundleJson(bundle) as CoreResult.Ok<String>).value
        assertTrue(json.contains("netnegahban.export"))
        assertTrue(json.contains("تهران، مرکز"))
        val lower = json.lowercase()
        assertFalse(lower.contains("ssid"))
        assertFalse(lower.contains("bssid"))
        assertFalse(lower.contains("ip_address"))
        assertFalse(lower.contains("password"))
        assertFalse(lower.contains("location"))

        val parsed = JSONObject(json)
        assertEquals(1, ExportParser.parseSpeedTests(parsed).size)
        assertEquals(2, ExportParser.parseUsageDays(parsed).size)
        assertNotNull(ExportParser.parsePlan(parsed))
        assertEquals(1, ExportParser.parseOutages(parsed).size)
        assertEquals(1, ExportParser.parseDiagnoses(parsed).size)

        val first = CoreFacade.importBundleJson(json, bundle)
        assertTrue(first is CoreResult.Ok)
        val outcome = (first as CoreResult.Ok<com.netnegahban.app.core.model.ImportSummaryData>).value
        assertEquals(1, outcome.schemaVersion)
        assertEquals(0, outcome.testsAdded)
        assertEquals(1, outcome.testsDuplicates)
        assertEquals(0, outcome.usageAdded)
        assertEquals(2, outcome.usageMerged)
        assertFalse(outcome.planUpdated)
        assertFalse(outcome.settingsUpdated)
    }

    @Test
    fun csvEscapingAndImportErrorCodesAreDistinct() {
        val tests = listOf(
            ExportTestData(
                startedAtMs = 5L,
                serverId = "=cmd",
                serverCity = "تهران, \"مرکز\"",
                downloadBps = 1L,
                uploadBps = null,
                pingUs = null,
                samples = 1,
                bytesUsed = 1L,
                confidence = "HIGH",
            ),
        )
        val csv = (CoreFacade.exportTestsCsv(tests) as CoreResult.Ok<String>).value
        assertTrue(csv.contains("server_city"))
        assertTrue(csv.contains("\"'=cmd\""))
        assertTrue(csv.contains("\"تهران, \"\"مرکز\"\"\""))
        val usageCsv = (CoreFacade.exportUsageCsv(sampleBundle().usageDays) as CoreResult.Ok<String>).value
        assertTrue(usageCsv.contains("20000,1500000000,3000000000,0"))

        val existing = sampleBundle()
        val notBundle = CoreFacade.importBundleJson("{\"schema\":\"other\",\"version\":1}", existing)
        assertEquals(1011, (notBundle as CoreResult.Err).code)
        assertEquals("error.import_not_bundle", notBundle.i18nKey)
        val newer = CoreFacade.importBundleJson(
            "{\"schema\":\"netnegahban.export\",\"version\":2}",
            existing,
        )
        assertEquals(1012, (newer as CoreResult.Err).code)
        val corrupt = CoreFacade.importBundleJson("not json at all", existing)
        assertEquals(1013, (corrupt as CoreResult.Err).code)
        assertEquals(R.string.export_error_not_bundle, ExportErrorMessages.stringResForKey("error.import_not_bundle"))
        assertEquals(R.string.export_error_newer, ExportErrorMessages.stringResForKey("error.import_newer_version"))
    }

    @Test
    fun archiveAndDiagnosisCodecsRoundTrip() {
        val diag = ExportDiagnosisData(123L, false, "packet_loss", listOf("packet_loss", "weak_signal"), "wifi")
        assertEquals(diag, DiagnosisHistoryCodec.decode(DiagnosisHistoryCodec.encode(diag)))
        val outage = OutageEpisodeData("e1", "quality_drop", 1000L, null, true)
        assertEquals(outage, OutageArchiveCodec.decode(OutageArchiveCodec.encode(outage)))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReportTextTest {
    @Test
    fun reportContainsPlainSummaryWithoutIdentifiers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val formatter = Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN)
        val data = ReportData(
            usageDays = 10,
            mobileBytes = 1_500_000_000L,
            wifiBytes = 3_000_000_000L,
            testsCount = 3,
            medianDownloadBps = 42_000_000L,
            outagesCount = 2,
            outageDurationMs = 5 * 60_000L,
            diagnosesCount = 1,
            lastDiagnosisHealthy = false,
            hasPlan = true,
            planRemainingBytes = 2_400_000_000L,
            planDaysLeft = 12,
            planExhausted = false,
            generatedAtMs = 1_700_000_000_000L,
        )
        val plain = ReportText.plain(context, formatter, data)
        val html = ReportText.html(context, formatter, data)
        assertTrue(plain.contains("42"))
        assertTrue(plain.contains("3"))
        assertTrue(plain.contains("2"))
        assertTrue(plain.contains("2.4"))
        assertFalse(plain.lowercase().contains("ssid"))
        assertFalse(plain.lowercase().contains("bssid"))
        assertTrue(html.contains("<html"))
        assertTrue(html.contains("dir=\"ltr\""))
        assertTrue(html.contains("NetNegahban"))
    }
}
