package com.example.appmobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.databinding.ActivityMainBinding
import com.example.appmobile.storage.GoalStorage
import kotlin.math.roundToInt

class MainActivity : LocalizedActivity() {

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

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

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
        requestNotificationPermissionIfNeeded()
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

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

}
