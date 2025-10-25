package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.databinding.ActivityInsightsBinding
import com.example.appmobile.storage.GoalStorage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

class InsightsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInsightsBinding
    private val goals = mutableListOf<FinancialGoal>()
    private val recentDeposits = mutableListOf<RecentDeposit>()
    private lateinit var recentDepositsAdapter: RecentDepositAdapter

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInsightsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecentDepositsList()
        setupBottomNavigation()

        loadGoals()
        updateInsights()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_insights
        loadGoals()
        updateInsights()
    }

    private fun setupRecentDepositsList() {
        recentDepositsAdapter = RecentDepositAdapter(recentDeposits)
        binding.recentDepositsList.apply {
            layoutManager = LinearLayoutManager(this@InsightsActivity)
            adapter = recentDepositsAdapter
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_insights
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_planner -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_insights -> true

                R.id.nav_map -> {
                    Toast.makeText(this, R.string.nav_coming_soon, Toast.LENGTH_SHORT).show()
                    binding.bottomNavigation.selectedItemId = R.id.nav_insights
                    false
                }

                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                else -> false
            }
        }
    }

    private fun loadGoals() {
        goals.clear()
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val storedGoals = GoalStorage.loadGoals(sharedPreferences)

        if (storedGoals.isEmpty()) {
            val legacyGoals = sharedPreferences.getStringSet(GoalStorage.LEGACY_GOALS_KEY, emptySet())
            if (!legacyGoals.isNullOrEmpty()) {
                val migratedGoals = legacyGoals.map { FinancialGoal.fromString(it) }
                goals.addAll(migratedGoals)
                GoalStorage.saveGoals(sharedPreferences, goals)
                return
            }
        }

        goals.addAll(storedGoals)
    }

    private fun updateInsights() {
        updateSummary()
        updateChart()
        updateRecentDeposits()
    }

    private fun updateSummary() {
        val totalSavings = goals.sumOf { it.savedAmount }
        val dailySavings = goals.sumOf { it.dailyContribution }
        val averageDeposit = if (goals.isNotEmpty()) totalSavings / goals.size else 0

        binding.totalSavings.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(totalSavings)
        )
        binding.dailySavings.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(dailySavings)
        )
        binding.averageDeposit.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(averageDeposit)
        )
    }

    private fun updateChart() {
        val cumulativeData = mutableListOf<Float>()
        var runningTotal = 0
        goals
            .sortedBy { it.savedAmount }
            .forEach { goal ->
                runningTotal += goal.savedAmount
                cumulativeData.add(runningTotal.toFloat())
            }

        val chartData = when {
            cumulativeData.size >= 2 -> cumulativeData
            cumulativeData.size == 1 -> listOf(0f, cumulativeData.first())
            else -> emptyList()
        }

        if (chartData.isNotEmpty()) {
            binding.savingsTrendChart.dataPoints = chartData
            binding.chartEmptyState.visibility = View.GONE
        } else {
            binding.savingsTrendChart.dataPoints = emptyList()
            binding.chartEmptyState.visibility = View.VISIBLE
        }
    }

    private fun updateRecentDeposits() {
        recentDeposits.clear()
        if (goals.isNotEmpty()) {
            goals.sortedByDescending { it.dailyContribution }
                .take(5)
                .forEach { goal ->
                    val amount = if (goal.dailyContribution > 0) {
                        goal.dailyContribution
                    } else {
                        (goal.savedAmount * 0.1).toInt()
                    }
                    if (amount <= 0) return@forEach
                    val date = goal.expectedDate.takeIf { it.isNotBlank() }
                        ?: getString(R.string.insights_recent_date_unknown)
                    recentDeposits.add(
                        RecentDeposit(
                            title = goal.title,
                            amount = amount,
                            date = date
                        )
                    )
                }
        }

        recentDepositsAdapter.notifyDataSetChanged()
        binding.recentDepositsEmptyState.visibility =
            if (recentDeposits.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
