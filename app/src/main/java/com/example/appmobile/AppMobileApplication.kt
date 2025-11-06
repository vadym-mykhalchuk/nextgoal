package com.example.appmobile

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class AppMobileApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
    }
}
