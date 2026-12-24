package com.netnegahban.app.ui.i18n

import androidx.annotation.StringRes
import com.netnegahban.app.R

/** Single mapping from stable numeric CoreError codes to localized plain-language text. */
object ErrorMessages {
    @StringRes
    fun stringResForCode(code: Int): Int = when (code) {
        1000 -> R.string.speed_error_cancelled
        1001 -> R.string.speed_error_unknown
        1002 -> R.string.speed_error_no_network
        1003 -> R.string.speed_error_dns
        1004 -> R.string.speed_error_timeout
        1005 -> R.string.speed_error_server_unreachable
        1006 -> R.string.speed_error_server_refused
        1007 -> R.string.speed_error_captive
        1008 -> R.string.speed_error_permission
        1009 -> R.string.speed_error_unsupported
        1010 -> R.string.speed_error_rate_limited
        1011 -> R.string.export_error_not_bundle
        1012 -> R.string.export_error_newer
        1013 -> R.string.export_error_corrupt
        1014 -> R.string.export_error_too_large
        1099 -> R.string.speed_error_unknown
        else -> R.string.speed_error_unknown
    }

    @StringRes
    fun stringResForKey(key: String): Int = when (key) {
        "error.native_load" -> R.string.speed_error_native
        "error.no_network" -> R.string.speed_error_no_network
        "error.dns_failure" -> R.string.speed_error_dns
        "error.timeout" -> R.string.speed_error_timeout
        "error.server_unreachable" -> R.string.speed_error_server_unreachable
        "error.server_refused" -> R.string.speed_error_server_refused
        "error.captive_portal" -> R.string.speed_error_captive
        "error.permission_missing" -> R.string.speed_error_permission
        "error.unsupported" -> R.string.speed_error_unsupported
        "error.rate_limited_local" -> R.string.speed_error_rate_limited
        "error.import_not_bundle" -> R.string.export_error_not_bundle
        "error.import_newer_version" -> R.string.export_error_newer
        "error.import_corrupt" -> R.string.export_error_corrupt
        "error.import_too_large" -> R.string.export_error_too_large
        "error.cancelled" -> R.string.speed_error_cancelled
        else -> R.string.speed_error_unknown
    }
}
