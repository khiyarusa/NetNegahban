package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.ui.onboarding.OnboardingScreen
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun saveOnboardingShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots")
    dir.mkdirs()
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(
        view.width.coerceAtLeast(1),
        view.height.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888,
    )
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingScreenshotsFa {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, step: Int, dark: Boolean, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    OnboardingScreen(
                        settings = AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
                        permissions = PermissionSnapshot(usageAccess = false, notifications = false, location = false),
                        initialStep = step,
                    )
                }
            }
        }
        saveOnboardingShot(compose, name)
    }

    @Test
    fun welcomeLight() = shot("stage04_onboarding_fa_welcome_light", 0, false)

    @Test
    fun welcomeDark() = shot("stage04_onboarding_fa_welcome_dark", 0, true)

    @Test
    fun languageLight() = shot("stage04_onboarding_fa_language_light", 1, false)

    @Test
    fun permissionsLight() = shot("stage04_onboarding_fa_permissions_light", 2, false)

    @Test
    fun permissionsDark() = shot("stage04_onboarding_fa_permissions_dark", 2, true)

    @Test
    fun welcomeFont133() = shot("stage04_onboarding_fa_font133", 0, false, 1.3f)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingScreenshotsEn {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, step: Int, dark: Boolean, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    OnboardingScreen(
                        settings = AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
                        permissions = PermissionSnapshot(false, false, false),
                        initialStep = step,
                    )
                }
            }
        }
        saveOnboardingShot(compose, name)
    }

    @Test
    fun welcomeLight() = shot("stage04_onboarding_en_welcome_light", 0, false)

    @Test
    fun welcomeDark() = shot("stage04_onboarding_en_welcome_dark", 0, true)

    @Test
    fun permissionsLight() = shot("stage04_onboarding_en_permissions_light", 2, false)

    @Test
    fun permissionsDark() = shot("stage04_onboarding_en_permissions_dark", 2, true)

    @Test
    fun welcomeFont133() = shot("stage04_onboarding_en_font133", 0, false, 1.3f)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingScreenshotsRu {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, step: Int, dark: Boolean, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    OnboardingScreen(
                        settings = AppSettings(AppLanguage.RUSSIAN, NumeralStyle.LATIN),
                        permissions = PermissionSnapshot(false, false, false),
                        initialStep = step,
                    )
                }
            }
        }
        saveOnboardingShot(compose, name)
    }

    @Test
    fun welcomeLight() = shot("stage04_onboarding_ru_welcome_light", 0, false)

    @Test
    fun welcomeFont133() = shot("stage04_onboarding_ru_font133", 0, false, 1.3f)

    @Test
    fun permissionsDark() = shot("stage04_onboarding_ru_permissions_dark", 2, true)
}
