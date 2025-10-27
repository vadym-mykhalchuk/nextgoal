package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.databinding.ActivityInsightsBinding
import com.example.appmobile.storage.GoalStorage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class ChartRange { LAST_7_DAYS, LAST_30_DAYS }

private const val WINDOW_SIZE_DAYS = 5
private const val MAX_RECENT_DEPOSITS = 5

class InsightsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInsightsBinding
    private val goals = mutableListOf<FinancialGoal>()
    private val recentDeposits = mutableListOf<RecentDeposit>()
    private val recentDepositGoals = mutableListOf<FinancialGoal>()
    private lateinit var recentDepositsAdapter: RecentDepositAdapter
    private lateinit var currencyAdapter: ArrayAdapter<String>
    private var availableCurrencies: List<GoalCurrency> = emptyList()
    private var selectedChartRange = ChartRange.LAST_30_DAYS
    private var selectedCurrency: GoalCurrency? = null

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    private val depositDateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).apply {
        isLenient = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInsightsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCurrencyFilter()
        setupRecentDepositsList()
        setupRangeToggle()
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

    private fun setupCurrencyFilter() {
        currencyAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            mutableListOf()
        )
        binding.currencyDropdown.setAdapter(currencyAdapter)
        binding.currencyDropdown.setOnItemClickListener { _, _, position, _ ->
            val newCurrency = availableCurrencies.getOrNull(position)
            if (newCurrency != null && newCurrency != selectedCurrency) {
                selectedCurrency = newCurrency
                updateInsightsForSelectedCurrency()
            }
        }
    }

    private fun setupRecentDepositsList() {
        recentDepositsAdapter = RecentDepositAdapter(
            recentDeposits,
            onItemClick = depositClick@ { _, position ->
                val goal = recentDepositGoals.getOrNull(position) ?: return@depositClick
                startActivity(
                    Intent(this, GoalDetailActivity::class.java)
                        .putExtra("goal", goal)
                )
            }
        )
        binding.recentDepositsList.apply {
            layoutManager = LinearLayoutManager(this@InsightsActivity)
            adapter = recentDepositsAdapter
        }
    }

    private fun setupRangeToggle() {
        binding.chartRangeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener

            val newRange = when (checkedId) {
                R.id.rangeSevenDays -> ChartRange.LAST_7_DAYS
                else -> ChartRange.LAST_30_DAYS
            }

            if (selectedChartRange != newRange) {
                selectedChartRange = newRange
            }

            updateChart()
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
                    startActivity(Intent(this, MapActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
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
        refreshCurrencyFilter()
        updateInsightsForSelectedCurrency()
    }

    private fun updateInsightsForSelectedCurrency() {
        updateSummary()
        updateChart()
        updateRecentDeposits()
    }

    private fun refreshCurrencyFilter() {
        val distinctCurrencies = goals
            .mapNotNull { it.currencyCode.ifBlank { null } }
            .distinct()

        availableCurrencies = if (distinctCurrencies.isEmpty()) {
            listOf(GoalCurrency.UAH)
        } else {
            distinctCurrencies.map { GoalCurrency.fromCode(it) }.distinct()
        }

        val labels = availableCurrencies.map { it.displayName(this) }
        currencyAdapter.clear()
        currencyAdapter.addAll(labels)
        currencyAdapter.notifyDataSetChanged()

        binding.currencyFilterContainer.visibility =
            if (availableCurrencies.size <= 1) View.GONE else View.VISIBLE

        if (availableCurrencies.isEmpty()) {
            selectedCurrency = null
            binding.currencyDropdown.setText("", false)
            return
        }

        if (selectedCurrency == null || !availableCurrencies.contains(selectedCurrency)) {
            selectedCurrency = availableCurrencies.first()
        }

        val selectedLabel = selectedCurrency?.displayName(this) ?: ""
        if (binding.currencyDropdown.text.toString() != selectedLabel) {
            binding.currencyDropdown.setText(selectedLabel, false)
        }
    }

    private fun updateSummary() {
        val currency = selectedCurrency ?: GoalCurrency.UAH
        val currencyGoals = goals.filter { it.currency == currency }
        val totalSavings = currencyGoals.sumOf { it.savedAmount }
        val dailySavings = currencyGoals.sumOf { it.dailyContribution }
        val averageDeposit = if (currencyGoals.isNotEmpty()) {
            totalSavings / currencyGoals.size
        } else {
            0
        }

        binding.totalSavings.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(totalSavings),
            currency.shortLabel
        )
        binding.dailySavings.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(dailySavings),
            currency.shortLabel
        )
        binding.averageDeposit.text = getString(
            R.string.insights_amount_with_currency,
            formatNumber(averageDeposit),
            currency.shortLabel
        )
    }

    private fun updateChart() {
        val currency = selectedCurrency ?: GoalCurrency.UAH

        val rangeDays = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> 7
            ChartRange.LAST_30_DAYS -> 30
        }

        val depositsWithDate = goals
            .filter { it.currency == currency }
            .flatMap { it.recentDeposits }
            .filter { it.amount > 0 }
            .mapNotNull { deposit ->
                val parsedDate = runCatching { depositDateFormat.parse(deposit.date) }.getOrNull()
                    ?: return@mapNotNull null
                val daysAgo = calculateDaysAgo(parsedDate.time)
                if (daysAgo in 0 until rangeDays) {
                    deposit.amount to daysAgo
                } else {
                    null
                }
            }

        val rangeLabel = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> getString(R.string.insights_range_7_days)
            ChartRange.LAST_30_DAYS -> getString(R.string.insights_range_30_days)
        }
        binding.chartTitle.text = getString(R.string.insights_chart_title) + " • " + rangeLabel

        val emptyStateText = if (availableCurrencies.size > 1) {
            getString(R.string.insights_chart_empty_for_currency, currency.shortLabel)
        } else {
            getString(R.string.insights_chart_empty)
        }
        binding.chartEmptyState.text = emptyStateText
        if (depositsWithDate.isEmpty()) {
            binding.savingsTrendChart.apply {
                dataPoints = emptyList()
                xAxisLabels = emptyList()
                yAxisLabels = emptyList()
            }
            binding.chartEmptyState.visibility = View.VISIBLE
            return
        }

        val contributionPoints = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> buildDailySeries(rangeDays, depositsWithDate)
            ChartRange.LAST_30_DAYS -> buildWindowSeries(rangeDays, WINDOW_SIZE_DAYS, depositsWithDate)
        }

        val cumulativePoints = buildCumulativeSeries(contributionPoints)

        val xLabels = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> buildDayLabels(rangeDays)
            ChartRange.LAST_30_DAYS -> buildWindowLabels(rangeDays, WINDOW_SIZE_DAYS)
        }

        val cumulativeDrawable = ensureDrawable(cumulativePoints)

        binding.savingsTrendChart.apply {
            dataPoints = cumulativeDrawable
            xAxisLabels = xLabels
        }
        binding.chartEmptyState.visibility = View.GONE
    }

    private fun calculateDaysAgo(timeInMillis: Long): Int {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            this.timeInMillis = timeInMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val difference = today.timeInMillis - target.timeInMillis
        return TimeUnit.MILLISECONDS.toDays(difference).toInt()
    }

    private fun buildDailySeries(
        rangeDays: Int,
        depositsWithDate: List<Pair<Int, Int>>
    ): List<Float> {
        val values = MutableList(rangeDays) { 0f }
        depositsWithDate.forEach { (amount, daysAgo) ->
            val index = rangeDays - daysAgo - 1
            if (index in values.indices) {
                values[index] += amount
            }
        }
        return values
    }

    private fun buildWindowSeries(
        rangeDays: Int,
        windowSize: Int,
        depositsWithDate: List<Pair<Int, Int>>
    ): List<Float> {
        val bucketCount = (rangeDays + windowSize - 1) / windowSize
        val buckets = MutableList(bucketCount) { 0f }
        depositsWithDate.forEach { (amount, daysAgo) ->
            val position = rangeDays - daysAgo - 1
            val bucketIndex = position / windowSize
            if (bucketIndex in buckets.indices) {
                buckets[bucketIndex] += amount
            }
        }
        return buckets
    }

    private fun buildCumulativeSeries(values: List<Float>): List<Float> {
        var runningTotal = 0f
        return values.map { value ->
            runningTotal += value
            runningTotal
        }
    }

    private fun ensureDrawable(values: List<Float>): List<Float> {
        return if (values.size >= 2) {
            values
        } else if (values.size == 1) {
            listOf(0f, values.first())
        } else {
            emptyList()
        }
    }

    private fun buildDayLabels(rangeDays: Int): List<String> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(rangeDays - 1))
        }

        val dayNames = mapOf(
            Calendar.MONDAY to "пон",
            Calendar.TUESDAY to "вт",
            Calendar.WEDNESDAY to "ср",
            Calendar.THURSDAY to "чт",
            Calendar.FRIDAY to "пт",
            Calendar.SATURDAY to "сб",
            Calendar.SUNDAY to "нд"
        )

        return buildList(rangeDays) {
            repeat(rangeDays) {
                val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                add(dayNames[dayOfWeek] ?: "")
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }

    private fun buildWindowLabels(rangeDays: Int, windowSize: Int): List<String> {
        val labels = mutableListOf<String>()
        var start = 1
        while (start <= rangeDays) {
            val end = minOf(start + windowSize - 1, rangeDays)
            labels.add(if (start == end) start.toString() else "$start–$end")
            start += windowSize
        }
        return labels
    }

    private fun updateRecentDeposits() {
        recentDeposits.clear()
        recentDepositGoals.clear()

        val currency = selectedCurrency ?: GoalCurrency.UAH
        val relevantGoals = goals.filter { it.currency == currency }

        val mergedDeposits = relevantGoals.flatMap { goal ->
            goal.recentDeposits.mapNotNull { deposit ->
                if (deposit.amount <= 0) return@mapNotNull null

                val displayTitle = when {
                    deposit.title.isBlank() -> goal.title
                    deposit.title.equals(goal.title, ignoreCase = true) -> goal.title
                    else -> "${goal.title} • ${deposit.title}"
                }

                val displayDate = deposit.date.takeIf { it.isNotBlank() }
                    ?: getString(R.string.insights_recent_date_unknown)

                deposit.copy(
                    title = displayTitle,
                    date = displayDate
                ) to goal
            }
        }

        val sortedDeposits = mergedDeposits.sortedByDescending { it.first.createdAt }
        val limitedDeposits = sortedDeposits.take(MAX_RECENT_DEPOSITS)

        recentDeposits.addAll(limitedDeposits.map { it.first })
        recentDepositGoals.addAll(limitedDeposits.map { it.second })

        recentDepositsAdapter.notifyDataSetChanged()
        val emptyMessage = if (availableCurrencies.size > 1) {
            getString(R.string.insights_recent_empty_for_currency, currency.shortLabel)
        } else {
            getString(R.string.insights_recent_empty)
        }
        binding.recentDepositsEmptyState.text = emptyMessage
        binding.recentDepositsEmptyState.visibility =
            if (recentDeposits.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
