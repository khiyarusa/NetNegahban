package com.netnegahban.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import android.provider.Settings

internal val LightColors = lightColorScheme(
    primary = Teal600,
    onPrimary = LightSurface,
    primaryContainer = Teal100,
    onPrimaryContainer = Teal900,
    secondary = Amber600,
    onSecondary = LightSurface,
    secondaryContainer = Amber100,
    onSecondaryContainer = Amber900,
    tertiary = Indigo600,
    onTertiary = LightSurface,
    tertiaryContainer = Indigo100,
    onTertiaryContainer = Indigo900,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = Rose600,
    onError = LightSurface,
    errorContainer = Rose100,
    onErrorContainer = Rose950,
)

internal val DarkColors = darkColorScheme(
    primary = Teal400,
    onPrimary = Teal900,
    primaryContainer = Teal900,
    onPrimaryContainer = Teal100,
    secondary = Amber500,
    onSecondary = Amber900,
    secondaryContainer = Amber900,
    onSecondaryContainer = Amber100,
    tertiary = Indigo400,
    onTertiary = Indigo900,
    tertiaryContainer = Indigo900,
    onTertiaryContainer = Indigo100,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = Rose400,
    onError = DarkBackground,
    errorContainer = Rose900,
    onErrorContainer = Rose100,
)

val LocalMotionEnabled = staticCompositionLocalOf { true }
val LocalWeakPhoneMode = staticCompositionLocalOf { false }

@Composable
fun systemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }.getOrDefault(true)
    }
}

@Composable
fun NetNegahbanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    motionEnabled: Boolean = systemAnimationsEnabled(),
    weakPhoneMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NnTypography,
        content = {
            CompositionLocalProvider(
                LocalMotionEnabled provides motionEnabled,
                LocalWeakPhoneMode provides weakPhoneMode,
                content = content,
            )
        },
    )
}
