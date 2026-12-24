package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.CompositionLocalProvider
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.NetNegahbanApp
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class HomeShellTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun homeShowsExactlyThreeMainChoicesAndNavigates() {
        compose.setContent {
            CompositionLocalProvider(
                LocalConnectionOverride provides ConnectionSnapshot(
                    transport = Transport.MOBILE,
                    operatorName = "ایرانسل",
                    rat = Rat.LTE_4G,
                    signalLevel = 4,
                    signalDbm = -80,
                    validated = true,
                    quality = SignalQuality.EXCELLENT,
                ),
            ) {
                NetNegahbanTheme(motionEnabled = false) { NetNegahbanApp() }
            }
        }
        compose.onNodeWithText("تست سرعت").assertIsDisplayed()
        compose.onNodeWithText("مصرف من").assertIsDisplayed()
        compose.onNodeWithText("چرا کنده؟").assertIsDisplayed()
        compose.onNodeWithText("تست سرعت").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("به‌زودی در همین نسخه").assertIsDisplayed()
    }
}
