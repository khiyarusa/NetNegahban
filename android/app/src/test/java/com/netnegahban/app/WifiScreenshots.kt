package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.model.WifiSnapshot
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.WifiNetworkData
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.wifi.WifiScreenContent
import com.netnegahban.app.ui.wifi.WifiUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun wifiShot(compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>, name: String) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

private val seededWifiSnapshot: WifiSnapshot = run {
    val nets = listOf(
        WifiNetworkData("own", "Home", false, 6, 2437, -52, 20, "WPA3", true),
        WifiNetworkData("a", "Cafe", false, 6, 2437, -60, 20, "WPA2", false),
        WifiNetworkData("b", "", true, 11, 2462, -75, 20, "OPEN", false),
    )
    WifiSnapshot(nets, CoreFacade.analyzeWifiChannels(nets)!!, System.currentTimeMillis() - 12_000, "Home", -52)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WifiScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, state: WifiUiState) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = false, motionEnabled = false) {
                    WifiScreenContent(state, false, false, null, {}, {}, {}, {})
                }
            }
        }
        wifiShot(compose, name)
    }

    @Test fun content() = shot("stage14_wifi_fa_content_light", WifiUiState.Content(seededWifiSnapshot))
    @Test fun denied() = shot("stage14_wifi_fa_denied_light", WifiUiState.Denied(null))
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WifiScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun content() {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = false, motionEnabled = false) {
                    WifiScreenContent(WifiUiState.Content(seededWifiSnapshot), false, false, null, {}, {}, {}, {})
                }
            }
        }
        wifiShot(compose, "stage14_wifi_en_content_light")
    }
}
