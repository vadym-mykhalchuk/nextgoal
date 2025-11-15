package com.example.appmobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyContributionReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED &&
            NotificationPreferences.isDailyRemindersEnabled(context)) {
            DailyContributionReminderScheduler.scheduleDailyReminders(context)
            DailyContributionReminderNotifier.updateReminderNotification(context)
        } else if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            DailyContributionReminderNotifier.cancelDisplayedReminder(context)
        }
    }
}
