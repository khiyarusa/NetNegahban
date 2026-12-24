package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    PERSIAN("fa"),
    ENGLISH("en"),
    RUSSIAN("ru"),
}

enum class NumeralStyle {
    LATIN,
    PERSIAN,
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val numerals: NumeralStyle = NumeralStyle.LATIN,
)

private val Context.settingsDataStore by preferencesDataStore(name = "netnegahban_settings")

object SettingsKeys {
    val LANGUAGE = stringPreferencesKey("language")
    val NUMERALS = stringPreferencesKey("numerals")
}

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { prefs ->
            val lang = AppLanguage.entries.firstOrNull { it.name == prefs[SettingsKeys.LANGUAGE] }
                ?: AppLanguage.SYSTEM
            val numerals = NumeralStyle.entries.firstOrNull { it.name == prefs[SettingsKeys.NUMERALS] }
                ?: NumeralStyle.LATIN
            AppSettings(language = lang, numerals = numerals)
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[SettingsKeys.LANGUAGE] = language.name }
    }

    suspend fun setNumerals(style: NumeralStyle) {
        context.settingsDataStore.edit { it[SettingsKeys.NUMERALS] = style.name }
    }

    suspend fun currentLanguageBlocking(): String = context.settingsDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .first()[SettingsKeys.LANGUAGE] ?: AppLanguage.SYSTEM.name
}
