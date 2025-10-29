package com.example.appmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialGoalTest {

    @Test
    fun `fromString parses pipe separated values correctly`() {
        val serialized = listOf(
            "Trip to Alps",
            "Ski vacation",
            "5000",
            "10000",
            "50",
            "200",
            "2025-12-31",
            GoalCurrency.EUR.code
        ).joinToString("|")

        val goal = FinancialGoal.fromString(serialized)

        assertEquals("Trip to Alps", goal.title)
        assertEquals("Ski vacation", goal.description)
        assertEquals(5000, goal.savedAmount)
        assertEquals(10000, goal.targetAmount)
        assertEquals(50, goal.progress)
        assertEquals(200, goal.dailyContribution)
        assertEquals("2025-12-31", goal.expectedDate)
        assertEquals(GoalCurrency.EUR.code, goal.currencyCode)
    }

    @Test
    fun `fromString falls back to defaults when values are missing`() {
        val serialized = "Emergency fund,1500,3000"

        val goal = FinancialGoal.fromString(serialized)

        assertEquals("Emergency fund", goal.title)
        assertEquals("", goal.description)
        assertEquals(1500, goal.savedAmount)
        assertEquals(3000, goal.targetAmount)
        assertEquals(0, goal.progress)
        assertEquals(0, goal.dailyContribution)
        assertEquals("", goal.expectedDate)
        assertTrue(goal.recentDeposits.isEmpty())
    }
}

