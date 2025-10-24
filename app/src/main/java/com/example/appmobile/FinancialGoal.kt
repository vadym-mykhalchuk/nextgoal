package com.example.appmobile

import java.io.Serializable

// Оголошення класу FinancialGoal, який зберігає інформацію про ціль
data class FinancialGoal(
    var title: String,              // Назва мети
    var savedAmount: Int,           // Поточна сума
    var targetAmount: Int,          // Цільова сума
    var progress: Int,              // Прогрес від 0 до 100
    var dailyContribution: Int,     // Щоденний внесок
    var expectedDate: String       // Очікувана дата досягнення
) : Serializable {

    // Створення об'єкта FinancialGoal з рядка
    companion object {
        fun fromString(goalString: String): FinancialGoal {
            val parts = goalString.split(",")  // Розділяємо рядок за комами
            val title = parts[0]
            val savedAmount = parts[1].toInt()
            val targetAmount = parts[2].toInt()
            val progress = parts[3].toInt()
            val dailyContribution = parts[4].toInt()
            val expectedDate = parts[5]

            return FinancialGoal(title, savedAmount, targetAmount, progress, dailyContribution, expectedDate)
        }
    }

    // Перетворюємо об'єкт в рядок для збереження в SharedPreferences
    override fun toString(): String {
        return "$title,$savedAmount,$targetAmount,$progress,$dailyContribution,$expectedDate"
    }
}
