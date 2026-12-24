package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.ReportData
import com.netnegahban.app.core.model.ImportSummaryData
import com.netnegahban.app.core.model.ShareCardData
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.export.ExportFormat
import com.netnegahban.app.ui.export.ExportPreviewCounts
import com.netnegahban.app.ui.export.ExportScreenContent
import com.netnegahban.app.ui.export.ExportUiState
import com.netnegahban.app.ui.export.ReportScreenContent
import com.netnegahban.app.ui.export.ShareCardContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun exportShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

private fun speedCard(language: AppLanguage): ShareCardData {
    val formatter = Formatters(language, if (language == AppLanguage.PERSIAN) NumeralStyle.PERSIAN else NumeralStyle.LATIN)
    val fa = language == AppLanguage.PERSIAN
    return ShareCardData(
        kind = "speed",
        timestampMs = 1_700_000_000_000L,
        heroValue = formatter.bitrate(42_000_000L),
        heroLabel = if (fa) "سرعت دانلود" else "Download speed",
        line1 = (if (fa) "آپلود: " else "Upload: ") + formatter.bitrate(11_000_000L),
        line2 = (if (fa) "پینگ: " else "Ping: ") + formatter.latency(21.5),
        line3 = (if (fa) "سرور: تهران" else "Server: Tehran"),
        contextLabel = formatter.jalali(JalaliParts(1404, 1, 12)),
    )
}

private fun planCard(language: AppLanguage): ShareCardData {
    val formatter = Formatters(language, if (language == AppLanguage.PERSIAN) NumeralStyle.PERSIAN else NumeralStyle.LATIN)
    val fa = language == AppLanguage.PERSIAN
    return ShareCardData(
        kind = "plan",
        timestampMs = 1_700_000_000_000L,
        heroValue = formatter.bytes(2_400_000_000L),
        heroLabel = if (fa) "باقی‌مانده بسته" else "Plan remaining",
        line1 = formatter.digits("12") + (if (fa) " روز مانده" else " days left"),
        line2 = (if (fa) "تخمین پایان: " else "Estimated end: ") + formatter.jalali(JalaliParts(1404, 1, 12)),
        line3 = if (fa) "تخمینی" else "Estimate",
        contextLabel = if (fa) "نگهبان اینترنت" else "NetNegahban",
    )
}

private fun outageCard(language: AppLanguage): ShareCardData {
    val formatter = Formatters(language, if (language == AppLanguage.PERSIAN) NumeralStyle.PERSIAN else NumeralStyle.LATIN)
    val fa = language == AppLanguage.PERSIAN
    return ShareCardData(
        kind = "outage",
        timestampMs = 1_700_000_000_000L,
        heroValue = formatter.digits("3"),
        heroLabel = if (fa) "قطعی ثبت‌شده" else "Recorded outages",
        line1 = if (fa) "مدت: ۱۲ دقیقه" else "Duration: 12 min",
        line2 = (if (fa) "آخرین رویداد: " else "Last event: ") + formatter.jalali(JalaliParts(1404, 1, 12)),
        line3 = if (fa) "اینترنت وصل نبود" else "Internet was not reachable",
        contextLabel = if (fa) "نگهبان اینترنت" else "NetNegahban",
    )
}

