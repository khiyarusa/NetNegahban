package com.netnegahban.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.ui.home.CoachMarksCard
import com.netnegahban.app.ui.onboarding.OnboardingScreen
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class OnboardingFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun skipAllReachesHomeImmediately() {
        var finished = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                OnboardingScreen(
                    settings = AppSettings(),
                    permissions = PermissionSnapshot(),
                    onFinish = { finished = true },
                )
            }
        }
        compose.onNodeWithText("رد کردن").performClick()
        compose.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun threeStepsProceedAndGrantPathCallsRequest() {
        var finished = false
        var notificationsRequested = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                OnboardingScreen(
                    settings = AppSettings(),
                    permissions = PermissionSnapshot(),
                    onRequestNotifications = {
                        notificationsRequested = true
                        true
                    },
                    onFinish = { finished = true },
                )
            }
        }
        compose.onNodeWithText("نگهبان اینترنت، ساده و صادق").assertIsDisplayed()
        compose.onNodeWithText("ادامه").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("زبان و اعداد").assertIsDisplayed()
        compose.onNodeWithText("ادامه").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("اجازه‌هایی که لازم داریم").assertIsDisplayed()
        compose.onNodeWithText("اجازه دادن به اعلان").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(notificationsRequested)
        compose.onNodeWithText("شروع استفاده").performClick()
        compose.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun denialPathIsGracefulAndExplainsDegradation() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                OnboardingScreen(
                    settings = AppSettings(),
                    permissions = PermissionSnapshot(false, false, false),
                    initialStep = 2,
                )
            }
        }
        val inactive = compose.onAllNodesWithText("فعال نیست").fetchSemanticsNodes()
        assertTrue("expected inactive status on permission cards", inactive.isNotEmpty())
        val degraded = compose.onAllNodesWithText("بدون این", substring = true).fetchSemanticsNodes()
        assertTrue("expected graceful degradation text on permission cards", degraded.isNotEmpty())
    }

    @Test
    fun grantedPathShowsActiveState() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                OnboardingScreen(
                    settings = AppSettings(),
                    permissions = PermissionSnapshot(true, true, true),
                    initialStep = 2,
                )
            }
        }
        val active = compose.onAllNodesWithText("فعال است").fetchSemanticsNodes()
        assertTrue("expected active status for granted permission", active.isNotEmpty())
    }

    @Test
    fun coachMarksAdvanceAndDismissOnce() {
        var dismissed = false
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CoachMarksCard(onDismiss = { dismissed = true })
                }
            }
        }
        compose.onNodeWithText("گام 1 از 3").assertIsDisplayed()
        compose.onNodeWithText("بعدی").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("گام 2 از 3").assertIsDisplayed()
        compose.onNodeWithText("فهمیدم").performClick()
        compose.waitForIdle()
        assertTrue(dismissed)
    }
}
