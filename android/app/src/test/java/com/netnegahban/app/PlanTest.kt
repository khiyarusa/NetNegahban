package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.PlanStatusData
import com.netnegahban.app.ui.plan.PlanRingContent
import com.netnegahban.app.ui.plan.PlanWizardContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class PlanTest {
    @get:Rule val compose = createComposeRule()

    private val draft = PlanDraft(
        operatorId = "irancell",
        volumeBytes = 20_000_000_000,
        usedBytes = 5_000_000_000,
        periodDays = 30,
        elapsedDays = 10,
    )
    private val status = PlanStatusData(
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

    @Test
    fun ringShowsRemainingDaysLeftAndEstimateChip() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PlanRingContent(draft = draft, status = status, onEdit = {}, onBack = {})
            }
        }
        compose.onNodeWithText("باقی‌مانده بسته").assertIsDisplayed()
        compose.onNodeWithText("تخمینی").assertIsDisplayed()
        compose.onNodeWithText("ویرایش بسته").assertIsDisplayed()
    }

    @Test
    fun exhaustedRingShowsFinishedState() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PlanRingContent(
                    draft = draft,
                    status = status.copy(remainingBytes = 0, exhausted = true, daysLeft = 5),
                    onEdit = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("بسته تمام شده است").assertIsDisplayed()
    }

    @Test
    fun wizardWalksFromOperatorToReviewAndSaves() {
        var saved: PlanDraft? = null
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                PlanWizardContent(
                    draft = draft.copy(operatorId = "irancell"),
                    presets = emptyList(),
                    onDraftChange = {},
                    onSave = { saved = it },
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("ادامه").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("ادامه").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("مرور و ذخیره").assertIsDisplayed()
        compose.onNodeWithText("ذخیره بسته").performClick()
        compose.waitForIdle()
        assertTrue(saved != null && saved!!.volumeBytes == 20_000_000_000L)
    }
}
