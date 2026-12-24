package com.netnegahban.app.ui.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Locale

/**
 * Locale selection: follows the system by default; an in-app override is persisted in
 * DataStore and applied at the Activity context level (attachBaseContext) so RTL/LTR and
 * resources switch together without process restart.
 */
object LocaleManager {
    fun resolve(language: AppLanguage): Locale? = when (language) {
        AppLanguage.SYSTEM -> null
        AppLanguage.PERSIAN -> Locale.forLanguageTag("fa-IR")
        AppLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
        AppLanguage.RUSSIAN -> Locale.forLanguageTag("ru-RU")
    }

    private fun readPersistedLanguage(base: Context): AppLanguage {
        // Tiny preferences read before first frame; needed to localize resources correctly.
        return runCatching {
            val name = runBlocking(Dispatchers.IO) {
                SettingsRepository(base.applicationContext).currentLanguageBlocking()
            }
            AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.SYSTEM
        }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun wrap(base: Context): Context {
        val language = readPersistedLanguage(base)
        val locale = resolve(language) ?: return base
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
