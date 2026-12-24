package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.model.RankedAppData
import com.netnegahban.app.core.model.UsageSummaryData
import com.netnegahban.app.core.platform.UsageRawSnapshot
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.usage.UsageScreenContent
import com.netnegahban.app.ui.usage.UsageUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun saveUsageShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(
        view.width.coerceAtLeast(1),
        view.height.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888,
    )
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}

private val usageSummary = UsageSummaryData(
    appsTotalBytes = 900_000_000,
    deviceTotalBytes = 1_000_000_000,
    reconciliationDiffBytes = 100_000_000,
    ranked = listOf(
        RankedAppData("com.example.video", 700_000_000, 500_000_000, 200_000_000, 7000, 1, true),
        RankedAppData("com.example.chat", 200_000_000, 120_000_000, 80_000_000, 2000, 2, false),
    ),
)
private val usageRaw = UsageRawSnapshot(true, 600_000_000, 400_000_000, emptyList(), 30)
private val emptySummary = UsageSummaryData(0, 0, 0, emptyList())
private val emptyRaw = UsageRawSnapshot(true, 0, 0, emptyList(), 30)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UsageScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(
        name: String,
        state: UsageUiState,
        dark: Boolean,
        fontScale: Float = 1f,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, fontScale),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    UsageScreenContent(
                        state = state,
                        onBack = {},
                        onRetry = {},
                        onOpenSettings = {},
                        appLabel = { if (it.endsWith("video")) "برنامه ویدیو" else "پیام‌رسان" },
                    )
                }
            }
        }
        saveUsageShot(compose, name)
    }

    @Test fun contentLight() = shot("stage10_usage_fa_content_light", UsageUiState.Content(usageSummary, usageRaw), false)
    @Test fun contentDark() = shot("stage10_usage_fa_content_dark", UsageUiState.Content(usageSummary, usageRaw), true)
    @Test fun contentFont133() = shot("stage10_usage_fa_content_font133", UsageUiState.Content(usageSummary, usageRaw), false, 1.3f)
    @Test fun deniedLight() = shot("stage10_usage_fa_denied_light", UsageUiState.Denied(), false)
    @Test fun deniedDark() = shot("stage10_usage_fa_denied_dark", UsageUiState.Denied(fallback = true), true)
    @Test fun emptyLight() = shot("stage10_usage_fa_empty_light", UsageUiState.Empty(emptySummary, emptyRaw), false)
    @Test fun loadingDark() = shot("stage10_usage_fa_loading_dark", UsageUiState.Loading, true)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UsageScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, state: UsageUiState, dark: Boolean, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, fontScale),
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    UsageScreenContent(
                        state = state,
                        onBack = {},
                        onRetry = {},
                        onOpenSettings = {},
                        appLabel = { if (it.endsWith("video")) "Video app" else "Messenger" },
                    )
                }
            }
        }
        saveUsageShot(compose, name)
    }

    @Test fun contentLight() = shot("stage10_usage_en_content_light", UsageUiState.Content(usageSummary, usageRaw), false)
    @Test fun contentDark() = shot("stage10_usage_en_content_dark", UsageUiState.Content(usageSummary, usageRaw), true)
    @Test fun deniedLight() = shot("stage10_usage_en_denied_light", UsageUiState.Denied(), false)
    @Test fun emptyLight() = shot("stage10_usage_en_empty_light", UsageUiState.Empty(emptySummary, emptyRaw), false)
}
