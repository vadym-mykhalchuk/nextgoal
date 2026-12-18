package com.nextgoal.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MapUnlockManagerTest {

    @Test
    fun calculateUnlockState_usesStaticPerCountryRequirement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MapUnlockManager.getUnlockPrefs(context)
        prefs.edit().clear().apply()

        val availableCountries = MapUnlockManager.getAvailableCountryIds(context)

        val goals = List(3) { index ->
            FinancialGoal(
                title = "Goal ${index + 1}",
                description = "",
                savedAmount = Int.MAX_VALUE / 2,
                targetAmount = Int.MAX_VALUE,
                progress = 0,
                dailyContribution = 0,
                expectedDate = ""
            )
        }

        val unlockState = MapUnlockManager.calculateUnlockState(context, goals)

        val expectedTotalTarget = goals.fold(0L) { acc, goal ->
            acc + goal.targetAmount.coerceAtLeast(0).toLong()
        }
        val expectedTotalSaved = goals.fold(0L) { acc, goal ->
            acc + goal.savedAmount.coerceAtLeast(0).toLong()
        }
        val unlockableCountries = availableCountries.filter { countryId ->
            MapCountryDefinitions.definitions[countryId]?.imageRes != null
        }
        val totalUnlockable = unlockableCountries.size
        val perCountryRequirement = 500L
        val expectedLastThreshold = perCountryRequirement * totalUnlockable.toLong()
        val prioritizedCountries = listOf("UKR")
            .filter { unlockableCountries.contains(it) }

        assertEquals(expectedTotalTarget, unlockState.totalTarget)
        assertEquals(expectedTotalSaved, unlockState.totalSaved)
        assertEquals(GoalCurrency.UAH, unlockState.unlockCurrency)
        assertEquals(totalUnlockable, unlockState.unlockableCountryIds.size)
        assertEquals(prioritizedCountries, unlockState.unlockableCountryIds.take(prioritizedCountries.size))
        assertEquals(perCountryRequirement, unlockState.thresholdsByCountry.getValue(unlockState.unlockableCountryIds.first()))
        assertEquals(expectedLastThreshold, unlockState.thresholdsByCountry.getValue(unlockState.unlockableCountryIds.last()))
        assertEquals(totalUnlockable, unlockState.unlockedCountryIds.size)
        assertTrue(unlockState.nextUnlockRemaining == null)
        assertEquals(false, unlockState.limitedAccess)
        assertEquals(true, unlockState.hasGoals)
    }

    @Test
    fun calculateUnlockState_supportsUsdAndEurThresholds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MapUnlockManager.getUnlockPrefs(context)
        prefs.edit().clear().apply()

        val availableCountries = MapUnlockManager.getAvailableCountryIds(context)

        val goals = listOf(
            FinancialGoal(
                title = "Dollar goal",
                description = "",
                savedAmount = 15,
                targetAmount = 50,
                progress = 0,
                dailyContribution = 0,
                expectedDate = "",
                currencyCode = GoalCurrency.USD.code
            ),
            FinancialGoal(
                title = "Euro goal",
                description = "",
                savedAmount = 5,
                targetAmount = 30,
                progress = 0,
                dailyContribution = 0,
                expectedDate = "",
                currencyCode = GoalCurrency.EUR.code
            )
        )

        val unlockState = MapUnlockManager.calculateUnlockState(context, goals)

        val unlockableCountries = availableCountries.filter { countryId ->
            MapCountryDefinitions.definitions[countryId]?.imageRes != null
        }
        val perCountryRequirement = 10L
        assertEquals(GoalCurrency.USD, unlockState.unlockCurrency)
        assertEquals(goals.first().targetAmount + goals.last().targetAmount.toLong(), unlockState.totalTarget)
        assertEquals(15L, unlockState.totalSaved)
        assertEquals(perCountryRequirement, unlockState.thresholdsByCountry.getValue(unlockState.unlockableCountryIds.first()))
        assertEquals(unlockableCountries.size, unlockState.unlockableCountryIds.size)
        assertEquals(1, unlockState.unlockedCountryIds.size)
        assertEquals(5L, unlockState.nextUnlockRemaining)
    }
}
