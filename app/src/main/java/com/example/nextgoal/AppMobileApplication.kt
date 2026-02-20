package com.nextgoal.app

import android.app.Application
import android.content.Context

class AppMobileApplication : Application() {
    override fun attachBaseContext(base: Context?) {
        base?.let(LanguageManager::applySavedLocale)
        super.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        ThemePreferences.applySavedTheme(this)
        AdsManager.initialize(this)
        SubscriptionManager.initialize(this)
        if (NotificationPreferences.isDailyRemindersEnabled(this)) {
            DailyContributionReminderScheduler.scheduleDailyReminders(this)
            DailyContributionReminderNotifier.updateReminderNotification(this)
        } else {
            DailyContributionReminderNotifier.cancelDisplayedReminder(this)
        }
    }
}
