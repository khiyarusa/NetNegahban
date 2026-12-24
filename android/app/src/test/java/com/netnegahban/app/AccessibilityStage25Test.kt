package com.netnegahban.app

import android.content.Context
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.ui.settings.AccessibilitySettingsContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class AccessibilityStage25Test {
    @get:Rule val compose = createComposeRule()

    @Test
    fun chipTouchTargetIsAtLeast48dp() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                NnChip(text = "تست", selected = true, onClick = {})
            }
        }
        val bounds = compose.onNode(hasText("تست") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("chip width ${bounds.width} < 96px", bounds.width >= 96f)
        assertTrue("chip height ${bounds.height} < 96px", bounds.height >= 96f)
    }

    @Test
    fun homeOffersThreeAccessibleMainChoices() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
                    LocalConnectionOverride provides ConnectionSnapshot(
                        transport = Transport.WIFI,
                        validated = true,
                        quality = SignalQuality.GOOD,
                        rat = Rat.LTE_4G,
                    ),
                ) {
                    HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
                }
            }
        }
        compose.onNodeWithText("تست سرعت").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("مصرف من").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("چرا کنده؟").assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun accessibilitySettingsToggleAndGuidanceWork() {
        var reduce = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                AccessibilitySettingsContent(
                    reduceMotion = false,
                    onReduceMotionChange = { reduce = it },
                    onOpenAccessibility = {},
                    onOpenDisplay = {},
                )
            }
        }
        compose.onNodeWithText("دسترس‌پذیری").assertIsDisplayed()
        compose.onNodeWithText("اندازه متن").assertIsDisplayed()
        compose.onNodeWithText("TalkBack").assertIsDisplayed()
        compose.onNodeWithText("حرکت کمتر").performClick()
        assertTrue(reduce)
    }

    @Test
    fun reduceMotionPreferencePersistsInSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setReduceMotion(true)
        assertTrue(repo.settings.first().reduceMotion)
        repo.clear()
        assertTrue(!repo.settings.first().reduceMotion)
    }
}
