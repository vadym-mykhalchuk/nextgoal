package com.example.appmobile

import android.app.Application

class AppMobileApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LanguageManager.applySavedLocale(this)
        ThemePreferences.applySavedTheme(this)
        if (NotificationPreferences.isDailyRemindersEnabled(this)) {
            DailyContributionReminderScheduler.scheduleDailyReminders(this)
            DailyContributionReminderNotifier.updateReminderNotification(this)
        } else {
            DailyContributionReminderNotifier.cancelDisplayedReminder(this)
        }
    }
}
