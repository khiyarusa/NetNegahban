package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnGhostButton
import com.netnegahban.app.ui.components.NnLoadingButton
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@Composable
private fun ComponentGallery(language: AppLanguage) {
    val fa = language == AppLanguage.PERSIAN
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NnCard(Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(if (fa) "حالت‌های دکمه و کارت" else "Button and card states", style = MaterialTheme.typography.titleLarge)
                NnPrimaryButton(text = if (fa) "دکمه اصلی" else "Primary button", onClick = {})
                NnSecondaryButton(text = if (fa) "دکمه دوم" else "Secondary button", onClick = {})
                NnGhostButton(text = if (fa) "دکمه ساده" else "Ghost button", onClick = {})
                NnLoadingButton(text = if (fa) "در حال ذخیره…" else "Saving…", loading = true, onClick = {})
                NnPrimaryButton(text = if (fa) "غیرفعال" else "Disabled", onClick = {}, enabled = false)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NnChip(text = if (fa) "انتخاب‌شده" else "Selected", selected = true, onClick = {})
                    NnChip(text = if (fa) "معمولی" else "Normal", selected = false, onClick = {})
                }
                Text(
                    if (fa) "هر دکمه بازخورد فشردن، حالت غیرفعال و بارگذاری دارد؛ با حرکت کمتر همه فوری می‌شوند."
                    else "Every button has press feedback, disabled and loading states; reduced motion makes them instant.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentStateScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, fontScale: Float = 1f) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(d.density, fontScale),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        ComponentGallery(AppLanguage.PERSIAN)
                    }
                }
            }
        }
        compose.waitForIdle()
        val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    @Test fun light() = shot("stage26_components_fa_light", false)
    @Test fun dark() = shot("stage26_components_fa_dark", true)
    @Test fun font133() = shot("stage26_components_fa_font133", false, 1.3f)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentStateScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        ComponentGallery(AppLanguage.ENGLISH)
                    }
                }
            }
        }
        compose.waitForIdle()
        val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    @Test fun light() = shot("stage26_components_en_light", false)
    @Test fun dark() = shot("stage26_components_en_dark", true)
}
