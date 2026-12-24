package com.netnegahban.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.netnegahban.app.core.data.AppSettings

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/** Unicode bidi isolation so Latin identifiers inside Persian text keep their order. */
object Bidi {
    private const val LRI = "\u2066"
    private const val PDI = "\u2069"

    fun wrapLtr(value: String): String = LRI + value + PDI

    fun wrapLtrIfNeeded(value: String, isRtl: Boolean): String =
        if (isRtl) wrapLtr(value) else value
}
