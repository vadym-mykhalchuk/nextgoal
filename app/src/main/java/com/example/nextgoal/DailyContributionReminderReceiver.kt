package com.nextgoal.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyContributionReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        DailyContributionReminderNotifier.updateReminderNotification(context)
    }
}
