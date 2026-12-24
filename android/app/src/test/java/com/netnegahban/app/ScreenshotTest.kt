package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.Bidi
import com.netnegahban.app.ui.settings.SettingsScreen
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun saveScreenshot(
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

@Composable
private fun homeContent() {
    HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        name: String,
        dark: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                CompositionLocalProvider(
                    LocalConnectionOverride provides ConnectionSnapshot(
                        transport = Transport.MOBILE,
                        operatorName = "ایرانسل",
                        rat = Rat.LTE_4G,
                        signalLevel = 4,
                        signalDbm = -80,
                        validated = true,
                        quality = SignalQuality.EXCELLENT,
                    ),
                ) {
                    NetNegahbanTheme(darkTheme = dark, motionEnabled = false, content = content)
                }
            }
        }
        saveScreenshot(compose, name)
    }

    @Test
    fun homeFaRtlLight() = capture("stage03_home_fa_light", dark = false) { homeContent() }

    @Test
    fun homeFaRtlDark() = capture("stage03_home_fa_dark", dark = true) { homeContent() }

    @Test
    fun homeFaFont133() = capture("stage03_home_fa_font133", dark = false, fontScale = 1.3f) { homeContent() }

    @Test
    fun settingsFa() = capture("stage03_settings_fa_light", dark = false) {
        SettingsScreen(
            settings = AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            onBack = {},
            onLanguageChange = {},
            onNumeralsChange = {},
        )
    }

    @Test
    fun bidiFixtureFa() = capture("stage03_bidi_fa_light", dark = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .let { it },
        ) {
            Text(
                text = "سرور ${Bidi.wrapLtr("1.1.1.1")} در تهران",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotEnTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        name: String,
        dark: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                CompositionLocalProvider(
                    LocalConnectionOverride provides ConnectionSnapshot(
                        transport = Transport.MOBILE,
                        operatorName = "ایرانسل",
                        rat = Rat.LTE_4G,
                        signalLevel = 4,
                        signalDbm = -80,
                        validated = true,
                        quality = SignalQuality.EXCELLENT,
                    ),
                ) {
                    NetNegahbanTheme(darkTheme = dark, motionEnabled = false, content = content)
                }
            }
        }
        saveScreenshot(compose, name)
    }

    @Test
    fun homeEnLtrLight() = capture("stage03_home_en_light", dark = false) { homeContent() }

    @Test
    fun homeEnLtrDark() = capture("stage03_home_en_dark", dark = true) { homeContent() }

    @Test
    fun homeEnFont133() = capture("stage03_home_en_font133", dark = false, fontScale = 1.3f) { homeContent() }

    @Test
    fun settingsEn() = capture("stage03_settings_en_light", dark = false) {
        SettingsScreen(
            settings = AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            onBack = {},
            onLanguageChange = {},
            onNumeralsChange = {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotRuTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        name: String,
        dark: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                CompositionLocalProvider(
                    LocalConnectionOverride provides ConnectionSnapshot(
                        transport = Transport.MOBILE,
                        operatorName = "ایرانسل",
                        rat = Rat.LTE_4G,
                        signalLevel = 4,
                        signalDbm = -80,
                        validated = true,
                        quality = SignalQuality.EXCELLENT,
                    ),
                ) {
                    NetNegahbanTheme(darkTheme = dark, motionEnabled = false, content = content)
                }
            }
        }
        saveScreenshot(compose, name)
    }

    @Test
    fun homeRuLtrLight() = capture("stage03_home_ru_light", dark = false) { homeContent() }

    @Test
    fun homeRuLtrDark() = capture("stage03_home_ru_dark", dark = true) { homeContent() }

    @Test
    fun homeRuFont133() = capture("stage03_home_ru_font133", dark = false, fontScale = 1.3f) { homeContent() }

    @Test
    fun settingsRu() = capture("stage03_settings_ru_light", dark = false) {
        SettingsScreen(
            settings = AppSettings(AppLanguage.RUSSIAN, NumeralStyle.LATIN),
            onBack = {},
            onLanguageChange = {},
            onNumeralsChange = {},
        )
    }
}
