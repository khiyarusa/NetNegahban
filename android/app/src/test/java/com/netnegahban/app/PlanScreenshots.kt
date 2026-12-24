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
import com.netnegahban.app.core.model.PlanDraft
import com.netnegahban.app.core.model.PlanStatusData
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.plan.PlanRingContent
import com.netnegahban.app.ui.plan.PlanWizardContent
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun savePlanShot(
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

private val planDraft = PlanDraft(
    operatorId = "irancell",
    volumeBytes = 20_000_000_000,
    usedBytes = 5_000_000_000,
    periodDays = 30,
    elapsedDays = 10,
)
private val planStatus = PlanStatusData(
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) { content() }
            }
        }
        savePlanShot(compose, name)
    }

    @Test fun ringLight() = shot("stage11_plan_fa_ring_light", false) {
        PlanRingContent(draft = planDraft, status = planStatus, onEdit = {}, onBack = {})
    }
    @Test fun ringDark() = shot("stage11_plan_fa_ring_dark", true) {
        PlanRingContent(draft = planDraft, status = planStatus, onEdit = {}, onBack = {})
    }
    @Test fun wizardOperatorLight() = shot("stage11_plan_fa_wizard_operator_light", false) {
        PlanWizardContent(draft = planDraft, presets = emptyList(), onDraftChange = {}, onSave = {}, onBack = {})
    }
    @Test fun wizardReviewLight() = shot("stage11_plan_fa_wizard_review_light", false) {
        PlanWizardContent(draft = planDraft, presets = emptyList(), onDraftChange = {}, onSave = {}, onBack = {}, initialStep = 2)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalDensity provides Density(density.density, 1f),
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) { content() }
            }
        }
        savePlanShot(compose, name)
    }

    @Test fun ringLight() = shot("stage11_plan_en_ring_light", false) {
        PlanRingContent(draft = planDraft, status = planStatus, onEdit = {}, onBack = {})
    }
    @Test fun ringDark() = shot("stage11_plan_en_ring_dark", true) {
        PlanRingContent(draft = planDraft, status = planStatus, onEdit = {}, onBack = {})
    }
    @Test fun wizardReviewLight() = shot("stage11_plan_en_wizard_review_light", false) {
        PlanWizardContent(draft = planDraft, presets = emptyList(), onDraftChange = {}, onSave = {}, onBack = {}, initialStep = 2)
    }
}
