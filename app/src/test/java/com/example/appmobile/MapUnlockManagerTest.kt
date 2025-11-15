package com.example.appmobile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapUnlockManagerTest {

    @Test
    fun calculateUnlockState_handlesLargeTotalsWithoutOverflow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MapUnlockManager.getUnlockPrefs(context)
        prefs.edit().clear().apply()

        val availableCountries = MapCountryDefinitions.definitions.keys.toList()
        prefs.edit()
            .putString(MapUnlockManager.MAP_UNLOCK_ORDER_KEY, availableCountries.joinToString(","))
            .apply()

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
        val perCountryRequirement = ceil(expectedTotalTarget.toDouble() / totalAvailable.toDouble())
            .toLong()
            .coerceAtLeast(500L)
        val unlockedCount = expectedTotalSaved / perCountryRequirement
        assertTrue(unlockedCount < totalAvailable.toLong())
        val nextThreshold = (unlockedCount + 1) * perCountryRequirement
        val expectedNextRemaining = (nextThreshold - expectedTotalSaved).coerceAtLeast(0L)

        assertEquals(expectedTotalTarget, unlockState.totalTarget)
        assertEquals(expectedTotalSaved, unlockState.totalSaved)
        assertEquals(totalAvailable, unlockState.unlockableCountryIds.size)
        val firstCountry = unlockState.unlockableCountryIds.first()
        val lastCountry = unlockState.unlockableCountryIds.last()
        val expectedLastThreshold = perCountryRequirement * totalAvailable.toLong()
        assertEquals(perCountryRequirement, unlockState.thresholdsByCountry.getValue(firstCountry))
        assertEquals(expectedLastThreshold, unlockState.thresholdsByCountry.getValue(lastCountry))
        assertTrue(unlockState.thresholdsByCountry.values.maxOrNull()!! > Int.MAX_VALUE)
        assertNotNull(unlockState.nextUnlockRemaining)
        assertEquals(expectedNextRemaining, unlockState.nextUnlockRemaining)
    }
}
