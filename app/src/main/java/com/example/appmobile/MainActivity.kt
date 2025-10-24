package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.databinding.ActivityMainBinding
import android.widget.Toast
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
        val goalsSet = sharedPreferences.getStringSet("goals", mutableSetOf())

        goals.clear()
        goalsSet?.map { FinancialGoal.fromString(it) }?.let { goals.addAll(it) }
        reorderGoals()
        goalAdapter.notifyDataSetChanged()
        updateSummaryData()
    }

    private fun saveGoals() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val goalsSet = goals.map { it.toString() }.toSet()
        editor.putStringSet("goals", goalsSet)
        editor.apply()
    }

    private fun reorderGoals() {
        if (goals.isEmpty()) return

        val activeGoals = goals.filterNot { it.isCompleted() }
        val completedGoals = goals.filter { it.isCompleted() }

        goals.clear()
        goals.addAll(activeGoals)
        goals.addAll(completedGoals)
    }

    private fun updateSummaryData() {
        var totalSavings = 0
        var dailySavings = 0
        var progressSum = 0

        goals.forEach { goal ->
            totalSavings += goal.savedAmount
            dailySavings += goal.dailyContribution
            val calculatedProgress = if (goal.targetAmount > 0) {
                ((goal.savedAmount.toDouble() / goal.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            goal.progress = calculatedProgress
            progressSum += calculatedProgress
        }

        val averageProgress = if (goals.isNotEmpty()) {
            progressSum / goals.size
        } else {
            0
        }

        binding.activeGoals.text = getString(R.string.planner_active_goals, goals.size)
        binding.activeGoalsCount.text = goals.size.toString()
        binding.averageProgress.text = "$averageProgress%"
        binding.totalSavings.text = "${formatNumber(totalSavings)} грн"
        binding.dailySavings.text = "${formatNumber(dailySavings)} грн"

        saveGoals()
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
