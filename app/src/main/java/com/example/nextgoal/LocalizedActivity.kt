package com.example.nextgoal

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

import com.example.nextgoal.tracking.UserActivityTracker

open class LocalizedActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        LanguageManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        UserActivityTracker.recordAppVisit(this)
        DailyContributionReminderNotifier.updateReminderNotification(this)
    }
}
