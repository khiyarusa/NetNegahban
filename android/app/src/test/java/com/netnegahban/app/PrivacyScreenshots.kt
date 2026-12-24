package com.netnegahban.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.netnegahban.app.core.data.WipeBeforeAfter
import com.netnegahban.app.core.data.WipeInventory
import com.netnegahban.app.core.platform.PermissionSnapshot
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.privacy.PrivacyEgressCard
import com.netnegahban.app.ui.privacy.PrivacyPermissionsCard
import com.netnegahban.app.ui.privacy.PrivacyScreenContent
import com.netnegahban.app.ui.privacy.PrivacyStoredCard
import com.netnegahban.app.ui.privacy.PrivacyUiState
import com.netnegahban.app.ui.privacy.WipePanel
import com.netnegahban.app.ui.privacy.WipeStep
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun privacyShot(
    compose: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    name: String,
) {
    compose.waitForIdle()
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
    val view = compose.activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(dir, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
}

private val seededInventory = WipeInventory(
    tests = 5,
    usageDays = 12,
    planConfigured = true,
    outages = 3,
    diagnoses = 2,
    guardianEnabled = true,
    warningsEnabled = true,
    customLanguage = true,
)
private val clearedInventory = WipeInventory()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrivacyScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, scroll: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(d.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    val base = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                    val modifier = if (scroll) base.verticalScroll(rememberScrollState()).padding(16.dp) else base
                    Column(modifier) { content() }
                }
            }
        }
        privacyShot(compose, name)
    }

    @Test fun storedLight() = shot("stage24_privacy_fa_stored_light", false) {
        PrivacyStoredCard(seededInventory, Formatters(AppLanguage.PERSIAN, NumeralStyle.PERSIAN))
    }

    @Test fun egressLight() = shot("stage24_privacy_fa_egress_light", false) { PrivacyEgressCard() }

    @Test fun permissionsLight() = shot("stage24_privacy_fa_permissions_light", false) {
        PrivacyPermissionsCard(PermissionSnapshot(true, false, true), {}, {}, {}, {})
    }

    @Test fun wipeConfirmLight() = shot("stage24_wipe_fa_confirm_light", false) {
        WipePanel(
            PrivacyUiState(inventory = seededInventory, permissions = PermissionSnapshot(true, true, false), step = WipeStep.CONFIRM),
            Formatters(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            onOpenExport = {}, onAskWipe = {}, onCancelWipe = {}, onConfirmWipe = {}, onRetryWipe = {},
        )
    }

    @Test fun wipeDoneLight() = shot("stage24_wipe_fa_done_light", false) {
        WipePanel(
            PrivacyUiState(
                inventory = clearedInventory,
                step = WipeStep.DONE,
                beforeAfter = WipeBeforeAfter(seededInventory, clearedInventory),
            ),
            Formatters(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            onOpenExport = {}, onAskWipe = {}, onCancelWipe = {}, onConfirmWipe = {}, onRetryWipe = {},
        )
    }

    @Test fun fullScreenLight() = shot("stage24_privacy_fa_full_light", false, scroll = false) {
        PrivacyScreenContent(
            state = PrivacyUiState(inventory = seededInventory, permissions = PermissionSnapshot(true, true, false)),
            onBack = {}, onOpenExport = {}, onOpenNotifications = {}, onOpenUsage = {}, onOpenLocation = {},
            onOpenAppDetails = {}, onAskWipe = {}, onCancelWipe = {}, onConfirmWipe = {}, onRetryWipe = {},
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrivacyScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(d.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    Column(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                            .verticalScroll(rememberScrollState()).padding(16.dp),
                    ) { content() }
                }
            }
        }
        privacyShot(compose, name)
    }

    @Test fun storedDark() = shot("stage24_privacy_en_stored_dark", true) {
        PrivacyStoredCard(seededInventory, Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN))
    }

    @Test fun egressDark() = shot("stage24_privacy_en_egress_dark", true) { PrivacyEgressCard() }

    @Test fun permissionsDark() = shot("stage24_privacy_en_permissions_dark", true) {
        PrivacyPermissionsCard(PermissionSnapshot(false, true, false), {}, {}, {}, {})
    }

    @Test fun wipeConfirmDark() = shot("stage24_wipe_en_confirm_dark", true) {
        WipePanel(
            PrivacyUiState(inventory = seededInventory, permissions = PermissionSnapshot(true, false, true), step = WipeStep.CONFIRM),
            Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            onOpenExport = {}, onAskWipe = {}, onCancelWipe = {}, onConfirmWipe = {}, onRetryWipe = {},
        )
    }

    @Test fun wipeFailedDark() = shot("stage24_wipe_en_failed_dark", true) {
        WipePanel(
            PrivacyUiState(inventory = seededInventory, step = WipeStep.FAILED),
            Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            onOpenExport = {}, onAskWipe = {}, onCancelWipe = {}, onConfirmWipe = {}, onRetryWipe = {},
        )
    }
}
