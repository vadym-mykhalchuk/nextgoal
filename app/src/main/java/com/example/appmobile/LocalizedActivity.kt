package com.example.appmobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

open class LocalizedActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        LanguageManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
    }
}
