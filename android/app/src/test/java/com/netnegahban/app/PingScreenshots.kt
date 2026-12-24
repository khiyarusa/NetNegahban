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
import com.netnegahban.app.core.model.PingMethod
import com.netnegahban.app.core.model.PingProgressData
import com.netnegahban.app.core.model.PingResultData
import com.netnegahban.app.core.model.PingSampleData
import com.netnegahban.app.core.model.PingTarget
import com.netnegahban.app.core.model.TargetError
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.ping.PingScreenContent
import com.netnegahban.app.ui.ping.PingUiState
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun pingShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    state: PingUiState,
    name: String,
    dark: Boolean,
    rtl: Boolean,
    language: AppLanguage,
    networkAvailable: Boolean = true,
) {
    compose.setContent {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalAppSettings provides AppSettings(language, NumeralStyle.LATIN),
        ) {
            NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                PingScreenContent(
                    state = state,
                    presets = listOf(
                        PingTarget("cloudflare_dns", "1.1.1.1", 53, null),
                        PingTarget("google_dns", "8.8.8.8", 53, null),
                    ),
                    gateway = null,
                    networkAvailable = networkAvailable,
                    onBack = {},
                    onSelectTarget = {},
                    onCustomHostChange = {},
                    onStart = {},
                    onStartCustom = {},
                    onCancel = {},
                    onRetry = {},
                )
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

private val pingTarget = PingTarget("cloudflare_dns", "1.1.1.1", 53, null)
private val pingRunning = PingUiState.Running(
    target = pingTarget,
    progress = PingProgressData(4, 10, 42_000, PingMethod.UDP_ECHO, 4, 4),
    liveRtts = listOf(40f, 44f, 38f, 42f),
)
private val pingResult = PingUiState.Result(
    target = pingTarget,
    result = PingResultData(
        targetLabel = "cloudflare_dns",
        host = "1.1.1.1",
        method = PingMethod.UDP_ECHO,
        sent = 10,
        received = 9,
        lossBp = 1000,
        minUs = 38_000,
        p50Us = 42_000,
        p95Us = 110_000,
        maxUs = 130_000,
        jitterUs = 8_500.0,
        samples = List(10) { PingSampleData(it + 1, if (it == 7) null else 42_000) },
    ),
)
private val pingAllLost = PingUiState.Result(
    target = pingTarget,
    result = PingResultData(
        targetLabel = "cloudflare_dns",
        host = "1.1.1.1",
        method = PingMethod.TCP_CONNECT,
        sent = 10,
        received = 0,
        lossBp = 10_000,
        minUs = null,
        p50Us = null,
        p95Us = null,
        maxUs = null,
        jitterUs = null,
        samples = List(10) { PingSampleData(it + 1, null) },
    ),
)
private val pingCustomError = PingUiState.PreTest(
    target = PingTarget("custom", "", 443, false),
    customHost = "http://bad host",
    customError = TargetError.INVALID,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PingScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun runningLight() = pingShot(compose, pingRunning, "stage08_ping_running_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun resultDark() = pingShot(compose, pingResult, "stage08_ping_result_fa_dark", true, true, AppLanguage.PERSIAN)
    @Test fun allLostLight() = pingShot(compose, pingAllLost, "stage08_ping_all_lost_fa_light", false, true, AppLanguage.PERSIAN, false)
    @Test fun customErrorLight() = pingShot(compose, pingCustomError, "stage08_ping_custom_error_fa_light", false, true, AppLanguage.PERSIAN)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PingScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun runningLight() = pingShot(compose, pingRunning, "stage08_ping_running_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultLight() = pingShot(compose, pingResult, "stage08_ping_result_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultDark() = pingShot(compose, pingResult, "stage08_ping_result_en_dark", true, false, AppLanguage.ENGLISH)
    @Test fun allLostLight() = pingShot(compose, pingAllLost, "stage08_ping_all_lost_en_light", false, false, AppLanguage.ENGLISH, false)
    @Test fun customErrorLight() = pingShot(compose, pingCustomError, "stage08_ping_custom_error_en_light", false, false, AppLanguage.ENGLISH)
}
