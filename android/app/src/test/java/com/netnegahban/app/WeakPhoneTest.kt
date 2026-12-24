package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.WeakPhoneMode
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.core.platform.DeviceTier
import com.netnegahban.app.core.platform.WeakPhonePolicy
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.settings.SettingsScreen
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

class WeakPhonePolicyTest {
    private val weakDevice = DeviceTier(totalRamMb = 2048, cpuCores = 4, sdkInt = 30, lowRamFlag = false)
    private val midDevice = DeviceTier(totalRamMb = 6144, cpuCores = 8, sdkInt = 34, lowRamFlag = false)
    private val unknownRam = DeviceTier(totalRamMb = 0, cpuCores = 8, sdkInt = 34, lowRamFlag = false)

    @Test
    fun autoDetectsWeakByRam() {
        assertTrue(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.AUTO, weakDevice))
        assertFalse(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.AUTO, midDevice))
    }

    @Test
    fun autoHonorsLowRamFlagAndUnknownRam() {
        assertTrue(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.AUTO, midDevice.copy(lowRamFlag = true)))
        assertFalse(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.AUTO, unknownRam))
    }

    @Test
    fun manualOverrideWins() {
        assertTrue(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.ON, midDevice))
        assertFalse(WeakPhonePolicy.shouldUseWeakMode(WeakPhoneMode.OFF, weakDevice))
    }

    @Test
    fun decorationScalesButCapabilityPersists() {
        assertEquals(60, WeakPhonePolicy.maxGraphPoints(true))
        assertEquals(120, WeakPhonePolicy.maxGraphPoints(false))
        assertEquals(4, WeakPhonePolicy.maxProbeConnections(true))
        assertEquals(8, WeakPhonePolicy.maxProbeConnections(false))
        assertEquals(5, WeakPhonePolicy.progressUpdateHz(true))
        assertEquals(10, WeakPhonePolicy.progressUpdateHz(false))
        assertEquals(200L, WeakPhonePolicy.progressMinIntervalMs(true))
        assertEquals(3, WeakPhonePolicy.skeletonLines(true, 6))
        assertEquals(6, WeakPhonePolicy.skeletonLines(false, 6))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeakPhoneScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN, weakPhoneMode = WeakPhoneMode.ON),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false, weakPhoneMode = true) {
                    Column(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        compose.waitForIdle()
        val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    private val connection = ConnectionSnapshot(
        transport = Transport.MOBILE,
        operatorName = "ایرانسل",
        rat = Rat.LTE_4G,
        signalLevel = 4,
        signalDbm = -80,
        validated = true,
        quality = SignalQuality.EXCELLENT,
    )

    @Test fun weakHomeLight() = shot("stage28_weak_home_fa_light", false) {
        CompositionLocalProvider(LocalConnectionOverride provides connection) {
            HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
        }
    }

    @Test fun weakSettingsLight() = shot("stage28_weak_settings_fa_light", false) {
        SettingsScreen(
            settings = AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN, onboardingVersion = 1, weakPhoneMode = WeakPhoneMode.ON),
            onBack = {},
            onLanguageChange = {},
            onNumeralsChange = {},
            weakPhoneActive = true,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeakPhoneScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN, weakPhoneMode = WeakPhoneMode.ON),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false, weakPhoneMode = true) {
                    Column(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        compose.waitForIdle()
        val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    private val connection = ConnectionSnapshot(
        transport = Transport.WIFI,
        operatorName = "Wi-Fi",
        rat = Rat.UNKNOWN,
        signalLevel = 3,
        signalDbm = -60,
        validated = true,
        quality = SignalQuality.GOOD,
    )

    @Test fun weakHomeDark() = shot("stage28_weak_home_en_dark", true) {
        CompositionLocalProvider(LocalConnectionOverride provides connection) {
            HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
        }
    }

    @Test fun weakSettingsDark() = shot("stage28_weak_settings_en_dark", true) {
        SettingsScreen(
            settings = AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN, onboardingVersion = 1, weakPhoneMode = WeakPhoneMode.ON),
            onBack = {},
            onLanguageChange = {},
            onNumeralsChange = {},
            weakPhoneActive = true,
        )
    }
}
