package com.example.appmobile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class MapUnlockManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val availableCountries = MapCountryDefinitions.definitions.keys.toList()
        val prefs = MapUnlockManager.getUnlockPrefs(context)
        prefs.edit().clear().commit()
        prefs.edit()
            .putString(
                MapUnlockManager.MAP_UNLOCK_ORDER_KEY,
                availableCountries.joinToString(",")
            )
            .commit()
    }

    @Test
    fun `small total target unlocks all countries at goal total`() {
        val goals = listOf(
            FinancialGoal(
                title = "Trip",
                description = "",
                savedAmount = 100,
                targetAmount = 100,
                progress = 0,
                dailyContribution = 0,
                expectedDate = ""
            )
        )

        val unlockState = MapUnlockManager.calculateUnlockState(context, goals)

        assertEquals(100, unlockState.totalTarget)
        assertEquals(unlockState.unlockableCountryIds.toSet(), unlockState.unlockedCountryIds)
        assertEquals(0, unlockState.nextUnlockRemaining)
        assertEquals(100, unlockState.thresholdsByCountry.values.maxOrNull())
    }

    @Test
    fun `next unlock remaining reflects cumulative thresholds for small totals`() {
        val goals = listOf(
            FinancialGoal(
                title = "Trip",
                description = "",
                savedAmount = 90,
                targetAmount = 100,
                progress = 0,
                dailyContribution = 0,
                expectedDate = ""
            )
        )

        val unlockState = MapUnlockManager.calculateUnlockState(context, goals)

        assertTrue(unlockState.unlockedCountryIds.size < unlockState.unlockableCountryIds.size)
        assertEquals(10, unlockState.nextUnlockRemaining)
        assertEquals(100, unlockState.thresholdsByCountry.values.maxOrNull())
    }
}
