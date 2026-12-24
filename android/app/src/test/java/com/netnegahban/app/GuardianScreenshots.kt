package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.netnegahban.app.core.data.GuardianHealth
import com.netnegahban.app.core.data.GuardianPrefs
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.settings.GuardianOemGuidanceContent
import com.netnegahban.app.ui.settings.GuardianSettingsContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun guardianShot(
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

private val guardianEnabled = GuardianPrefs(
    enabled = true,
    saverMode = true,
    qualityAlerts = true,
    dailySummary = false,
    wakeCount = 14,
    localChecks = 14,
    networkProbeBytes = 0,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GuardianScreenshotsFa {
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
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    ) { content() }
                }
            }
        }
        guardianShot(compose, name)
    }

    @Test fun settingsLight() = shot("stage21_guardian_fa_settings_light", false) {
        GuardianSettingsContent(
            prefs = guardianEnabled,
            health = GuardianHealth.ACTIVE,
            notificationsAllowed = true,
            onEnabled = {},
            onSaver = {},
            onQuality = {},
            onDaily = {},
            onQuietStart = {},
            onQuietEnd = {},
        )
    }

    @Test fun settingsStaleDark() = shot("stage21_guardian_fa_stale_dark", true) {
        GuardianSettingsContent(
            prefs = guardianEnabled.copy(qualityAlerts = false),
            health = GuardianHealth.STALE,
            notificationsAllowed = false,
            onEnabled = {},
            onSaver = {},
            onQuality = {},
            onDaily = {},
            onQuietStart = {},
            onQuietEnd = {},
        )
    }

    @Test fun oemLight() = shot("stage21_guardian_fa_oem_light", false) {
        GuardianOemGuidanceContent(oemBrand = "xiaomi", openFailed = false, onOem = {})
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GuardianScreenshotsEn {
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
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    ) { content() }
                }
            }
        }
        guardianShot(compose, name)
    }

    @Test fun settingsLight() = shot("stage21_guardian_en_settings_light", false) {
        GuardianSettingsContent(
            prefs = guardianEnabled,
            health = GuardianHealth.ACTIVE,
            notificationsAllowed = true,
            onEnabled = {},
            onSaver = {},
            onQuality = {},
            onDaily = {},
            onQuietStart = {},
            onQuietEnd = {},
        )
    }

    @Test fun settingsDark() = shot("stage21_guardian_en_settings_dark", true) {
        GuardianSettingsContent(
            prefs = guardianEnabled,
            health = GuardianHealth.FALLBACK,
            notificationsAllowed = true,
            onEnabled = {},
            onSaver = {},
            onQuality = {},
            onDaily = {},
            onQuietStart = {},
            onQuietEnd = {},
        )
    }

    @Test fun oemLight() = shot("stage21_guardian_en_oem_light", false) {
        GuardianOemGuidanceContent(oemBrand = "samsung", openFailed = true, onOem = {})
    }
}
