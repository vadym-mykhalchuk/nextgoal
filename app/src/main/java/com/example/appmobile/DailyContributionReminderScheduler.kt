package com.example.appmobile

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DailyContributionReminderScheduler {
    private const val REQUEST_CODE_BASE = 5000
    private val REMINDER_HOURS = listOf(12, 14, 16, 18, 20, 22)

    fun scheduleDailyReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelReminders(alarmManager, context)
        REMINDER_HOURS.forEachIndexed { index, hour ->
            val pendingIntent = createPendingIntent(context, index)
            val triggerTime = calculateTriggerTime(hour)
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                TimeUnit.DAYS.toMillis(1),
                pendingIntent
            )
        }
    }

    fun cancelDailyReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelReminders(alarmManager, context)
    }

    private fun createPendingIntent(context: Context, index: Int): PendingIntent {
        val intent = Intent(context, DailyContributionReminderReceiver::class.java)
        val requestCode = REQUEST_CODE_BASE + index
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun cancelReminders(alarmManager: AlarmManager, context: Context) {
        REMINDER_HOURS.forEachIndexed { index, _ ->
            val pendingIntent = createPendingIntent(context, index)
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun calculateTriggerTime(hour: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DATE, 1)
        }
        return calendar.timeInMillis
    }
}
