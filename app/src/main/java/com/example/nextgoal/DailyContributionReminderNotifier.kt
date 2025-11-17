package com.example.nextgoal

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.nextgoal.storage.GoalStorage
import com.example.nextgoal.tracking.UserActivityTracker
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DailyContributionReminderNotifier {
    const val REMINDER_CHANNEL_ID = "daily_contribution_reminders"
    private const val NOTIFICATION_ID = 7001
    private const val TEST_NOTIFICATION_ID = 7002

    fun updateReminderNotification(context: Context) {
        if (!NotificationPreferences.isDailyRemindersEnabled(context)) {
            cancelDisplayedReminder(context)
            return
        }

        if (!shouldShowReminder(context)) {
            cancelDisplayedReminder(context)
            return
        }

        if (!hasNotificationPermission(context)) {
            return
        }

        createChannel(context)
        val notification = buildNotification(context)
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancelDisplayedReminder(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun showTestNotification(context: Context) {
        if (!hasNotificationPermission(context)) {
            return
        }

        createChannel(context)
        val notification = buildNotification(context)
        NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
    }

    private fun shouldShowReminder(context: Context): Boolean {
        val sharedPreferences = context.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE)
        val goals = GoalStorage.loadGoals(sharedPreferences)
        if (goals.isEmpty()) {
            return false
        }

        val startOfDay = startOfTodayMillis()
        val endOfDay = startOfDay + TimeUnit.DAYS.toMillis(1) - 1

        val dailyGoals = goals.filter { goal ->
            goal.dailyContribution > 0 && !goal.isCompleted()
        }

        if (dailyGoals.isEmpty()) {
            return false
        }

        val pendingDailyGoals = dailyGoals.filter { goal ->
            goal.recentDeposits.none { deposit ->
                deposit.type == RecentDepositType.DAILY &&
                    deposit.createdAt in startOfDay..endOfDay
            }
        }

        if (pendingDailyGoals.isEmpty()) {
            return false
        }

        val lastVisit = UserActivityTracker.getLastVisitTime(context)
        val visitedToday = lastVisit in startOfDay..endOfDay
        val hasDailyContributionToday = dailyGoals.any { goal ->
            goal.recentDeposits.any { deposit ->
                deposit.type == RecentDepositType.DAILY &&
                    deposit.createdAt in startOfDay..endOfDay
            }
        }

        return !visitedToday || (!hasDailyContributionToday && isDayEndingSoon(endOfDay))
    }

    private fun isDayEndingSoon(endOfDay: Long): Boolean {
        val reminderThreshold = TimeUnit.HOURS.toMillis(4)
        return System.currentTimeMillis() >= endOfDay - reminderThreshold
    }

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }

        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun buildNotification(context: Context) = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(context.getString(R.string.notification_daily_contribution_title))
        .setContentText(context.getString(R.string.notification_daily_contribution_message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(createContentIntent(context))
        .build()

    private fun createContentIntent(context: Context): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        return PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            context.getString(R.string.notification_daily_contribution_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_daily_contribution_channel_description)
        }

        notificationManager.createNotificationChannel(channel)
    }
}
