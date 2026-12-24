package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.home.ConnectionHeroLive
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun heroShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    snapshot: ConnectionSnapshot,
    name: String,
    dark: Boolean,
    rtl: Boolean,
) {
    compose.setContent {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.padding(20.dp),
                ) {
                    ConnectionHeroLive(snapshot = snapshot, onTap = {})
                }
            }
        }
    }
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}

private fun connected() = ConnectionSnapshot(
    transport = Transport.MOBILE,
    operatorName = "ایرانسل",
    rat = Rat.NR_5G,
    signalDbm = -82,
    signalLevel = 4,
    metered = true,
    validated = true,
    quality = SignalQuality.EXCELLENT,
)

private fun airplane() = ConnectionSnapshot(airplaneMode = true, transport = Transport.NONE, quality = SignalQuality.OFFLINE)
private fun captive() = ConnectionSnapshot(
    transport = Transport.WIFI,
    captivePortal = true,
    validated = false,
    quality = SignalQuality.POOR,
)
private fun vpn() = ConnectionSnapshot(
    transport = Transport.MOBILE,
    operatorName = "همراه اول",
    rat = Rat.LTE_4G,
    signalDbm = -100,
    signalLevel = 2,
    vpn = true,
    validated = true,
    quality = SignalQuality.FAIR,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectionScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun connectedLight() = heroShot(compose, connected(), "stage05_hero_fa_connected_light", false, true)
    @Test fun connectedDark() = heroShot(compose, connected(), "stage05_hero_fa_connected_dark", true, true)
    @Test fun airplaneLight() = heroShot(compose, airplane(), "stage05_hero_fa_airplane_light", false, true)
    @Test fun captiveLight() = heroShot(compose, captive(), "stage05_hero_fa_captive_light", false, true)
    @Test fun vpnDark() = heroShot(compose, vpn(), "stage05_hero_fa_vpn_dark", true, true)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectionScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun connectedLight() = heroShot(compose, connected(), "stage05_hero_en_connected_light", false, false)
    @Test fun connectedDark() = heroShot(compose, connected(), "stage05_hero_en_connected_dark", true, false)
    @Test fun airplaneLight() = heroShot(compose, airplane(), "stage05_hero_en_airplane_light", false, false)
    @Test fun captiveLight() = heroShot(compose, captive(), "stage05_hero_en_captive_light", false, false)
    @Test fun vpnDark() = heroShot(compose, vpn(), "stage05_hero_en_vpn_dark", true, false)
}
