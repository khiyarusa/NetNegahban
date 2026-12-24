package com.netnegahban.app.ui.i18n

import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.NumeralStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Single display-formatting module. Stored/FFI values are always ASCII; Persian digits and
 * translated unit words are applied only here at the UI edge.
 */
class Formatters(
    private val language: AppLanguage,
    private val numerals: NumeralStyle,
) {
    private val persianDigits = numerals == NumeralStyle.PERSIAN
    private val rtl = language == AppLanguage.PERSIAN || language == AppLanguage.SYSTEM

    fun digits(input: String): String {
        if (!persianDigits) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> ('۰'.code + (ch - '0')).toChar()
                    '.' -> '٫'
                    ',' -> '٬'
                    else -> ch
                },
            )
        }
        return sb.toString()
    }

    fun number(value: Double, maxDecimals: Int = 1): String {
        val factor = when (maxDecimals) {
            0 -> 1.0
            1 -> 10.0
            2 -> 100.0
            else -> 1000.0
        }
        val rounded = (value * factor).roundToLong() / factor
        val formatted = if (abs(rounded - rounded.roundToLong()) < 1e-9) {
            rounded.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.${maxDecimals}f", rounded).trimEnd('0').trimEnd('.')
        }
        return digits(formatted)
    }

    fun bytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0)
        if (safe < 1_000) return "${digits(safe.toString())} ${unit("B", "بایت", "Б")}"
        val kb = safe / 1_000.0
        if (kb < 1_000.0) return "${number(kb, 2)} ${unit("KB", "کیلوبایت", "КБ")}"
        val mb = kb / 1_000.0
        if (mb < 1_000.0) return "${number(mb, 2)} ${unit("MB", "مگابایت", "МБ")}"
        val gb = mb / 1_000.0
        return "${number(gb, 2)} ${unit("GB", "گیگابایت", "ГБ")}"
    }

    fun bitrate(bps: Long): String {
        val safe = bps.coerceAtLeast(0).toDouble()
        return if (safe >= 1_000_000.0) {
            "${number(safe / 1_000_000.0)} ${unit("Mbps", "مگابیت", "Мбит/с")}"
        } else {
            "${number(safe / 1_000.0, 0)} ${unit("Kbps", "کیلوبیت", "Кбит/с")}"
        }
    }

    fun latency(ms: Double): String = "${number(ms.coerceAtLeast(0.0))} ${unit("ms", "میلی‌ثانیه", "мс")}"

    fun percent(fraction: Double): String = "${number(fraction.coerceAtLeast(0.0) * 100.0, 0)}٪"

    fun relativeTime(daysAgo: Int): String = when {
        daysAgo <= 0 -> unit("Today", "امروز", "Сегодня")
        daysAgo == 1 -> unit("Yesterday", "دیروز", "Вчера")
        daysAgo < 7 -> when (language) {
            AppLanguage.PERSIAN, AppLanguage.SYSTEM -> "${digits(daysAgo.toString())} روز پیش"
            AppLanguage.ENGLISH -> "$daysAgo days ago"
            AppLanguage.RUSSIAN -> "$daysAgo дн. назад"
        }
        else -> when (language) {
            AppLanguage.PERSIAN, AppLanguage.SYSTEM -> "${digits((daysAgo / 7).toString())} هفته پیش"
            AppLanguage.ENGLISH -> "${daysAgo / 7} weeks ago"
            AppLanguage.RUSSIAN -> "${daysAgo / 7} нед. назад"
        }
    }

    fun jalali(parts: JalaliParts): String {
        val months = when (language) {
            AppLanguage.PERSIAN, AppLanguage.SYSTEM -> JalaliParts.FA_MONTHS
            AppLanguage.ENGLISH -> JalaliParts.EN_MONTHS
            AppLanguage.RUSSIAN -> JalaliParts.RU_MONTHS
        }
        val month = months[(parts.month - 1).coerceIn(0, 11)]
        val day = digits(parts.day.toString())
        val year = digits(parts.year.toString())
        return when (language) {
            AppLanguage.PERSIAN, AppLanguage.SYSTEM -> "$day $month $year"
            AppLanguage.ENGLISH -> "$day $month $year"
            AppLanguage.RUSSIAN -> "$day $month $year"
        }
    }

    fun isRtl(): Boolean = rtl

    fun isolate(value: String): String = Bidi.wrapLtrIfNeeded(value, rtl)

    private fun unit(en: String, fa: String, ru: String): String = when (language) {
        AppLanguage.PERSIAN, AppLanguage.SYSTEM -> fa
        AppLanguage.ENGLISH -> en
        AppLanguage.RUSSIAN -> ru
    }
}

/** Jalali date parts from the Rust core (conversion lands in stage 11). */
data class JalaliParts(val year: Int, val month: Int, val day: Int) {
    companion object {
        val FA_MONTHS = listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
        )
        val EN_MONTHS = listOf(
            "Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
            "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand",
        )
        val RU_MONTHS = listOf(
            "Фарвардин", "Ордибехешт", "Хордад", "Тир", "Мордад", "Шахривар",
            "Мехр", "Абан", "Азар", "Дей", "Бахман", "Эсфанд",
        )
    }
}
