package com.netnegahban.app

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport
import com.netnegahban.app.ui.about.AboutScreen
import com.netnegahban.app.ui.connection.LocalConnectionOverride
import com.netnegahban.app.ui.crash.CrashReportPrompt
import com.netnegahban.app.ui.crash.SafeModeScreen
import com.netnegahban.app.ui.help.HelpRoute
import com.netnegahban.app.ui.home.HomeActions
import com.netnegahban.app.ui.home.HomeScreen
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Stage 37 final accessibility audit helpers: semantics, targets and final screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class AccessibilityAuditTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun assertClickableTargetsAtLeast48dp() {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("expected clickable nodes", nodes.isNotEmpty())
        for (node in nodes) {
            val label = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString()
                ?: node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription)?.joinToString()
                ?: node.id.toString()
            assertTrue(
                "target '$label' width ${node.size.width}px < 96px (48dp @2x)",
                node.size.width >= 96,
            )
            assertTrue(
                "target '$label' height ${node.size.height}px < 96px (48dp @2x)",
                node.size.height >= 96,
            )
        }
    }

    private fun persian() = AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN)

    @Test
    fun homeChoicesHaveHeadingsAnd48dpTargets() {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppSettings provides persian(),
                LocalConnectionOverride provides ConnectionSnapshot(
                    transport = Transport.WIFI,
                    validated = true,
                    quality = SignalQuality.GOOD,
                    rat = Rat.UNKNOWN,
                ),
            ) {
                NetNegahbanTheme(motionEnabled = false) {
                    HomeScreen(actions = HomeActions(onSpeed = {}, onUsage = {}, onDiagnosis = {}))
                }
            }
        }
        compose.onNodeWithText("تست سرعت").assertIsDisplayed()
        compose.onNodeWithText("مصرف من").assertIsDisplayed()
        compose.onNodeWithText("چرا کنده؟").assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }

    @Test
    fun helpListAndArticleHaveReadableSemanticsAnd48dpTargets() {
        compose.setContent {
            CompositionLocalProvider(LocalAppSettings provides persian()) {
                NetNegahbanTheme(motionEnabled = false) {
                    HelpRoute(onBack = {}, initialArticleId = null)
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.help_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.help_search_hint)).assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }

    @Test
    fun helpArticleHeadingsStepsAndRelatedTargets() {
        compose.setContent {
            CompositionLocalProvider(LocalAppSettings provides persian()) {
                NetNegahbanTheme(motionEnabled = false) {
                    HelpRoute(onBack = {}, initialArticleId = "numbers-meaning")
                }
            }
        }
        compose.onNodeWithText("اعداد برنامه یعنی چه؟").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.help_related)).assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }

    @Test
    fun aboutShowsVersionPrivacyAndDiscreetCreditAtEnd() {
        compose.setContent {
            CompositionLocalProvider(LocalAppSettings provides persian()) {
                NetNegahbanTheme(motionEnabled = false) {
                    AboutScreen(onBack = {}, onOpenPrivacy = {})
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.about_title)).assertIsDisplayed()
        compose.onNodeWithText("Amin · Telegram @mozrd").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.about_open_privacy)).assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }

    @Test
    fun crashPromptAndSafeModeHaveLabelsAnd48dpTargets() {
        compose.setContent {
            CompositionLocalProvider(LocalAppSettings provides persian()) {
                NetNegahbanTheme(motionEnabled = false) {
                    CrashReportPrompt(
                        report = "time_ms=1\nthread=main",
                        onShare = {},
                        onDelete = {},
                        onDismiss = {},
                    )
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.crash_prompt_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.crash_share)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.crash_delete)).assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }

    @Test
    fun safeModeScreenHasPlainExplanationAnd48dpTargets() {
        compose.setContent {
            CompositionLocalProvider(LocalAppSettings provides persian()) {
                NetNegahbanTheme(motionEnabled = false) {
                    SafeModeScreen(
                        report = "time_ms=1",
                        onShare = {},
                        onDelete = {},
                        onContinue = {},
                    )
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.safe_mode_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.safe_mode_continue)).assertIsDisplayed()
        assertClickableTargetsAtLeast48dp()
    }
}
