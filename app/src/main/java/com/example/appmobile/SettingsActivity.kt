package com.example.appmobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.example.appmobile.databinding.ActivitySettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : LocalizedActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private var isUpdatingNotificationSwitch = false
    private var isUpdatingThemeSwitch = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                enableNotifications()
            } else {
                showPermissionDeniedMessage()
            }
        }

    private val notificationTestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showNotificationTest()
            } else {
                showNotificationPermissionDeniedToast()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLanguageRow()
        setupThemeRow()
        setupNotificationRow()
        setupNotificationCheckRow()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_settings
        updateLanguageSummary()
        updateThemeSwitchState(ThemePreferences.isDarkThemeEnabled(this))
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

                R.id.nav_map -> {
                    startActivity(Intent(this, MapActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_insights -> {
                    startActivity(Intent(this, InsightsActivity::class.java))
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

    private fun setupThemeRow() {
        updateThemeSwitchState(ThemePreferences.isDarkThemeEnabled(this))
        binding.themeRow.setOnClickListener {
            binding.themeSwitch.toggle()
        }
        binding.themeSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingThemeSwitch) return@setOnCheckedChangeListener
            ThemePreferences.setDarkThemeEnabled(this, isChecked)
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private fun setupNotificationRow() {
        updateNotificationSwitchState(NotificationPreferences.isDailyRemindersEnabled(this))
        binding.notificationsRow.setOnClickListener {
            binding.notificationSwitch.toggle()
        }
        binding.notificationSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingNotificationSwitch) return@setOnCheckedChangeListener
            if (isChecked) {
                requestPermissionAndEnableNotifications()
            } else {
                disableNotifications()
            }
        }
    }

    private fun setupNotificationCheckRow() {
        binding.notificationCheckRow.setOnClickListener {
            performNotificationCheck()
        }
    }

    private fun requestPermissionAndEnableNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        enableNotifications()
    }

    private fun enableNotifications() {
        NotificationPreferences.setDailyRemindersEnabled(this, true)
        DailyContributionReminderScheduler.scheduleDailyReminders(this)
        DailyContributionReminderNotifier.updateReminderNotification(this)
        updateNotificationSwitchState(true)
        Toast.makeText(this, R.string.settings_notifications_enabled_toast, Toast.LENGTH_SHORT).show()
    }

    private fun disableNotifications() {
        NotificationPreferences.setDailyRemindersEnabled(this, false)
        DailyContributionReminderScheduler.cancelDailyReminders(this)
        DailyContributionReminderNotifier.cancelDisplayedReminder(this)
        updateNotificationSwitchState(false)
        Toast.makeText(this, R.string.settings_notifications_disabled_toast, Toast.LENGTH_SHORT).show()
    }

    private fun showPermissionDeniedMessage() {
        updateNotificationSwitchState(false)
        showNotificationPermissionDeniedToast()
    }

    private fun showNotificationPermissionDeniedToast() {
        Toast.makeText(this, R.string.settings_notifications_permission_denied, Toast.LENGTH_SHORT)
            .show()
    }

    private fun updateNotificationSwitchState(enabled: Boolean) {
        if (binding.notificationSwitch.isChecked == enabled) {
            return
        }
        isUpdatingNotificationSwitch = true
        binding.notificationSwitch.isChecked = enabled
        isUpdatingNotificationSwitch = false
    }

    private fun performNotificationCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationTestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        showNotificationTest()
    }

    private fun showNotificationTest() {
        DailyContributionReminderNotifier.showTestNotification(this)
        Toast.makeText(this, R.string.settings_notification_check_toast, Toast.LENGTH_SHORT).show()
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

    private fun updateThemeSwitchState(isDarkThemeEnabled: Boolean) {
        if (binding.themeSwitch.isChecked == isDarkThemeEnabled) {
            return
        }
        isUpdatingThemeSwitch = true
        binding.themeSwitch.isChecked = isDarkThemeEnabled
        isUpdatingThemeSwitch = false
    }
}
