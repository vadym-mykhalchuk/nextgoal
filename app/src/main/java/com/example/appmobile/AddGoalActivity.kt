package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appmobile.databinding.ActivityAddGoalBinding
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

class AddGoalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddGoalBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ініціалізація ViewBinding
        binding = ActivityAddGoalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.saveGoalButton.setOnClickListener {
            saveGoal()
        }

        binding.closeButton.setOnClickListener {
            finish()
        }
    }

    private fun saveGoal() {
        val goalTitle = binding.goalTitleInput.text.toString()
        val goalDescription = binding.goalDescriptionInput.text.toString()
        val currentAmount = binding.currentAmountInput.text.toString().toIntOrNull()
        val targetAmount = binding.targetAmountInput.text.toString().toIntOrNull()
        val dailyContribution = binding.dailyContributionInput.text.toString().toIntOrNull()

        if (goalTitle.isNotBlank() && currentAmount != null && targetAmount != null && dailyContribution != null) {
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
            val newGoal = FinancialGoal(goalTitle, goalDescription, currentAmount, targetAmount, 0, dailyContribution, expectedDate)

            // Отримуємо SharedPreferences і додаємо нову ціль
            val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
            val goalsSet = sharedPreferences.getStringSet("goals", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

            // Додаємо нову ціль у список
            goalsSet.add(newGoal.toString())  // Зберігаємо об'єкт як рядок

            // Зберігаємо оновлений список у SharedPreferences
            val editor = sharedPreferences.edit()
            editor.putStringSet("goals", goalsSet)
            editor.apply()

            // Переходимо на головну активність після збереження цілі
            val intent = Intent()
            intent.putExtra("newGoal", newGoal)
            setResult(RESULT_OK, intent)
            finish()

            Toast.makeText(this, "Ціль збережено!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Будь ласка, заповніть усі поля!", Toast.LENGTH_SHORT).show()
        }
    }
}
