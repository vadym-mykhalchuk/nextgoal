package com.example.appmobile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
        val totalAvailable = availableCountries.size
        val perCountryRequirement = 500L
        val expectedLastThreshold = perCountryRequirement * totalAvailable.toLong()
        val prioritizedCountries = listOf("UKR")
            .filter { availableCountries.contains(it) }

        assertEquals(expectedTotalTarget, unlockState.totalTarget)
        assertEquals(expectedTotalSaved, unlockState.totalSaved)
        assertEquals(totalAvailable, unlockState.unlockableCountryIds.size)
        assertEquals(prioritizedCountries, unlockState.unlockableCountryIds.take(prioritizedCountries.size))
        assertEquals(perCountryRequirement, unlockState.thresholdsByCountry.getValue(unlockState.unlockableCountryIds.first()))
        assertEquals(expectedLastThreshold, unlockState.thresholdsByCountry.getValue(unlockState.unlockableCountryIds.last()))
        assertEquals(totalAvailable, unlockState.unlockedCountryIds.size)
        assertTrue(unlockState.nextUnlockRemaining == null)
        assertEquals(false, unlockState.limitedAccess)
        assertEquals(true, unlockState.hasGoals)
    }
}
