package com.example.nextgoal.tracking

import android.content.Context

object UserActivityTracker {
    private const val PREFS_NAME = "user_activity_prefs"
    private const val KEY_LAST_VISIT = "last_visit"

    fun recordAppVisit(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_VISIT, System.currentTimeMillis())
            .apply()
    }

    fun getLastVisitTime(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_VISIT, 0L)
    }
}
