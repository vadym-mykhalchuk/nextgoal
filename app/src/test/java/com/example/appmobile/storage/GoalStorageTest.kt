package com.example.appmobile.storage

import com.example.appmobile.FinancialGoal
import com.example.appmobile.GoalCurrency
import com.example.appmobile.RecentDeposit
import com.example.appmobile.RecentDepositType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalStorageTest {

    @Test
    fun `deserialize returns empty list when json is invalid`() {
        val result = runCatching { GoalStorage.deserialize("not a json array") }

        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `serialize and deserialize goal with deposits`() {
        val deposits = mutableListOf(
            RecentDeposit(
                title = "Daily auto deposit",
                amount = 100,
                date = "2024-01-01",
                createdAt = 1704067200000,
                currencyCode = GoalCurrency.USD.code,
                type = RecentDepositType.DAILY
            ),
            RecentDeposit(
                title = "One-off",
                amount = 250,
                date = "2024-01-05",
                createdAt = 1704412800000,
                currencyCode = GoalCurrency.USD.code,
                type = RecentDepositType.EXTRA
            )
        )
        val goals = listOf(
            FinancialGoal(
                title = "Vacation",
                description = "Trip to mountains",
                savedAmount = 350,
                targetAmount = 1200,
                progress = 29,
                dailyContribution = 100,
                expectedDate = "2024-05-01",
                currencyCode = GoalCurrency.USD.code,
                recentDeposits = deposits
            )
        )

        val serialized = GoalStorage.serialize(goals)
        val restored = GoalStorage.deserialize(serialized)

        assertEquals(goals.size, restored.size)
        val restoredGoal = restored.single()
        assertEquals("Vacation", restoredGoal.title)
        assertEquals("Trip to mountains", restoredGoal.description)
        assertEquals(350, restoredGoal.savedAmount)
        assertEquals(1200, restoredGoal.targetAmount)
        assertEquals(29, restoredGoal.progress)
        assertEquals(100, restoredGoal.dailyContribution)
        assertEquals("2024-05-01", restoredGoal.expectedDate)
        assertEquals(GoalCurrency.USD.code, restoredGoal.currencyCode)
        assertEquals(2, restoredGoal.recentDeposits.size)
        assertEquals(RecentDepositType.DAILY, restoredGoal.recentDeposits[0].type)
        assertEquals(RecentDepositType.EXTRA, restoredGoal.recentDeposits[1].type)
    }
}

