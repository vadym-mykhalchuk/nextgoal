package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMainBinding
import com.example.appmobile.storage.GoalStorage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var goalAdapter: GoalAdapter
    private val goals = mutableListOf<FinancialGoal>()
    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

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
        updateSummaryHighlight()
        goalAdapter.notifyDataSetChanged()
        saveGoals()
    }

    private fun saveGoals() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        GoalStorage.saveGoals(sharedPreferences, goals)
    }

    private fun reorderGoals() {
        if (goals.isEmpty()) return

        val activeGoals = goals.filterNot { it.isCompleted() }
        val completedGoals = goals.filter { it.isCompleted() }

        goals.clear()
        goals.addAll(activeGoals)
        goals.addAll(completedGoals)
    }

    private fun updateSummaryHighlight() {
        binding.summaryHighlightCard.isVisible = goals.isNotEmpty()
        if (goals.isEmpty()) {
            return
        }

        val firstCurrency = goals.first().currency
        val isUniformCurrency = goals.all { it.currency == firstCurrency }
        if (isUniformCurrency) {
            val totalSaved = goals.sumOf { it.savedAmount }
            val totalDaily = goals.sumOf { it.dailyContribution }
            val totalTarget = goals.sumOf { it.targetAmount }

            binding.summaryHighlightAmount.text = formatCurrency(totalSaved, firstCurrency)
            binding.summaryHighlightDaily.text = formatCurrency(totalDaily, firstCurrency)
            binding.summaryHighlightTarget.text = formatCurrency(totalTarget, firstCurrency)
        } else {
            val dash = "\u2014"
            binding.summaryHighlightAmount.text = getString(R.string.insights_mixed_currency)
            binding.summaryHighlightDaily.text = dash
            binding.summaryHighlightTarget.text = dash
        }
    }

    private fun formatCurrency(value: Int, currency: GoalCurrency): String {
        val amount = numberFormatter.format(value)
        return "$amount ${currency.shortLabel}"
    }

}
