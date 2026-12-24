package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.netnegahban.app.core.model.PingMethod
import com.netnegahban.app.core.model.PingResultData
import com.netnegahban.app.core.model.PingTarget
import com.netnegahban.app.ui.ping.PingScreenContent
import com.netnegahban.app.ui.ping.PingUiState
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class PingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pretestShowsTargetsMethodHonestyAndStartsPreset() {
        var started: PingTarget? = null
        val preset = PingTarget("cloudflare_dns", "1.1.1.1", 53, null)
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PingScreenContent(
                    state = PingUiState.PreTest(target = preset),
                    presets = listOf(preset),
                    gateway = null,
                    networkAvailable = true,
                    onBack = {},
                    onSelectTarget = {},
                    onCustomHostChange = {},
                    onStart = { started = it },
                    onStartCustom = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("روش همیشه کنار عدد نوشته می‌شود: UDP اگر جواب داد، وگرنه TCP. هیچ‌وقت TCP را ICMP جا نمی‌زنیم.").assertIsDisplayed()
        compose.onNodeWithText("شروع پینگ").performClick()
        compose.waitForIdle()
        assertEquals("1.1.1.1", started?.host)
    }

    @Test
    fun allLostStateExplainsNetworkVersusTarget() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PingScreenContent(
                    state = PingUiState.Result(
                        target = PingTarget("cloudflare_dns", "1.1.1.1", 53, null),
                        result = PingResultData(
                            "cloudflare_dns", "1.1.1.1", PingMethod.TCP_CONNECT, 10, 0, 10_000,
                            null, null, null, null, null, emptyList(),
                        ),
                    ),
                    presets = emptyList(),
                    gateway = null,
                    networkAvailable = false,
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
        compose.onNodeWithText("هیچ پاسخی نیامد").assertIsDisplayed()
        compose.onNodeWithText("اول اتصال اینترنت را چک کن؛ وقتی شبکه نیست هیچ هدفی جواب نمی‌دهد.").assertIsDisplayed()
        compose.onNodeWithText("روش: TCP — چون ICMP روی این شبکه بسته است").assertIsDisplayed()
    }
}
