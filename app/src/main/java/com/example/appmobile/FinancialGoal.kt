package com.example.appmobile

import java.io.Serializable

// Оголошення класу FinancialGoal, який зберігає інформацію про ціль
data class FinancialGoal(
    var title: String,              // Назва мети
    var description: String,        // Опис мети
    var savedAmount: Int,           // Поточна сума
    var targetAmount: Int,          // Цільова сума
    var progress: Int,              // Прогрес від 0 до 100
    var dailyContribution: Int,     // Щоденний внесок
    var expectedDate: String,       // Очікувана дата досягнення
    var currencyCode: String = GoalCurrency.UAH.code,
    var recentDeposits: MutableList<RecentDeposit> = mutableListOf()
) : Serializable {

    val currency: GoalCurrency
        get() = GoalCurrency.fromCode(currencyCode)

    fun isCompleted(): Boolean {
        return targetAmount > 0 && savedAmount >= targetAmount
    }

    companion object {
        fun fromString(goalString: String): FinancialGoal {
            val delimiter = if (goalString.contains("|")) "|" else ","
            val parts = goalString.split(delimiter)
            val currencyCode = parts.getOrNull(7) ?: GoalCurrency.UAH.code
            return if (parts.size >= 7) {
                FinancialGoal(
                    parts[0],
                    parts[1],
                    parts[2].toInt(),
                    parts[3].toInt(),
                    parts[4].toInt(),
                    parts[5].toInt(),
                    parts[6],
                    currencyCode
                )
            } else {
                FinancialGoal(
                    parts[0],
                    "",
                    parts.getOrNull(1)?.toIntOrNull() ?: 0,
                    parts.getOrNull(2)?.toIntOrNull() ?: 0,
                    parts.getOrNull(3)?.toIntOrNull() ?: 0,
                    parts.getOrNull(4)?.toIntOrNull() ?: 0,
                    parts.getOrNull(5) ?: "",
                    currencyCode
                )
            }
        }
    }

    fun deepCopy(): FinancialGoal {
        return copy(
            currencyCode = currencyCode,
            recentDeposits = recentDeposits.map { it.copy() }.toMutableList()
        )
    }

    override fun toString(): String {
        val safeTitle = title.replace("|", "/")
        val safeDescription = description.replace("|", "/")
        return listOf(
            safeTitle,
            safeDescription,
            savedAmount.toString(),
            targetAmount.toString(),
            progress.toString(),
            dailyContribution.toString(),
            expectedDate,
            currencyCode
        ).joinToString("|")
    }
}
