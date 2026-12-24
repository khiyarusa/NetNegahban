package com.netnegahban.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.netnegahban.app.ui.theme.DarkColors
import com.netnegahban.app.ui.theme.LightColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ContrastTest {
    private fun channel(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val argb = color.toArgb()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun pairs(scheme: ColorScheme): List<Pair<String, Pair<Color, Color>>> = listOf(
        "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
        "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
        "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
        "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
        "onTertiary/tertiary" to (scheme.onTertiary to scheme.tertiary),
        "onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
        "onBackground/background" to (scheme.onBackground to scheme.background),
        "onSurface/surface" to (scheme.onSurface to scheme.surface),
        "onSurfaceVariant/surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
        "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
        "onError/error" to (scheme.onError to scheme.error),
        "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
    )

    @Test
    fun lightAndDarkTextPairsMeetAaContrast() {
        for ((schemeName, scheme) in listOf("light" to LightColors, "dark" to DarkColors)) {
            for ((name, pair) in pairs(scheme)) {
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$schemeName $name contrast ${"%.2f".format(ratio)} < 4.5", ratio >= 4.5)
            }
        }
    }
}
