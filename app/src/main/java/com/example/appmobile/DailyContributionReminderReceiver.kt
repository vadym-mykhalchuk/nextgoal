package com.example.appmobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.appmobile.storage.GoalStorage
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyContributionReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!NotificationPreferences.isDailyRemindersEnabled(context) ||
            !shouldShowReminder(context)) {
            return
        }
        showNotification(context)
    }

    private fun shouldShowReminder(context: Context): Boolean {
        val sharedPreferences = context.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE)
        val goals = GoalStorage.loadGoals(sharedPreferences)
        if (goals.isEmpty()) {
            return false
        }

        val startOfDay = startOfTodayMillis()
        val endOfDay = startOfDay + TimeUnit.DAYS.toMillis(1) - 1

        return goals.any { goal ->
            goal.dailyContribution > 0 &&
                !goal.isCompleted() &&
                goal.recentDeposits.none { deposit ->
                    deposit.type == RecentDepositType.DAILY &&
                        deposit.createdAt in startOfDay..endOfDay
                }
        }
    }

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun showNotification(context: Context) {
        createChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionGranted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!permissionGranted) {
                return
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notification_daily_contribution_title))
            .setContentText(context.getString(R.string.notification_daily_contribution_message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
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

    companion object {
        const val REMINDER_CHANNEL_ID = "daily_contribution_reminders"
        private const val NOTIFICATION_ID = 7001
    }
}
