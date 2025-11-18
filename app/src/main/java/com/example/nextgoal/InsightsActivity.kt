package com.example.nextgoal

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nextgoal.databinding.ActivityInsightsBinding
import com.example.nextgoal.storage.GoalStorage
import com.example.nextgoal.ui.ChartStyle
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private enum class ChartRange { LAST_7_DAYS, LAST_30_DAYS }

private data class DepositPoint(
    val amount: Int,
    val daysAgo: Int,
    val createdAt: Long,
    val dateMillis: Long
)

private const val MAX_RECENT_DEPOSITS = 5

class InsightsActivity : LocalizedActivity() {

    private lateinit var binding: ActivityInsightsBinding
    private val goals = mutableListOf<FinancialGoal>()
    private val recentDeposits = mutableListOf<DisplayRecentDeposit>()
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

        binding.savingsTrendChart.valueFormatter = { value ->
            val currency = selectedCurrency ?: GoalCurrency.UAH
            getString(
                R.string.insights_amount_with_currency,
                formatNumber(value.roundToInt()),
                currency.shortLabel
            )
        }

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
        recentDepositsAdapter = RecentDepositAdapter(recentDeposits) { item ->
            item.goalId?.let { goalId ->
                openGoalDetails(goalId)
            }
        }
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
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_map -> {
                    startActivity(Intent(this, MapActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_insights -> true

                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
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
        val currenciesWithGoals = goals
            .mapNotNull { it.currencyCode.ifBlank { null } }
            .map { GoalCurrency.fromCode(it) }
            .distinct()

        val supportedCurrencies = GoalCurrency.all().toList()

        availableCurrencies = if (currenciesWithGoals.isNotEmpty()) {
            // Prioritize currencies that already have data, followed by the remaining supported ones.
            currenciesWithGoals + supportedCurrencies.filterNot { currenciesWithGoals.contains(it) }
        } else {
            supportedCurrencies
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
        val dailySavings = currencyGoals
            .filterNot { it.isCompleted() }
            .sumOf { it.dailyContribution }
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
        val todayDayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val effectiveRangeDays = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> rangeDays
            ChartRange.LAST_30_DAYS -> minOf(rangeDays, todayDayOfMonth)
        }

        val currentWeekStart = if (selectedChartRange == ChartRange.LAST_7_DAYS) {
            calculateStartOfWeekMillis()
        } else {
            null
        }

        val depositsWithDate = goals
            .filter { it.currency == currency }
            .flatMap { it.recentDeposits }
            .filter { it.amount > 0 }
            .mapNotNull { deposit ->
                val parsedDate = runCatching { depositDateFormat.parse(deposit.date) }.getOrNull()
                    ?: return@mapNotNull null
                val daysAgo = when (selectedChartRange) {
                    ChartRange.LAST_7_DAYS -> {
                        val weekStart = currentWeekStart ?: return@mapNotNull null
                        val daysFromWeekStart = calculateDaysFromWeekStart(
                            parsedDate.time,
                            weekStart,
                            rangeDays
                        ) ?: return@mapNotNull null
                        rangeDays - daysFromWeekStart - 1
                    }

                    ChartRange.LAST_30_DAYS -> calculateDaysAgo(parsedDate.time)
                }

                if (daysAgo in 0 until rangeDays) {
                    DepositPoint(
                        amount = deposit.amount,
                        daysAgo = daysAgo,
                        createdAt = deposit.createdAt,
                        dateMillis = parsedDate.time
                    )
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
        binding.savingsTrendChart.renderStyle = when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> ChartStyle.LINE
            ChartRange.LAST_30_DAYS -> ChartStyle.BAR
        }
        if (depositsWithDate.isEmpty()) {
            binding.savingsTrendChart.apply {
                dataPoints = emptyList()
                xAxisLabels = emptyList()
                yAxisLabels = emptyList()
            }
            binding.chartEmptyState.visibility = View.VISIBLE
            return
        }

        val chartStyle: ChartStyle
        val chartData: List<Float>
        val xLabels: List<String>

        when (selectedChartRange) {
            ChartRange.LAST_7_DAYS -> {
                chartStyle = ChartStyle.LINE
                chartData = buildDailySeries(effectiveRangeDays, depositsWithDate)
                xLabels = buildDayLabels(effectiveRangeDays, currentWeekStart ?: calculateStartOfWeekMillis())
            }

            ChartRange.LAST_30_DAYS -> {
                chartStyle = ChartStyle.BAR
                val (weeklyTotals, weekLabels) = buildWeeklySeries(depositsWithDate)
                chartData = weeklyTotals
                xLabels = weekLabels
            }
        }

        binding.savingsTrendChart.apply {
            renderStyle = chartStyle
            dataPoints = chartData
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

    private fun calculateStartOfWeekMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }.timeInMillis
    }

    private fun calculateDaysFromWeekStart(
        timeInMillis: Long,
        weekStartMillis: Long,
        rangeDays: Int
    ): Int? {
        val target = Calendar.getInstance().apply {
            this.timeInMillis = timeInMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val difference = target.timeInMillis - weekStartMillis
        if (difference < 0) return null

        val daysFromStart = TimeUnit.MILLISECONDS.toDays(difference).toInt()
        return if (daysFromStart in 0 until rangeDays) daysFromStart else null
    }

    private fun buildDailySeries(
        rangeDays: Int,
        depositsWithDate: List<DepositPoint>
    ): List<Float> {
        val values = MutableList<Float?>(rangeDays) { null }
        val timestamps = MutableList<Long?>(rangeDays) { null }

        depositsWithDate.forEach { (amount, daysAgo, createdAt) ->
            val index = rangeDays - daysAgo - 1
            if (index in values.indices) {
                val existingTimestamp = timestamps[index]
                if (existingTimestamp == null || createdAt >= existingTimestamp) {
                    values[index] = amount.toFloat()
                    timestamps[index] = createdAt
                }
            }
        }

        return values.map { it ?: 0f }
    }

    private fun buildWeeklySeries(depositsWithDate: List<DepositPoint>): Pair<List<Float>, List<String>> {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val targetYear = today.get(Calendar.YEAR)
        val targetMonth = today.get(Calendar.MONTH)
        val daysInMonth = today.getActualMaximum(Calendar.DAY_OF_MONTH)

        val monthDeposits = depositsWithDate.filter { deposit ->
            val depositDate = Calendar.getInstance().apply {
                timeInMillis = deposit.dateMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            depositDate.get(Calendar.YEAR) == targetYear && depositDate.get(Calendar.MONTH) == targetMonth
        }

        val weekTotals = mutableListOf<Float>()
        val weekLabels = mutableListOf<String>()

        val weekRanges = listOf(1..7, 8..14, 15..21, 22..daysInMonth)

        weekRanges.forEach { range ->
            val startDay = range.first
            val endDay = range.last

            val weekStart = Calendar.getInstance().apply {
                set(targetYear, targetMonth, startDay, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val weekEnd = Calendar.getInstance().apply {
                set(targetYear, targetMonth, endDay, 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
            }

            val weeklyTotal = monthDeposits
                .filter { it.dateMillis in weekStart.timeInMillis..weekEnd.timeInMillis }
                .sumOf { it.amount }

            weekTotals.add(weeklyTotal.toFloat())
            weekLabels.add(
                String.format(
                    Locale.getDefault(),
                    "%02d-%02d",
                    startDay,
                    endDay
                )
            )
        }

        return weekTotals to weekLabels
    }

    private fun buildDayLabels(rangeDays: Int, startDateMillis: Long): List<String> {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = startDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dateFormatter = SimpleDateFormat("EEE", Locale.getDefault()).apply {
            isLenient = false
        }

        val labels = mutableListOf<String>()
        repeat(rangeDays) {
            labels.add(dateFormatter.format(calendar.time))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return labels
    }

    private fun updateRecentDeposits() {
        recentDeposits.clear()

        val currency = selectedCurrency ?: GoalCurrency.UAH
        val relevantGoals = goals.filter { it.currency == currency }

        val mergedDeposits = relevantGoals.flatMap { goal ->
            goal.recentDeposits.mapNotNull { deposit ->
                if (deposit.amount <= 0) return@mapNotNull null

                val localizedTitle = localizeDepositTitle(deposit.title)
                val displayTitle = when {
                    localizedTitle.isBlank() -> goal.title
                    localizedTitle.equals(goal.title, ignoreCase = true) -> goal.title
                    else -> "${goal.title} • $localizedTitle"
                }

                val displayDate = deposit.date.takeIf { it.isNotBlank() }
                    ?: getString(R.string.insights_recent_date_unknown)

                DisplayRecentDeposit(
                    deposit = deposit.copy(
                        title = displayTitle,
                        date = displayDate
                    ),
                    goalId = goal.id
                )
            }
        }

        val sortedDeposits = mergedDeposits.sortedByDescending { it.deposit.createdAt }

        recentDeposits.addAll(sortedDeposits.take(MAX_RECENT_DEPOSITS))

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

    private fun localizeDepositTitle(rawTitle: String): String {
        val knownDefaultTitles = listOf(
            getString(R.string.detail_recent_deposit_title),
            "Поповнення цілі",
            "Goal deposit"
        )

        return if (knownDefaultTitles.any { it.equals(rawTitle, ignoreCase = true) }) {
            getString(R.string.detail_recent_deposit_title)
        } else {
            rawTitle
        }
    }

    private fun openGoalDetails(goalId: String) {
        val goal = goals.firstOrNull { it.id == goalId } ?: return
        val intent = Intent(this, GoalDetailActivity::class.java)
        intent.putExtra("goal", goal)
        startActivity(intent)
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
