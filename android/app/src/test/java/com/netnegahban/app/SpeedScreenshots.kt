package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedPhaseOption
import com.netnegahban.app.core.model.SpeedProgress
import com.netnegahban.app.core.model.SpeedResult
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.speed.SpeedScreenContent
import com.netnegahban.app.ui.speed.SpeedUiState
import com.netnegahban.app.ui.speed.SpeedVerdict
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun speedShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    state: SpeedUiState,
    metered: Boolean,
    name: String,
    dark: Boolean,
    rtl: Boolean,
    language: AppLanguage,
) {
    compose.setContent {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalAppSettings provides AppSettings(language, NumeralStyle.LATIN),
        ) {
            NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                SpeedScreenContent(
                    state = state,
                    metered = metered,
                    onBack = {},
                    onSelectMode = {},
                    onStart = {},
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

private val runningState = SpeedUiState.Running(
    mode = SpeedModeOption.NORMAL,
    progress = SpeedProgress(
        phase = SpeedPhaseOption.DOWNLOAD,
        elapsedMs = 4200,
        instantBps = 38_500_000,
        bytesSoFar = 14_200_000,
        connectionsActive = 4,
        dataCapBytes = 25_000_000,
        partialBps = null,
    ),
    history = listOf(2f, 8f, 15f, 22f, 30f, 38.5f, 33f, 37f, 38.5f, 36f, 38f),
)

private val resultState = SpeedUiState.Result(
    mode = SpeedModeOption.NORMAL,
    result = SpeedResult(
        serverId = "cloudflare",
        serverCity = "Anycast (Global)",
        downloadBps = 38_500_000,
        samples = 24,
        bytesUsed = 24_800_000,
        durationMs = 7200,
        confidence = ResultConfidence.HIGH,
        connectionsPeak = 4,
        uploadBps = 12_400_000,
        uploadSamples = 18,
        uploadBytes = 12_000_000,
        idlePingUs = 24_000,
        loadedDownUs = 68_000,
        loadedUpUs = 95_000,
        bloatDeltaUs = 71_000,
        grade = com.netnegahban.app.core.model.BufferbloatGrade.C,
    ),
    verdict = SpeedVerdict.FOUR_K_GAMING,
)

private val uploadRunningState = SpeedUiState.Running(
    mode = SpeedModeOption.NORMAL,
    progress = SpeedProgress(
        phase = SpeedPhaseOption.UPLOAD,
        elapsedMs = 6500,
        instantBps = 12_400_000,
        bytesSoFar = 5_200_000,
        connectionsActive = 4,
        dataCapBytes = 25_000_000,
        partialBps = null,
        loadedPingUs = 95_000,
    ),
    history = listOf(2f, 5f, 9f, 12.4f, 10f, 11.5f, 12.4f),
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeedScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun pretestLight() = speedShot(compose, SpeedUiState.PreTest(), false, "stage06_speed_pretest_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun pretestDarkMetered() = speedShot(compose, SpeedUiState.PreTest(), true, "stage06_speed_pretest_fa_dark_metered", true, true, AppLanguage.PERSIAN)
    @Test fun runningLight() = speedShot(compose, runningState, false, "stage06_speed_running_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun runningDark() = speedShot(compose, runningState, false, "stage06_speed_running_fa_dark", true, true, AppLanguage.PERSIAN)
    @Test fun resultLight() = speedShot(compose, resultState, false, "stage06_speed_result_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun resultDark() = speedShot(compose, resultState, false, "stage06_speed_result_fa_dark", true, true, AppLanguage.PERSIAN)
    @Test fun uploadRunningLight() = speedShot(compose, uploadRunningState, false, "stage07_speed_upload_fa_light", false, true, AppLanguage.PERSIAN)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeedScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun pretestLight() = speedShot(compose, SpeedUiState.PreTest(), false, "stage06_speed_pretest_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun pretestDarkMetered() = speedShot(compose, SpeedUiState.PreTest(), true, "stage06_speed_pretest_en_dark_metered", true, false, AppLanguage.ENGLISH)
    @Test fun runningLight() = speedShot(compose, runningState, false, "stage06_speed_running_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun runningDark() = speedShot(compose, runningState, false, "stage06_speed_running_en_dark", true, false, AppLanguage.ENGLISH)
    @Test fun uploadRunningLight() = speedShot(compose, uploadRunningState, false, "stage07_speed_upload_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultLight() = speedShot(compose, resultState, false, "stage06_speed_result_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultDark() = speedShot(compose, resultState, false, "stage06_speed_result_en_dark", true, false, AppLanguage.ENGLISH)
}
