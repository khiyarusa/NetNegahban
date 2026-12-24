package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.model.DnsMethodOption
import com.netnegahban.app.core.model.DnsResolverResultData
import com.netnegahban.app.core.model.ResolverInfoData
import com.netnegahban.app.ui.dns.DnsScreenContent
import com.netnegahban.app.ui.dns.DnsUiState
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val dnsCatalogue = listOf(
    ResolverInfoData("cloudflare", "resolver.cloudflare", "purpose.general", "privacy.global", "1.1.1.1:53", "udp+tcp"),
    ResolverInfoData("shecan", "resolver.shecan", "purpose.iran_sanctions", "privacy.iran_third_party", "178.22.122.100:53", "udp+tcp"),
)
private val dnsResults = listOf(
    DnsResolverResultData("cloudflare", DnsMethodOption.UDP, 24_000, 41_000, 3, 0, false, null),
    DnsResolverResultData("shecan", DnsMethodOption.TCP_FALLBACK, 115_000, 180_000, 3, 0, true, null),
)

private fun dnsShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    state: DnsUiState,
    name: String,
    dark: Boolean,
    rtl: Boolean,
    language: AppLanguage,
) {
    compose.setContent {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalAppSettings provides AppSettings(language, NumeralStyle.LATIN),
        ) {
            NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                DnsScreenContent(
                    state = state,
                    catalogue = dnsCatalogue,
                    onBack = {},
                    onToggle = {},
                    onStart = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }
    }
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DnsScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun runningLight() = dnsShot(compose, DnsUiState.Running, "stage09_dns_running_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun resultLight() = dnsShot(compose, DnsUiState.Result(dnsResults), "stage09_dns_result_fa_light", false, true, AppLanguage.PERSIAN)
    @Test fun resultDark() = dnsShot(compose, DnsUiState.Result(dnsResults), "stage09_dns_result_fa_dark", true, true, AppLanguage.PERSIAN)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DnsScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun runningLight() = dnsShot(compose, DnsUiState.Running, "stage09_dns_running_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultLight() = dnsShot(compose, DnsUiState.Result(dnsResults), "stage09_dns_result_en_light", false, false, AppLanguage.ENGLISH)
    @Test fun resultDark() = dnsShot(compose, DnsUiState.Result(dnsResults), "stage09_dns_result_en_dark", true, false, AppLanguage.ENGLISH)
}
