package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.netnegahban.app.core.data.WarningPrefs
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.PlanStatusData
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.plan.PlanRingContent
import com.netnegahban.app.ui.settings.PlanWarningSettingsContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun warningShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

private val warningStatus = PlanStatusData(
    effectiveVolumeBytes = 10_000_000_000,
    effectiveUsedBytes = 8_500_000_000,
    remainingBytes = 1_500_000_000,
    daysLeft = 20,
    dailyPaceBytes = 850_000_000,
    predictedDaysToEmpty = 1,
    requiredDailyBytes = 75_000_000,
    exhausted = false,
    predictedEndYear = 1403,
    predictedEndMonth = 1,
    predictedEndDay = 12,
)
private val warningDraft = PlanDraft(operatorId = "irancell", volumeBytes = 10_000_000_000, usedBytes = 8_500_000_000, periodDays = 30, elapsedDays = 10)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WarningScreenshotsFa {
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
                    Column(Modifier.fillMaxSize().padding(24.dp)) { content() }
                }
            }
        }
        warningShot(compose, name)
    }

    @Test fun settingsLight() = shot("stage12_warning_fa_settings_light", false) {
        PlanWarningSettingsContent(WarningPrefs(), {}, {}, {}, {}, {})
    }

    @Test fun bannerDark() = shot("stage12_warning_fa_banner_dark", true) {
        PlanRingContent(warningDraft, warningStatus, null, {}, {})
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WarningScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(Modifier.fillMaxSize().padding(24.dp)) { content() }
                }
            }
        }
        warningShot(compose, name)
    }

    @Test fun settingsLight() = shot("stage12_warning_en_settings_light", false) {
        PlanWarningSettingsContent(WarningPrefs(), {}, {}, {}, {}, {})
    }
}
