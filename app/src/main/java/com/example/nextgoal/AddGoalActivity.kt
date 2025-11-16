package com.example.nextgoal

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import com.example.nextgoal.databinding.ActivityAddGoalBinding
import com.example.nextgoal.storage.GoalStorage
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

class AddGoalActivity : LocalizedActivity() {

    private lateinit var binding: ActivityAddGoalBinding
    private var selectedCurrency: GoalCurrency = GoalCurrency.UAH

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ініціалізація ViewBinding
        binding = ActivityAddGoalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCurrencySelector()
        binding.saveGoalButton.setOnClickListener {
            saveGoal()
        }

        binding.closeButton.setOnClickListener {
            finish()
        }
    }

    private fun saveGoal() {
        val goalTitle = binding.goalTitleInput.text.toString().trim()
        val goalDescription = binding.goalDescriptionInput.text.toString().trim()
        val currentAmountText = binding.currentAmountInput.text.toString()
        val targetAmountText = binding.targetAmountInput.text.toString()
        val dailyContributionText = binding.dailyContributionInput.text.toString()

        val currentAmount = currentAmountText.parseAmount()
        val targetAmount = targetAmountText.parseAmount()
        val dailyContribution = dailyContributionText.parseAmount()

        val numericInputs = listOf(
            currentAmountText to currentAmount,
            targetAmountText to targetAmount,
            dailyContributionText to dailyContribution
        )

        val hasEmptyNumericInput = numericInputs.any { (text, _) -> text.trim().isEmpty() }
        val hasInvalidNumericInput = numericInputs.any { (text, value) -> text.trim().isNotEmpty() && value == null }
        val hasNegativeNumericInput = listOf(currentAmount, targetAmount, dailyContribution)
            .any { it != null && it < 0 }

        val hasNonPositiveRequiredInput = listOf(targetAmount, dailyContribution)
            .any { it != null && it <= 0 }

        if (goalTitle.isNotBlank() && !hasEmptyNumericInput && !hasInvalidNumericInput &&
            currentAmount != null && targetAmount != null && dailyContribution != null &&
            !hasNegativeNumericInput && !hasNonPositiveRequiredInput
        ) {
            // Обчислюємо залишок до досягнення цілі та обмежуємо його нулем
            val remainingAmount = (targetAmount - currentAmount).coerceAtLeast(0)

            // Розрахунок очікуваної дати досягнення
            val daysRemaining = if (dailyContribution > 0) {
                ceil(remainingAmount.toDouble() / dailyContribution).toInt()
            } else {
                0
            }

            // Отримуємо поточну дату та додаємо необхідну кількість днів
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, daysRemaining)
            val expectedDate = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(calendar.time)

            // Створюємо нову ціль
            val newGoal = FinancialGoal(
                title = goalTitle,
                description = goalDescription,
                savedAmount = currentAmount,
                targetAmount = targetAmount,
                progress = 0,
                dailyContribution = dailyContribution,
                expectedDate = expectedDate,
                currencyCode = selectedCurrency.code
            )

            // Отримуємо SharedPreferences та додаємо нову ціль у кінець списку
            val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
            val goalsList = GoalStorage.loadGoals(sharedPreferences)
            goalsList.add(newGoal)
            GoalStorage.saveGoals(sharedPreferences, goalsList)

            // Переходимо на головну активність після збереження цілі
            val intent = Intent()
            intent.putExtra("newGoal", newGoal)
            setResult(RESULT_OK, intent)
            finish()

            Toast.makeText(this, getString(R.string.add_goal_save_success_toast), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, getString(R.string.add_goal_validation_error_toast), Toast.LENGTH_SHORT).show()
        }
    }

    private fun String.parseAmount(): Int? {
        val sanitized = trim().replace("[\\s,._'\u00A0\u202F\u2009\u200A\u2007\u2060\uFEFF]".toRegex(), "")
        if (sanitized.isEmpty()) {
            return null
        }
        return sanitized.toIntOrNull()
    }

    private fun setupCurrencySelector() {
        val currencyDropdown = binding.currencyDropdown
        val currencies = GoalCurrency.all().toList()
        val displayNames = currencies.map { it.displayName(this) }
        val adapter = ArrayAdapter(this, R.layout.item_currency_dropdown, displayNames)
        adapter.setDropDownViewResource(R.layout.item_currency_dropdown)
        currencyDropdown.setAdapter(adapter)
        val defaultIndex = currencies.indexOfFirst { it == GoalCurrency.UAH }.takeIf { it >= 0 } ?: 0
        currencyDropdown.setText(displayNames[defaultIndex], false)
        selectedCurrency = currencies[defaultIndex]
        currencyDropdown.setOnItemClickListener { _, _, position, _ ->
            selectedCurrency = currencies[position]
        }
    }
}
