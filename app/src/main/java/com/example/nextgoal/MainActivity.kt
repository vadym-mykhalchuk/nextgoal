package com.example.nextgoal

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nextgoal.databinding.ActivityMainBinding
import com.example.nextgoal.storage.GoalStorage
import kotlin.math.roundToInt

class MainActivity : LocalizedActivity() {

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_WELCOME_SHOWN = "welcome_shown"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var goalAdapter: GoalAdapter
    private val goals = mutableListOf<FinancialGoal>()

    private val addGoalLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val newGoal = result.data?.getSerializableExtra("newGoal") as? FinancialGoal
                newGoal?.let {
                    loadGoals()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        showWelcomeIfFirstLaunch()

        binding.goalsList.layoutManager = LinearLayoutManager(this)
        goalAdapter = GoalAdapter(goals) { goal ->
            startActivity(
                Intent(this, GoalDetailActivity::class.java)
                    .putExtra("goal", goal)
            )
        }
        binding.goalsList.adapter = goalAdapter

        binding.fab.setOnClickListener {
            addGoalLauncher.launch(Intent(this, AddGoalActivity::class.java))
        }

        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_planner
        loadGoals()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_planner

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_planner -> true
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
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                else -> {
                    Toast.makeText(this, R.string.nav_coming_soon, Toast.LENGTH_SHORT).show()
                    binding.bottomNavigation.selectedItemId = R.id.nav_planner
                    false
                }
            }
        }
    }

    private fun loadGoals() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val storedGoals = GoalStorage.loadGoals(sharedPreferences)

        goals.clear()
        goals.addAll(storedGoals)
        reorderGoals()
        goals.forEach { goal ->
            val calculatedProgress = if (goal.targetAmount > 0) {
                ((goal.savedAmount.toDouble() / goal.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            goal.progress = calculatedProgress
        }
        val activeGoalsCount = goals.count { !it.isCompleted() }
        binding.plannerSubtitle.text = getString(R.string.planner_active_goals, activeGoalsCount)
        goalAdapter.notifyDataSetChanged()
    }
    private fun reorderGoals() {
        if (goals.isEmpty()) return

        val activeGoals = goals.filterNot { it.isCompleted() }
        val completedGoals = goals.filter { it.isCompleted() }

        goals.clear()
        goals.addAll(activeGoals)
        goals.addAll(completedGoals)
    }

    private fun showWelcomeIfFirstLaunch() {
        val preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val hasSeenWelcome = preferences.getBoolean(KEY_WELCOME_SHOWN, false)
        if (hasSeenWelcome) return

        AlertDialog.Builder(this)
            .setTitle(R.string.welcome_dialog_title)
            .setMessage(R.string.welcome_dialog_message)
            .setPositiveButton(R.string.action_ok) { dialog, _ ->
                preferences.edit().putBoolean(KEY_WELCOME_SHOWN, true).apply()
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

}
