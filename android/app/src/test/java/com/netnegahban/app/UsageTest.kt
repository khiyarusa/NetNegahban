package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.netnegahban.app.core.model.RankedAppData
import com.netnegahban.app.core.model.UsageSummaryData
import com.netnegahban.app.core.platform.UsageRawSnapshot
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.ui.usage.UsageScreenContent
import com.netnegahban.app.ui.usage.UsageUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class UsageTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun deniedStateExplainsWhyAndOffersSettings() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                UsageScreenContent(
                    state = UsageUiState.Denied(),
                    onBack = {},
                    onRetry = {},
                    onOpenSettings = {},
                )
            }
        }
        compose.onNodeWithText("برای دیدن مصرف هر برنامه اجازه لازم است").assertIsDisplayed()
        compose.onNodeWithText("باز کردن تنظیمات دسترسی").assertIsDisplayed()
    }

    @Test
    fun contentShowsTotalAppsAndReconciliation() {
        val summary = UsageSummaryData(
            appsTotalBytes = 900_000_000,
            deviceTotalBytes = 1_000_000_000,
            reconciliationDiffBytes = 100_000_000,
            ranked = listOf(
                RankedAppData("com.example.video", 700_000_000, 0, 700_000_000, 7000, 1, true),
                RankedAppData("com.example.chat", 200_000_000, 0, 200_000_000, 2000, 2, false),
            ),
        )
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                UsageScreenContent(
                    state = UsageUiState.Content(
                        summary,
                        UsageRawSnapshot(true, 600_000_000, 400_000_000, emptyList(), 30),
                    ),
                    onBack = {},
                    onRetry = {},
                    onOpenSettings = {},
                    appLabel = { if (it.endsWith("video")) "برنامه ویدیو" else "پیام‌رسان" },
                )
            }
        }
        compose.onNodeWithText("مصرف کل این دستگاه").assertIsDisplayed()
        compose.onNodeWithText("برنامه ویدیو").assertIsDisplayed()
        compose.onNodeWithText("مصرف زیاد").assertIsDisplayed()
        compose.onNodeWithText("تخمین دستگاه", substring = true).assertIsDisplayed()
    }
}
