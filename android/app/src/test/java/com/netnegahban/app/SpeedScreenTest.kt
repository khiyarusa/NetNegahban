package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedProgress
import com.netnegahban.app.core.model.SpeedResult
import com.netnegahban.app.core.model.SpeedPhaseOption
import com.netnegahban.app.core.model.ResultConfidence
import com.netnegahban.app.ui.speed.SpeedScreenContent
import com.netnegahban.app.ui.speed.SpeedUiState
import com.netnegahban.app.ui.speed.SpeedVerdict
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class SpeedScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pretestShowsDataWarningModesAndMeteredConfirm() {
        var selected: SpeedModeOption? = null
        var started = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                SpeedScreenContent(
                    state = SpeedUiState.PreTest(mode = SpeedModeOption.LOW),
                    metered = true,
                    onBack = {},
                    onSelectMode = { selected = it },
                    onStart = { started = true },
                    onCancel = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("قبل از شروع بدان").assertIsDisplayed()
        compose.onNodeWithText("کم‌مصرف").assertIsDisplayed()
        compose.onNodeWithText("معمولی").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(SpeedModeOption.NORMAL, selected)
        compose.onNodeWithText("تأیید و شروع روی داده همراه").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(started)
    }

    @Test
    fun runningShowsCancelAndResultShowsVerdict() {
        var cancelled = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                SpeedScreenContent(
                    state = SpeedUiState.Running(
                        mode = SpeedModeOption.LOW,
                        progress = SpeedProgress(
                            phase = SpeedPhaseOption.DOWNLOAD,
                            elapsedMs = 1200,
                            instantBps = 25_000_000,
                            bytesSoFar = 1_500_000,
                            connectionsActive = 4,
                            dataCapBytes = 5_000_000,
                            partialBps = null,
                        ),
                        history = listOf(1f, 5f, 12f, 25f),
                    ),
                    metered = false,
                    onBack = {},
                    onSelectMode = {},
                    onStart = {},
                    onCancel = { cancelled = true },
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("در حال اندازه‌گیری دانلود…").assertIsDisplayed()
        compose.onNodeWithText("لغو تست").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(cancelled)
    }

    @Test
    fun resultVerdictIsPlainWords() {
        val result = SpeedResult(
            serverId = "cloudflare",
            serverCity = "Anycast (Global)",
            downloadBps = 25_000_000,
            samples = 10,
            bytesUsed = 5_000_000,
            durationMs = 2000,
            confidence = ResultConfidence.HIGH,
            connectionsPeak = 4,
        )
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                SpeedScreenContent(
                    state = SpeedUiState.Result(SpeedModeOption.LOW, result, SpeedVerdict.FOUR_K_GAMING),
                    metered = false,
                    onBack = {},
                    onSelectMode = {},
                    onStart = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("برای فیلم 4K و بازی آنلاین خوبه").assertIsDisplayed()
        compose.onNodeWithText("در تاریخچه ذخیره شد").assertIsDisplayed()
    }
}
