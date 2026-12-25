package com.netnegahban.app.ui.help

import android.content.Context
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLanguage
import org.json.JSONObject

data class HelpCategory(val id: String, val title: String)

data class HelpArticle(
    val id: String,
    val categoryId: String,
    val title: String,
    val summary: String,
    val body: List<String>,
    val related: List<String>,
)

data class HelpContent(
    val language: String,
    val categories: List<HelpCategory>,
    val articles: List<HelpArticle>,
) {
    fun categoryTitle(id: String): String = categories.firstOrNull { it.id == id }?.title ?: ""
}

/** Offline bundled help content (stage 33); no network, fa primary with complete en/ru. */
object HelpRepository {
    private val cache = mutableMapOf<String, HelpContent>()

    fun resolveLanguage(language: AppLanguage, systemLanguage: String): String = when (language) {
        AppLanguage.PERSIAN -> "fa"
        AppLanguage.ENGLISH -> "en"
        AppLanguage.RUSSIAN -> "ru"
        AppLanguage.SYSTEM -> when {
            systemLanguage.startsWith("en") -> "en"
            systemLanguage.startsWith("ru") -> "ru"
            else -> "fa"
        }
    }

    fun load(context: Context, language: String): HelpContent {
        cache[language]?.let { return it }
        val resId = when (language) {
            "en" -> R.raw.help_en
            "ru" -> R.raw.help_ru
            else -> R.raw.help_fa
        }
        val text = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val categoriesJson = root.optJSONArray("categories") ?: org.json.JSONArray()
        val categories = (0 until categoriesJson.length()).map { i ->
            val obj = categoriesJson.getJSONObject(i)
            HelpCategory(obj.getString("id"), obj.getString("title"))
        }
        val articlesJson = root.optJSONArray("articles") ?: org.json.JSONArray()
        val articles = (0 until articlesJson.length()).map { i ->
            val obj = articlesJson.getJSONObject(i)
            val bodyJson = obj.optJSONArray("body") ?: org.json.JSONArray()
            val relatedJson = obj.optJSONArray("related") ?: org.json.JSONArray()
            HelpArticle(
                id = obj.getString("id"),
                categoryId = obj.getString("categoryId"),
                title = obj.getString("title"),
                summary = obj.getString("summary"),
                body = (0 until bodyJson.length()).map { bodyJson.getString(it) },
                related = (0 until relatedJson.length()).map { relatedJson.getString(it) },
            )
        }
        val content = HelpContent(root.optString("language", language), categories, articles)
        cache[language] = content
        return content
    }

    /** Forgiving Persian/Arabic search normalization (ي/ك variants, ZWNJ, diacritics). */
    fun normalize(text: String): String {
        val cleaned = StringBuilder(text.length)
        for (ch in text.lowercase()) {
            when {
                ch == 'ي' -> cleaned.append('ی')
                ch == 'ك' -> cleaned.append('ک')
                ch == 'ۀ' || ch == 'ة' -> cleaned.append('ه')
                ch.code == 0x200C -> cleaned.append(' ')
                ch.code in 0x200B..0x200F || ch.code == 0xFEFF -> Unit
                else -> cleaned.append(ch)
            }
        }
        val noDiacritics = cleaned.toString().replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        return noDiacritics.replace(Regex("\\s+"), " ").trim()
    }

    fun search(content: HelpContent, query: String): List<HelpArticle> {
        val tokens = normalize(query).split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        return content.articles.filter { article ->
            val haystack = normalize(
                buildString {
                    append(article.title).append(' ')
                    append(article.summary).append(' ')
                    append(article.body.joinToString(" ")).append(' ')
                    append(content.categoryTitle(article.categoryId))
                },
            )
            tokens.all { haystack.contains(it) }
        }
    }

    fun find(content: HelpContent, id: String): HelpArticle? =
        content.articles.firstOrNull { it.id == id }
}
