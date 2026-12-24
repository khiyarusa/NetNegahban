package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.netnegahban.app.ui.screens.PlaceholderScreen
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class AccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun backButtonHasLocalizedDescriptionAnd48dpTarget() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PlaceholderScreen(title = "تست سرعت", onBack = {})
            }
        }
        val back = compose.onNodeWithContentDescription("بازگشت")
        back.assertIsDisplayed()
        val bounds = back.fetchSemanticsNode().boundsInRoot
        // xhdpi density 2x: 48dp == 96px
        assertTrue("back touch width ${bounds.width} < 96px", bounds.width >= 96f)
        assertTrue("back touch height ${bounds.height} < 96px", bounds.height >= 96f)
        compose.onNodeWithText("به‌زودی در همین نسخه").assertIsDisplayed()
    }
}
