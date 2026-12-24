package com.netnegahban.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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

/** Stage 28: weak-phone mode override. AUTO uses device tier detection. */
enum class WeakPhoneMode {
    AUTO,
    ON,
    OFF,
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val numerals: NumeralStyle = NumeralStyle.LATIN,
    val onboardingVersion: Int = 0,
    val onboardingStep: Int = 0,
    val coachMarksDismissed: Boolean = false,
    val reduceMotion: Boolean = false,
    val weakPhoneMode: WeakPhoneMode = WeakPhoneMode.AUTO,
)

/** Pure onboarding migration/step policy so version migration is unit-testable. */
object OnboardingPolicy {
    const val CURRENT_VERSION = 1
    const val STEP_COUNT = 3

    fun shouldShowOnboarding(storedVersion: Int): Boolean = storedVersion < CURRENT_VERSION

    fun sanitizeStep(step: Int): Int = step.coerceIn(0, STEP_COUNT - 1)

    fun isLastStep(step: Int): Boolean = sanitizeStep(step) >= STEP_COUNT - 1
}

private val Context.settingsDataStore by preferencesDataStore(name = "netnegahban_settings")

object SettingsKeys {
    val LANGUAGE = stringPreferencesKey("language")
    val NUMERALS = stringPreferencesKey("numerals")
    val ONBOARDING_VERSION = intPreferencesKey("onboarding_version")
    val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
    val COACH_MARKS_DISMISSED = booleanPreferencesKey("coach_marks_dismissed")
    val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    val WEAK_PHONE_MODE = stringPreferencesKey("weak_phone_mode")
}

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { prefs ->
            val lang = AppLanguage.entries.firstOrNull { it.name == prefs[SettingsKeys.LANGUAGE] }
                ?: AppLanguage.SYSTEM
            val numerals = NumeralStyle.entries.firstOrNull { it.name == prefs[SettingsKeys.NUMERALS] }
                ?: NumeralStyle.LATIN
            AppSettings(
                language = lang,
                numerals = numerals,
                onboardingVersion = prefs[SettingsKeys.ONBOARDING_VERSION] ?: 0,
                onboardingStep = prefs[SettingsKeys.ONBOARDING_STEP] ?: 0,
                coachMarksDismissed = prefs[SettingsKeys.COACH_MARKS_DISMISSED] ?: false,
                reduceMotion = prefs[SettingsKeys.REDUCE_MOTION] ?: false,
                weakPhoneMode = WeakPhoneMode.entries.firstOrNull { it.name == prefs[SettingsKeys.WEAK_PHONE_MODE] }
                    ?: WeakPhoneMode.AUTO,
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[SettingsKeys.LANGUAGE] = language.name }
    }

    suspend fun setNumerals(style: NumeralStyle) {
        context.settingsDataStore.edit { it[SettingsKeys.NUMERALS] = style.name }
    }

    suspend fun setOnboardingStep(step: Int) {
        context.settingsDataStore.edit { it[SettingsKeys.ONBOARDING_STEP] = step.coerceIn(0, 2) }
    }

    suspend fun completeOnboarding() {
        context.settingsDataStore.edit {
            it[SettingsKeys.ONBOARDING_VERSION] = OnboardingPolicy.CURRENT_VERSION
            it[SettingsKeys.ONBOARDING_STEP] = 0
        }
    }

    suspend fun dismissCoachMarks() {
        context.settingsDataStore.edit { it[SettingsKeys.COACH_MARKS_DISMISSED] = true }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.REDUCE_MOTION] = enabled }
    }

    suspend fun setWeakPhoneMode(mode: WeakPhoneMode) {
        context.settingsDataStore.edit { it[SettingsKeys.WEAK_PHONE_MODE] = mode.name }
    }

    suspend fun clear() {
        context.settingsDataStore.edit { it.clear() }
    }

    suspend fun currentLanguageBlocking(): String = context.settingsDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .first()[SettingsKeys.LANGUAGE] ?: AppLanguage.SYSTEM.name
}
