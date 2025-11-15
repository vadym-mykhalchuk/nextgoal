package com.example.appmobile

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class AppMobileApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LanguageManager.applySavedLocale(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        if (NotificationPreferences.isDailyRemindersEnabled(this)) {
            DailyContributionReminderScheduler.scheduleDailyReminders(this)
        }
    }
}
