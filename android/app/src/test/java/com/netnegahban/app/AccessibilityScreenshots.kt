package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import com.netnegahban.app.core.model.BufferbloatGrade
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.PlanStatusData
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedResult
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.plan.PlanRingContent
import com.netnegahban.app.ui.settings.AccessibilitySettingsContent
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

private fun a11yShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
    deuteranopia: Boolean = false,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    val outBitmap = if (deuteranopia) simulateDeuteranopia(bitmap) else bitmap
    File(dir, "$name.png").outputStream().use { out -> outBitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

/** Machado 2009 deuteranopia severity 1.0 matrix for colour-blind review artifacts. */
private fun simulateDeuteranopia(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = (p ushr 24) and 0xFF
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val nr = (0.367322 * r + 0.860646 * g - 0.227968 * b).toInt().coerceIn(0, 255)
        val ng = (0.280085 * r + 0.672501 * g + 0.047413 * b).toInt().coerceIn(0, 255)
        val nb = (-0.011820 * r + 0.042940 * g + 0.968881 * b).toInt().coerceIn(0, 255)
        pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private val a11yPlanDraft = PlanDraft(
    operatorId = "irancell",
    volumeBytes = 20_000_000_000,
    usedBytes = 5_000_000_000,
    periodDays = 30,
    elapsedDays = 10,
)
private val a11yPlanStatus = PlanStatusData(
    effectiveVolumeBytes = 20_000_000_000,
    effectiveUsedBytes = 5_000_000_000,
    remainingBytes = 15_000_000_000,
    daysLeft = 20,
    dailyPaceBytes = 500_000_000,
    predictedDaysToEmpty = 20,
    requiredDailyBytes = 750_000_000,
    exhausted = false,
    predictedEndYear = 1404,
    predictedEndMonth = 1,
    predictedEndDay = 1,
)
private val a11ySpeedResult = SpeedUiState.Result(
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
        grade = BufferbloatGrade.C,
    ),
    verdict = SpeedVerdict.FOUR_K_GAMING,
)

private val a11yConnection = ConnectionSnapshot(
    transport = Transport.WIFI,
    operatorName = "ایرانسل",
    rat = Rat.LTE_4G,
    signalLevel = 4,
    signalDbm = -80,
    validated = true,
    quality = SignalQuality.GOOD,
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(
        name: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
        motion: Boolean = false,
        deuteranopia: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(d.density, fontScale),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
                LocalConnectionOverride provides a11yConnection,
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = motion) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        a11yShot(compose, name, deuteranopia)
    }

    @Test fun a11ySettingsLight() = shot("stage25_a11y_settings_fa_light") {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            androidx.compose.foundation.layout.Column {
                AccessibilitySettingsContent(false, {}, {}, {})
            }
        }
    }

    @Test fun a11ySettingsFont200() = shot("stage25_a11y_settings_fa_font200", fontScale = 2f) {
        Box(Modifier.fillMaxSize().padding(12.dp)) {
            androidx.compose.foundation.layout.Column {
                AccessibilitySettingsContent(false, {}, {}, {})
            }
        }
    }

    @Test fun homeFont200() = shot("stage25_a11y_home_fa_font200", fontScale = 2f) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }

    @Test fun homeFont200Dark() = shot("stage25_a11y_home_fa_font200_dark", dark = true, fontScale = 2f) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }

    @Test fun speedPretestFont200() = shot("stage25_a11y_speed_pretest_fa_font200", fontScale = 2f) {
        SpeedScreenContent(
            state = SpeedUiState.PreTest(),
            metered = false,
            onBack = {}, onSelectMode = {}, onStart = {}, onCancel = {}, onRetry = {},
        )
    }

    @Test fun speedResultFont200() = shot("stage25_a11y_speed_result_fa_font200", fontScale = 2f) {
        SpeedScreenContent(
            state = a11ySpeedResult,
            metered = false,
            onBack = {}, onSelectMode = {}, onStart = {}, onCancel = {}, onRetry = {},
        )
    }

    @Test fun planFont200() = shot("stage25_a11y_plan_fa_font200", fontScale = 2f) {
        PlanRingContent(draft = a11yPlanDraft, status = a11yPlanStatus, onEdit = {}, onBack = {})
    }

    @Test fun reducedHomeLight() = shot("stage25_reduced_home_fa_light", motion = false) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }

    @Test fun deuteranopiaHome() = shot("stage25_deuteranopia_home_fa_light", deuteranopia = true) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }

    @Test fun deuteranopiaSpeedResult() = shot("stage25_deuteranopia_speed_result_fa_light", deuteranopia = true) {
        SpeedScreenContent(
            state = a11ySpeedResult,
            metered = false,
            onBack = {}, onSelectMode = {}, onStart = {}, onCancel = {}, onRetry = {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(
        name: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
        motion: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(d.density, fontScale),
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
                LocalConnectionOverride provides a11yConnection.copy(operatorName = "Example Mobile"),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = motion) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        a11yShot(compose, name)
    }

    @Test fun a11ySettingsDark() = shot("stage25_a11y_settings_en_dark", dark = true) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            androidx.compose.foundation.layout.Column {
                AccessibilitySettingsContent(true, {}, {}, {})
            }
        }
    }

    @Test fun homeFont200() = shot("stage25_a11y_home_en_font200", fontScale = 2f) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }

    @Test fun reducedHomeDark() = shot("stage25_reduced_home_en_dark", dark = true, motion = false) {
        HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
    }
}
