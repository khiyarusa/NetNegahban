package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.netnegahban.app.core.data.UsageDayRecord
import com.netnegahban.app.core.data.UsageHistoryCodec
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.ui.history.HistoryFilter
import com.netnegahban.app.ui.history.HistoryScreenContent
import com.netnegahban.app.ui.history.HistoryTestItem
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class HistoryTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun usageCodecRoundTripAndMigration() {
        val rec = UsageDayRecord(20_000L, 1000L, 2000L, backfilled = true)
        val line = UsageHistoryCodec.encode(rec)
        assertEquals(rec, UsageHistoryCodec.decode(line))
        assertNull(UsageHistoryCodec.decode("garbage"))
        assertNull(UsageHistoryCodec.decode("NNUSAGE1|a|b"))
        assertEquals(listOf(rec), UsageHistoryCodec.decodeAll("junk\n$line"))
    }

    @Test
    fun rustSeriesBucketsAndDownsample() {
        val out = CoreFacade.aggregateSeriesBuckets(listOf(1, 2, 3, 4, 5, 6, 7, 8), 7)
        assertEquals(listOf(28L, 8L), out)
        assertEquals(1, CoreFacade.downsampleSeries(out, 1).size)
        assertEquals(20.0, CoreFacade.seriesTrendPercent(10.0, 12.0)!!, 1e-9)
    }

    @Test
    fun emptyStateTeachesNextStep() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                HistoryScreenContent(
                    items = emptyList(),
                    usageSeries = emptyList(),
                    retentionMonths = 12,
                    filter = HistoryFilter.ALL,
                    onBack = {},
                    onFilter = {},
                    onRetentionChange = {},
                    onGoSpeed = {},
                )
            }
        }
        compose.onNodeWithText("هنوز چیزی ثبت نشده").assertIsDisplayed()
        compose.onNodeWithText("رفتن به تست سرعت").assertIsDisplayed()
    }

    @Test
    fun seededListAndChartRender() {
        val items = listOf(
            HistoryTestItem("1", "speed", "Frankfurt", 25_000_000, 12, 1_700_000_000_000, "HIGH"),
            HistoryTestItem("2", "speed", "Tehran", 15_000_000, 10, 1_690_000_000_000, "MEDIUM"),
        )
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                HistoryScreenContent(
                    items = items,
                    usageSeries = listOf(1000, 2000, 3000),
                    retentionMonths = 12,
                    filter = HistoryFilter.ALL,
                    onBack = {},
                    onFilter = {},
                    onRetentionChange = {},
                    onGoSpeed = {},
                )
            }
        }
        compose.onNodeWithText("Frankfurt").assertIsDisplayed()
        compose.onNodeWithText("نمودار مصرف روزانه").assertIsDisplayed()
    }
}
