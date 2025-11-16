package com.example.nextgoal

import android.content.Intent
import android.os.Bundle
import com.example.nextgoal.databinding.ActivityWelcomeBinding

class WelcomeActivity : LocalizedActivity() {

    private lateinit var binding: ActivityWelcomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.continueButton.setOnClickListener {
            markWelcomeComplete()
            startMainActivity()
        }
    }

    private fun markWelcomeComplete() {
        val preferences = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE)
        preferences.edit().putBoolean(MainActivity.KEY_WELCOME_SHOWN, true).apply()
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
        finish()
    }
}
