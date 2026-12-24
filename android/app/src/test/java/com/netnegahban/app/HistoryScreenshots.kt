package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.history.HistoryFilter
import com.netnegahban.app.ui.history.HistoryScreenContent
import com.netnegahban.app.ui.history.HistoryTestItem
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun historyShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

private val seededHistoryItems = listOf(
    HistoryTestItem("1", "speed", "Frankfurt", 25_500_000, 12, 1_700_000_000_000, "HIGH"),
    HistoryTestItem("2", "speed", "Tehran", 18_200_000, 10, 1_690_000_000_000, "MEDIUM"),
)
private val seededUsage = listOf(2_000_000_000, 3_000_000_000, 2_500_000_000, 4_200_000_000, 1_800_000_000, 3_600_000_000)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, items: List<HistoryTestItem>, usage: List<Long>) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    HistoryScreenContent(items, usage, 12, HistoryFilter.ALL, { }, { _ -> }, { _ -> }, { })
                }
            }
        }
        historyShot(compose, name)
    }

    @Test fun seededLight() = shot("stage13_history_fa_light", false, seededHistoryItems, seededUsage)
    @Test fun seededDark() = shot("stage13_history_fa_dark", true, seededHistoryItems, seededUsage)
    @Test fun emptyLight() = shot("stage13_history_fa_empty_light", false, emptyList(), emptyList())
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, items: List<HistoryTestItem>, usage: List<Long>) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    HistoryScreenContent(items, usage, 12, HistoryFilter.ALL, { }, { _ -> }, { _ -> }, { })
                }
            }
        }
        historyShot(compose, name)
    }

    @Test fun seededLight() = shot("stage13_history_en_light", false, seededHistoryItems, seededUsage)
    @Test fun emptyDark() = shot("stage13_history_en_empty_dark", true, emptyList(), emptyList())
}
