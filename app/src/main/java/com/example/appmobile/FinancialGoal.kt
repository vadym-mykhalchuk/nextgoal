package com.example.appmobile

import java.io.Serializable
import java.util.UUID

// Оголошення класу FinancialGoal, який зберігає інформацію про ціль
data class FinancialGoal(
    val id: String = UUID.randomUUID().toString(),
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
            val id = parts.getOrNull(8)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            return if (parts.size >= 7) {
                FinancialGoal(
                    id = id,
                    title = parts[0],
                    description = parts[1],
                    savedAmount = parts[2].toInt(),
                    targetAmount = parts[3].toInt(),
                    progress = parts[4].toInt(),
                    dailyContribution = parts[5].toInt(),
                    expectedDate = parts[6],
                    currencyCode = currencyCode
                )
            } else {
                FinancialGoal(
                    id = id,
                    title = parts[0],
                    description = "",
                    savedAmount = parts.getOrNull(1)?.toIntOrNull() ?: 0,
                    targetAmount = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                    progress = parts.getOrNull(3)?.toIntOrNull() ?: 0,
                    dailyContribution = parts.getOrNull(4)?.toIntOrNull() ?: 0,
                    expectedDate = parts.getOrNull(5) ?: "",
                    currencyCode = currencyCode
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
