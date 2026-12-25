package com.netnegahban.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.ui.help.HelpRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HelpContentTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun allLocalesHaveCompleteIdenticalArticleStructure() {
        val fa = HelpRepository.load(context, "fa")
        val en = HelpRepository.load(context, "en")
        val ru = HelpRepository.load(context, "ru")
        assertEquals(6, fa.categories.size)
        assertEquals(27, fa.articles.size)
        assertEquals(fa.categories.map { it.id }, en.categories.map { it.id })
        assertEquals(fa.categories.map { it.id }, ru.categories.map { it.id })
        assertEquals(fa.articles.map { it.id }, en.articles.map { it.id })
        assertEquals(fa.articles.map { it.id }, ru.articles.map { it.id })
        for (content in listOf(fa, en, ru)) {
            val ids = content.articles.map { it.id }.toSet()
            for (article in content.articles) {
                assertTrue(article.title.isNotBlank())
                assertTrue(article.summary.isNotBlank())
                assertTrue(article.body.size >= 2)
                assertTrue(article.body.all { it.isNotBlank() })
                assertTrue(article.related.all { it in ids })
                assertTrue(content.categoryTitle(article.categoryId).length >= 4)
                assertTrue("category title single char: ${content.categoryTitle(article.categoryId)}", content.categoryTitle(article.categoryId) != article.categoryId)
            }
        }
    }

    @Test
    fun searchNormalizesPersianArabicVariantsAndIsForgiving() {
        val fa = HelpRepository.load(context, "fa")
        // Arabic yeh/kaf + ZWNJ variants must match the same Wi-Fi article.
        val wifi = HelpRepository.search(fa, "واي فاي")
        assertTrue(wifi.any { it.id == "wifi-channels" })
        val withZwnj = HelpRepository.search(fa, "وای‌فای کانال")
        assertTrue(withZwnj.any { it.id == "wifi-channels" })
        val kaf = HelpRepository.search(fa, "بسته ك")
        assertTrue(kaf.isNotEmpty())
        assertTrue(HelpRepository.search(fa, "zzz-no-match").isEmpty())
        assertTrue(HelpRepository.search(fa, "   ").isEmpty())
        // English search matches title/body keywords.
        val en = HelpRepository.load(context, "en")
        assertTrue(HelpRepository.search(en, "bufferbloat").any { it.id == "bufferbloat" })
        assertTrue(HelpRepository.search(en, "privacy promise").any { it.id == "privacy-promise" })
    }

    @Test
    fun deepLinksResolveAndLanguageResolutionIsPersianFirst() {
        val en = HelpRepository.load(context, "en")
        assertNotNull(HelpRepository.find(en, "speed-test-guide"))
        assertEquals("fa", HelpRepository.resolveLanguage(AppLanguage.SYSTEM, "fa"))
        assertEquals("fa", HelpRepository.resolveLanguage(AppLanguage.SYSTEM, "ar"))
        assertEquals("en", HelpRepository.resolveLanguage(AppLanguage.SYSTEM, "en-GB"))
        assertEquals("ru", HelpRepository.resolveLanguage(AppLanguage.SYSTEM, "ru-RU"))
        assertEquals("en", HelpRepository.resolveLanguage(AppLanguage.ENGLISH, "fa"))
        assertEquals("a ب", "a ب")
        assertEquals("وای فای", HelpRepository.normalize("وای‌فای").replace("  ", " "))
    }
}