private fun reportFixture() = ReportData(
    usageDays = 12,
    mobileBytes = 4_200_000_000L,
    wifiBytes = 8_100_000_000L,
    testsCount = 5,
    medianDownloadBps = 42_000_000L,
    outagesCount = 3,
    outageDurationMs = 12 * 60_000L,
    diagnosesCount = 2,
    lastDiagnosisHealthy = false,
    hasPlan = true,
    planRemainingBytes = 2_400_000_000L,
    planDaysLeft = 12,
    planExhausted = false,
    generatedAtMs = 1_700_000_000_000L,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(d.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                        content()
                    }
                }
            }
        }
        exportShot(compose, name)
    }

    @Test fun exportPreviewLight() = shot("stage23_export_fa_preview_light", false) {
        ExportScreenContent(
            preview = ExportPreviewCounts(tests = 5, usageDays = 12, hasPlan = true, outages = 3, diagnoses = 2),
            format = ExportFormat.JSON,
            state = ExportUiState(),
            onSelectFormat = {}, onExport = {}, onImport = {}, onLanguageReopen = {}, onBack = {},
        )
    }

    @Test fun importSummaryAndError() = shot("stage23_export_fa_summary_light", false) {
        ExportScreenContent(
            preview = ExportPreviewCounts(tests = 5, usageDays = 12, hasPlan = true, outages = 3, diagnoses = 2),
            format = ExportFormat.JSON,
            state = ExportUiState(
                summary = ImportSummaryData(1, 4, 1, 2, 3, 1, 2, 1, 1, true, true, "{}"),
                languageReopen = true,
            ),
            onSelectFormat = {}, onExport = {}, onImport = {}, onLanguageReopen = {}, onBack = {},
        )
    }

    @Test fun importErrorDark() = shot("stage23_export_fa_error_dark", true) {
        ExportScreenContent(
            preview = ExportPreviewCounts(),
            format = ExportFormat.JSON,
            state = ExportUiState(errorMessage = "این فایل مال نگهبان اینترنت نیست."),
            onSelectFormat = {}, onExport = {}, onImport = {}, onLanguageReopen = {}, onBack = {},
        )
    }

    @Test fun shareSpeedLight() = shot("stage23_share_speed_fa_light", false) {
        ShareCardContent(data = speedCard(AppLanguage.PERSIAN))
    }

    @Test fun sharePlanLight() = shot("stage23_share_plan_fa_light", false) {
        ShareCardContent(data = planCard(AppLanguage.PERSIAN))
    }

    @Test fun shareOutageLight() = shot("stage23_share_outage_fa_light", false) {
        ShareCardContent(data = outageCard(AppLanguage.PERSIAN))
    }

    @Test fun shareSpeedDark() = shot("stage23_share_speed_fa_dark", true) {
        ShareCardContent(data = speedCard(AppLanguage.PERSIAN))
    }

    @Test fun reportLight() = shot("stage23_report_fa_light", false) {
        ReportScreenContent(
            data = reportFixture(),
            formatter = Formatters(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            message = null,
            onBack = {}, onShareText = {}, onSaveHtml = {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(d.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                        content()
                    }
                }
            }
        }
        exportShot(compose, name)
    }

    @Test fun exportPreviewDark() = shot("stage23_export_en_preview_dark", true) {
        ExportScreenContent(
            preview = ExportPreviewCounts(tests = 5, usageDays = 12, hasPlan = true, outages = 3, diagnoses = 2),
            format = ExportFormat.TESTS_CSV,
            state = ExportUiState(),
            onSelectFormat = {}, onExport = {}, onImport = {}, onLanguageReopen = {}, onBack = {},
        )
    }

    @Test fun importErrorLight() = shot("stage23_export_en_error_light", false) {
        ExportScreenContent(
            preview = ExportPreviewCounts(),
            format = ExportFormat.JSON,
            state = ExportUiState(errorMessage = "This file was made by a newer version; update the app first."),
            onSelectFormat = {}, onExport = {}, onImport = {}, onLanguageReopen = {}, onBack = {},
        )
    }

    @Test fun shareSpeedLight() = shot("stage23_share_speed_en_light", false) {
        ShareCardContent(data = speedCard(AppLanguage.ENGLISH))
    }

    @Test fun sharePlanLight() = shot("stage23_share_plan_en_light", false) {
        ShareCardContent(data = planCard(AppLanguage.ENGLISH))
    }

    @Test fun shareOutageLight() = shot("stage23_share_outage_en_light", false) {
        ShareCardContent(data = outageCard(AppLanguage.ENGLISH))
    }

    @Test fun shareSpeedDark() = shot("stage23_share_speed_en_dark", true) {
        ShareCardContent(data = speedCard(AppLanguage.ENGLISH))
    }

    @Test fun reportLight() = shot("stage23_report_en_light", false) {
        ReportScreenContent(
            data = reportFixture(),
            formatter = Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            message = null,
            onBack = {}, onShareText = {}, onSaveHtml = {},
        )
    }
}
