package com.example.nextgoal

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemePreferences {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_DARK_THEME_ENABLED = "dark_theme_enabled"

    private fun resolveNightMode(enabled: Boolean): Int {
        return if (enabled) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
    }

    fun isDarkThemeEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME_ENABLED, true)
    }

    fun setDarkThemeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME_ENABLED, enabled)
            .apply()
    }

    fun applySavedTheme(context: Context) {
        val isDarkThemeEnabled = isDarkThemeEnabled(context)
        val resolvedMode = resolveNightMode(isDarkThemeEnabled)

        if (AppCompatDelegate.getDefaultNightMode() != resolvedMode) {
            AppCompatDelegate.setDefaultNightMode(resolvedMode)
        }
    }

    fun updateTheme(context: Context, enableDarkTheme: Boolean) {
        setDarkThemeEnabled(context, enableDarkTheme)
        val resolvedMode = resolveNightMode(enableDarkTheme)

        if (AppCompatDelegate.getDefaultNightMode() != resolvedMode) {
            AppCompatDelegate.setDefaultNightMode(resolvedMode)
        }
    }
}
