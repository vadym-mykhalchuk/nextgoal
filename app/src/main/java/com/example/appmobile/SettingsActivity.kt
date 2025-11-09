package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.appmobile.databinding.ActivitySettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLanguageRow()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_settings
        updateLanguageSummary()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_settings

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_planner -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_insights -> {
                    startActivity(Intent(this, InsightsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_map -> {
                    startActivity(Intent(this, MapActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_settings -> true

                else -> false
            }
        }
    }

    private fun setupLanguageRow() {
        updateLanguageSummary()
        binding.languageRow.setOnClickListener {
            showLanguageSelectionDialog()
        }
    }

    private fun showLanguageSelectionDialog() {
        val languages = LanguageManager.getAvailableLanguages()
        val currentLanguage = LanguageManager.getCurrentLanguage(this)
        val selectedIndex = languages.indexOfFirst { it.code == currentLanguage }.takeIf { it >= 0 } ?: 0
        val labels = languages.map { getString(it.labelRes) }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_language_dialog_title)
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                val selectedLanguage = languages[which].code
                if (selectedLanguage != currentLanguage) {
                    LanguageManager.updateLanguage(this, selectedLanguage)
                    dialog.dismiss()
                    recreate()
                } else {
                    dialog.dismiss()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateLanguageSummary() {
        val currentLanguage = LanguageManager.getCurrentLanguage(this)
        binding.languageValue.text = LanguageManager.getDisplayName(this, currentLanguage)
    }
}
