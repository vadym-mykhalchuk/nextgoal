package com.example.appmobile

import android.content.Context

object NotificationPreferences {
    private const val PREFS_NAME = "notification_prefs"
    private const val KEY_DAILY_REMINDERS_ENABLED = "daily_reminders_enabled"

    fun isDailyRemindersEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DAILY_REMINDERS_ENABLED, false)
    }

    fun setDailyRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DAILY_REMINDERS_ENABLED, enabled)
            .apply()
    }
}
