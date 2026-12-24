package com.netnegahban.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.AppSettings
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import com.netnegahban.app.widget.WidgetRenderer
import com.netnegahban.app.widget.WidgetSnapshot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale

private fun configured(base: Context, tag: String, dark: Boolean, fontScale: Float = 1f): Context {
    val config = Configuration(base.resources.configuration).apply {
        setLocale(Locale(tag))
        setLayoutDirection(Locale(tag))
        fontScale = fontScale
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
    }
    return base.createConfigurationContext(config)
}

private fun saveWidgetShot(
    context: Context,
    remoteViews: android.widget.RemoteViews,
    widthDp: Int,
    heightDp: Int,
    dark: Boolean,
    name: String,
) {
    val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    val w = (widthDp * density).toInt()
    val h = (heightDp * density).toInt()
    val parent = FrameLayout(context)
    val view: View = remoteViews.apply(context, parent)
    val widthSpec = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY)
    val heightSpec = View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
    view.measure(widthSpec, heightSpec)
    view.layout(0, 0, w, h)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(if (dark) 0xFF0B1220.toInt() else 0xFFEEF2F7.toInt())
    view.draw(canvas)
    val dir = File(System.getProperty("nn.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}

private fun localizedSnapshot(
    context: Context,
    language: AppLanguage,
    stale: Boolean,
): WidgetSnapshot {
    val numerals = if (language == AppLanguage.PERSIAN) NumeralStyle.PERSIAN else NumeralStyle.LATIN
    val formatter = Formatters(language, numerals)
    val days = context.getString(R.string.widget_days_left, formatter.digits("12"))
    val predicted = context.getString(
        R.string.widget_predicted,
        formatter.jalali(JalaliParts(1404, 1, 12)),
    )
    val age = context.getString(R.string.widget_updated_minutes, formatter.digits("5"))
    val updated = if (stale) context.getString(R.string.widget_updated_stale, age) else age
    val status = listOf(
        if (language == AppLanguage.PERSIAN) "اپراتور نمونه" else "Example Mobile",
        context.getString(R.string.connection_rat_4g),
        context.getString(R.string.connection_quality_good),
    ).joinToString(" · ")
    return WidgetSnapshot(
        hasPlan = true,
        remaining = formatter.bytes(2_400_000_000L),
        days = days,
        predicted = predicted,
        planMeta = context.getString(R.string.widget_plan_meta, days, predicted),
        remainingFraction = 0.62f,
        status = status,
        updatedLabel = updated,
        stale = stale,
        ageMinutes = 5,
    )
}

private fun languageFor(tag: String): AppLanguage = if (tag == "fa") AppLanguage.PERSIAN else AppLanguage.ENGLISH

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetScreenshots {
    private val base: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun planWidgetsFaEnLightDarkAndLargeFont() {
        for (tag in listOf("fa", "en")) {
            for (dark in listOf(false, true)) {
                val context = configured(base, tag, dark)
                val snapshot = localizedSnapshot(context, languageFor(tag), stale = dark && tag == "fa")
                val tone = if (dark) "dark" else "light"
                saveWidgetShot(
                    context,
                    WidgetRenderer.plan(context, snapshot, small = false),
                    320, 120, dark, "stage22_widget_plan_${tag}_${tone}",
                )
                saveWidgetShot(
                    context,
                    WidgetRenderer.plan(context, snapshot, small = true),
                    160, 130, dark, "stage22_widget_plan_small_${tag}_${tone}",
                )
            }
        }
    }

    @Test
    fun widgetsLargeFont130Percent() {
        for (tag in listOf("fa", "en")) {
            val context = configured(base, tag, dark = false, fontScale = 1.3f)
            val snapshot = localizedSnapshot(context, languageFor(tag), stale = false)
            saveWidgetShot(
                context,
                WidgetRenderer.plan(context, snapshot, small = false),
                320, 130, false, "stage22_widget_plan_${tag}_light_font133",
            )
        }
    }

    @Test
    fun statusAndQuickWidgets() {
        for (tag in listOf("fa", "en")) {
            for (dark in listOf(false, true)) {
                val context = configured(base, tag, dark)
                val snapshot = localizedSnapshot(context, languageFor(tag), stale = false)
                val tone = if (dark) "dark" else "light"
                saveWidgetShot(
                    context,
                    WidgetRenderer.status(context, snapshot),
                    220, 120, dark, "stage22_widget_status_${tag}_${tone}",
                )
                saveWidgetShot(
                    context,
                    WidgetRenderer.quick(context),
                    150, 120, dark, "stage22_widget_quick_${tag}_${tone}",
                )
            }
        }
    }

    @Test
    fun noPlanStateInvitesSetupWithoutFakeRing() {
        val context = configured(base, "fa", dark = false)
        val snapshot = WidgetSnapshot(
            hasPlan = false,
            remaining = context.getString(R.string.widget_setup),
            days = "",
            predicted = "",
            planMeta = "",
            remainingFraction = 0f,
            status = context.getString(R.string.connection_transport_wifi),
            updatedLabel = context.getString(R.string.widget_updated_now),
            stale = false,
            ageMinutes = 0,
        )
        saveWidgetShot(
            context,
            WidgetRenderer.plan(context, snapshot, small = false),
            320, 120, false, "stage22_widget_plan_fa_noplan_light",
        )
    }
}

@Composable
private fun TilePreview(label: String, subtitle: String, active: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (active) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TileScreenshotsFa {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, offline: Boolean) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppSettings provides AppSettings(AppLanguage.PERSIAN, NumeralStyle.PERSIAN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    TilePreview(
                        label = stringResource(R.string.tile_label),
                        subtitle = if (offline) {
                            stringResource(R.string.tile_offline)
                        } else {
                            stringResource(R.string.tile_remaining, "۲ گیگابایت")
                        },
                        active = !offline,
                    )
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

    @Test fun remainingLight() = shot("stage22_tile_fa_remaining_light", false, false)
    @Test fun offlineDark() = shot("stage22_tile_fa_offline_dark", true, true)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TileScreenshotsEn {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, dark: Boolean, offline: Boolean) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppSettings provides AppSettings(AppLanguage.ENGLISH, NumeralStyle.LATIN),
            ) {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    TilePreview(
                        label = stringResource(R.string.tile_label),
                        subtitle = if (offline) {
                            stringResource(R.string.tile_offline)
                        } else {
                            stringResource(R.string.tile_remaining, "2 GB")
                        },
                        active = !offline,
                    )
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

    @Test fun remainingLight() = shot("stage22_tile_en_remaining_light", false, false)
    @Test fun offlineDark() = shot("stage22_tile_en_offline_dark", true, true)
}
