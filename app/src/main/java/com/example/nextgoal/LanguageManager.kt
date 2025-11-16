package com.example.nextgoal

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LanguageManager {

    private const val PREFS_NAME = "app_settings"
    private const val KEY_LANGUAGE = "language_code"
    private const val DEFAULT_LANGUAGE = "uk"

    data class LanguageOption(val code: String, val labelRes: Int)

    private val supportedLanguages = listOf(
        LanguageOption("en", R.string.settings_language_option_english),
        LanguageOption("uk", R.string.settings_language_option_ukrainian)
    )

    fun getAvailableLanguages(): List<LanguageOption> = supportedLanguages

    fun getCurrentLanguage(context: Context): String {
        val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = preferences.getString(KEY_LANGUAGE, null)
        val resolved = stored?.takeIf(::isSupported) ?: DEFAULT_LANGUAGE

        if (stored == null || stored != resolved) {
            persistLanguage(context, resolved)
        }

        return resolved
    }

    fun updateLanguage(context: Context, languageCode: String) {
        val resolvedCode = languageCode.takeIf(::isSupported) ?: DEFAULT_LANGUAGE
        persistLanguage(context, resolvedCode)
        setApplicationLocales(resolvedCode)
    }

    fun applySavedLocale(context: Context) {
        val savedLanguage = getCurrentLanguage(context)
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (currentTags != savedLanguage) {
            setApplicationLocales(savedLanguage)
        }
    }

    fun getDisplayName(context: Context, languageCode: String): String {
        val labelRes = supportedLanguages.firstOrNull { it.code == languageCode }?.labelRes
            ?: supportedLanguages.first().labelRes
        return context.getString(labelRes)
    }

    private fun persistLanguage(context: Context, languageCode: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, languageCode)
            .apply()
    }

    private fun isSupported(languageCode: String): Boolean {
        return supportedLanguages.any { it.code == languageCode }
    }

    private fun setApplicationLocales(languageCode: String) {
        val localeList = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
