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
import com.netnegahban.app.core.model.DiagnosisInputData
import com.netnegahban.app.ui.diagnosis.DiagnosisScreenContent
import com.netnegahban.app.ui.diagnosis.DiagnosisUiState
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun diagnosisShot(compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>, name: String) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DiagnosisScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun result() {
        val report = CoreFacade.diagnoseNetwork(
            DiagnosisInputData("wifi", true, false, false, false, signalPoor = true, wifiCongested = true, dnsSlow = true),
        )!!
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = false, motionEnabled = false) {
                    DiagnosisScreenContent(DiagnosisUiState.Result(report), {}, {}, {})
                }
            }
        }
        diagnosisShot(compose, "stage17_diagnosis_fa_result_light")
    }
}
