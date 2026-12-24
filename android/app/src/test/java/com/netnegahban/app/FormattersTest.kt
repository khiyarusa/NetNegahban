package com.netnegahban.app

import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.ui.i18n.Bidi
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {
    private val faLatin = Formatters(AppLanguage.PERSIAN, NumeralStyle.LATIN)
    private val faPersian = Formatters(AppLanguage.PERSIAN, NumeralStyle.PERSIAN)
    private val enLatin = Formatters(AppLanguage.ENGLISH, NumeralStyle.LATIN)
    private val ruLatin = Formatters(AppLanguage.RUSSIAN, NumeralStyle.LATIN)

    @Test
    fun bytesUseHumanUnitsInEveryLocale() {
        assertEquals("1.25 گیگابایت", faLatin.bytes(1_250_000_000L))
        assertEquals("1.25 GB", enLatin.bytes(1_250_000_000L))
        assertEquals("1,25 ГБ".replace(',', '.'), ruLatin.bytes(1_250_000_000L))
        assertEquals("500 مگابایت", faLatin.bytes(500_000_000L))
        assertEquals("1.5 کیلوبایت", faLatin.bytes(1_500L))
        assertEquals("999 بایت", faLatin.bytes(999L))
    }

    @Test
    fun persianNumeralsApplyOnlyAtDisplay() {
        assertEquals("۱٫۲۵ گیگابایت", faPersian.bytes(1_250_000_000L))
        assertEquals("۱۲۳۴۵۶۷۸۹۰", faPersian.digits("1234567890"))
        assertEquals("1234567890", faLatin.digits("1234567890"))
        assertEquals("۲۴٫۵ میلی‌ثانیه", faPersian.latency(24.5))
    }

    @Test
    fun bitrateAndPercentFormatting() {
        assertEquals("25 مگابیت", faLatin.bitrate(25_000_000L))
        assertEquals("25 Mbps", enLatin.bitrate(25_000_000L))
        assertEquals("25 Мбит/с", ruLatin.bitrate(25_000_000L))
        assertEquals("800 کیلوبیت", faLatin.bitrate(800_000L))
        assertEquals("80٪", faLatin.percent(0.8))
    }

    @Test
    fun relativeTimeAndJalaliHooks() {
        assertEquals("امروز", faLatin.relativeTime(0))
        assertEquals("دیروز", faLatin.relativeTime(1))
        assertEquals("3 روز پیش", faLatin.relativeTime(3))
        assertEquals("2 هفته پیش", faLatin.relativeTime(14))
        assertEquals("Yesterday", enLatin.relativeTime(1))
        assertEquals("Вчера", ruLatin.relativeTime(1))
        assertEquals("۱۸ آذر ۱۴۰۳", faPersian.jalali(JalaliParts(1403, 9, 18)))
        assertEquals("18 Azar 1403", enLatin.jalali(JalaliParts(1403, 9, 18)))
    }

    @Test
    fun bidiIsolationWrapsLatinAddresses() {
        val isolated = Bidi.wrapLtr("1.1.1.1")
        assertTrue(isolated.startsWith("\u2066"))
        assertTrue(isolated.endsWith("\u2069"))
        val mixed = "سرور ${faLatin.isolate("1.1.1.1")} در تهران"
        assertTrue(mixed.contains("\u20661.1.1.1\u2069"))
        assertEquals("1.1.1.1", Bidi.wrapLtrIfNeeded("1.1.1.1", isRtl = false))
    }
}
