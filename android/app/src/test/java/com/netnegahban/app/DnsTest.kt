package com.netnegahban.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.netnegahban.app.core.model.DnsMethodOption
import com.netnegahban.app.core.model.DnsRanking
import com.netnegahban.app.core.model.DnsResolverResultData
import com.netnegahban.app.core.model.ResolverInfoData
import com.netnegahban.app.ui.dns.DnsScreenContent
import com.netnegahban.app.ui.dns.DnsUiState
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
class DnsTest {
    @get:Rule
    val compose = createComposeRule()

    private val catalogue = listOf(
        ResolverInfoData("cloudflare", "resolver.cloudflare", "purpose.general", "privacy.global", "1.1.1.1:53", "udp+tcp"),
        ResolverInfoData("shecan", "resolver.shecan", "purpose.iran_sanctions", "privacy.iran_third_party", "178.22.122.100:53", "udp+tcp"),
    )

    private fun result(id: String, median: Long?, hijack: Boolean = false) = DnsResolverResultData(
        id, DnsMethodOption.UDP, median, median, if (median != null) 3 else 0, if (median != null) 0 else 3, hijack, null,
    )

    @Test
    fun rankingPutsHealthyFastFirstAndExcludesSuspiciousFromRecommendation() {
        val results = listOf(
            result("shecan", 5_000, hijack = true),
            result("cloudflare", 30_000),
        )
        val ranked = DnsRanking.rank(results)
        assertEquals("cloudflare", ranked.first().resolverId)
        assertEquals("cloudflare", DnsRanking.recommend(results, catalogue)?.id)
        assertNull(DnsRanking.recommend(listOf(result("shecan", 5_000, hijack = true)), catalogue))
        assertNull(DnsRanking.recommend(listOf(result("shecan", null)), catalogue))
    }

    @Test
    fun resultScreenShowsRecommendationReasonAndHijackChip() {
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                DnsScreenContent(
                    state = DnsUiState.Result(listOf(result("cloudflare", 25_000), result("shecan", 8_000, hijack = true))),
                    catalogue = catalogue,
                    onBack = {},
                    onToggle = {},
                    onStart = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }
        compose.onNodeWithText("پیشنهاد: Cloudflare 1.1.1.1").assertIsDisplayed()
        compose.onNodeWithText("چون هم سریع‌تره هم خطا نداشت.").assertIsDisplayed()
        compose.onNodeWithText("پاسخ مشکوک").assertIsDisplayed()
        compose.onNodeWithText("DNS چه کار می‌کند و چه کار نمی‌کند؟").assertIsDisplayed()
    }
}
