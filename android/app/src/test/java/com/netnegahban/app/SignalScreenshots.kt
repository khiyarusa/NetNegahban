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
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.SignalSampleData
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.signal.SignalScreenContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun signalShot(compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>, name: String) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignalScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, sample: SignalSampleData) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = false, motionEnabled = false) {
                    SignalScreenContent(sample, CoreFacade.analyzeSignal(sample), {}, {})
                }
            }
        }
        signalShot(compose, name)
    }

    @Test fun good() = shot("stage15_signal_fa_good_light", SignalSampleData("LTE", 3, -90, -12, 15f, 3, "ایرانسل"))
    @Test fun congested() = shot("stage15_signal_fa_congested_light", SignalSampleData("LTE", 3, -80, -18, 2f, 4, "ایرانسل"))
    @Test fun unavailable() = shot("stage15_signal_fa_unavailable_light", SignalSampleData("UNKNOWN", null, null, null, null, null, null))
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignalScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun good() {
        val sample = SignalSampleData("LTE", 3, -90, -12, 15f, 3, "Irancell")
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = false, motionEnabled = false) {
                    SignalScreenContent(sample, CoreFacade.analyzeSignal(sample), {}, {})
                }
            }
        }
        signalShot(compose, "stage15_signal_en_good_light")
    }
}
