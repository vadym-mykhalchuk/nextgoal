package com.example.appmobile

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

object MapUnlockManager {

    const val EXTRA_HIGHLIGHT_COUNTRY = "extra_highlight_country"
    const val MAP_UNLOCK_PREFS = "map_unlock_prefs"
    const val MAP_UNLOCK_ORDER_KEY = "country_unlock_order"
    const val MAP_COUNTRY_VIEW_COUNT_PREFIX = "country_view_count"

    private const val SMALL_TOTAL_TARGET_THRESHOLD = 100_000L
    private const val LIMITED_UNLOCKABLE_COUNTRIES = 30
    private const val MIN_COUNTRY_UNLOCK_REQUIREMENT = 500L

    data class MapUnlockState(
        val totalSaved: Long,
        val totalTarget: Long,
        val unlockableCountryIds: List<String>,
        val unlockedCountryIds: Set<String>,
        val thresholdsByCountry: Map<String, Long>,
        val nextUnlockRemaining: Long?,
        val limitedAccess: Boolean
    )

    fun getUnlockPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(MAP_UNLOCK_PREFS, Context.MODE_PRIVATE)
    }

    fun calculateUnlockState(context: Context, goals: List<FinancialGoal>): MapUnlockState {
        val totalTarget = goals.fold(0L) { acc, goal ->
            acc + goal.targetAmount.coerceAtLeast(0).toLong()
        }
        val totalSaved = goals.fold(0L) { acc, goal ->
            acc + goal.savedAmount.coerceAtLeast(0).toLong()
        }
        val availableCountries = MapCountryDefinitions.definitions.keys.toList()
        if (totalTarget <= 0L || availableCountries.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = false
            )
        }

        val unlockOrder = getCountryUnlockOrder(context, availableCountries)
        val maxUnlockable = determineMaxUnlockableCountries(totalTarget, availableCountries.size)
        val unlockableIds = unlockOrder.take(maxUnlockable)
        if (unlockableIds.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = maxUnlockable < availableCountries.size
            )
        }

        val perCountryRequirement = ceil(totalTarget.toDouble() / maxUnlockable.toDouble())
            .toLong()
            .coerceAtLeast(MIN_COUNTRY_UNLOCK_REQUIREMENT)

        val thresholds = mutableMapOf<String, Long>()
        unlockableIds.forEachIndexed { index, countryId ->
            thresholds[countryId] = perCountryRequirement * (index + 1L)
        }

        val unlockedCountryIds = thresholds
            .filter { (_, requirement) -> totalSaved >= requirement }
            .keys
            .toSet()

        val nextThreshold = thresholds
            .values
            .filter { it > totalSaved }
            .minOrNull()

        val limitedAccess = maxUnlockable < availableCountries.size

        return MapUnlockState(
            totalSaved = totalSaved,
            totalTarget = totalTarget,
            unlockableCountryIds = unlockableIds,
            unlockedCountryIds = unlockedCountryIds,
            thresholdsByCountry = thresholds,
            nextUnlockRemaining = nextThreshold?.minus(totalSaved)?.coerceAtLeast(0L),
            limitedAccess = limitedAccess
        )
    }

    private fun determineMaxUnlockableCountries(totalTarget: Long, totalAvailable: Int): Int {
        if (totalTarget <= 0L || totalAvailable <= 0) return 0
        return if (totalTarget < SMALL_TOTAL_TARGET_THRESHOLD) {
            min(LIMITED_UNLOCKABLE_COUNTRIES, totalAvailable)
        } else {
            totalAvailable
        }
    }

    private fun getCountryUnlockOrder(
        context: Context,
        availableCountries: List<String>
    ): List<String> {
        val prefs = getUnlockPrefs(context)
        val stored = prefs.getString(MAP_UNLOCK_ORDER_KEY, null)
        if (!stored.isNullOrBlank()) {
            val parsed = stored.split(",")
                .mapNotNull { it.trim().takeIf { trimmed -> trimmed.isNotEmpty() } }
                .map { it.uppercase(Locale.ROOT) }
            if (parsed.size == availableCountries.size && parsed.containsAll(availableCountries)) {
                return parsed
            }
        }

        val newOrder = availableCountries.shuffled()
        prefs.edit()
            .putString(MAP_UNLOCK_ORDER_KEY, newOrder.joinToString(","))
            .apply()
        return newOrder
    }

    fun findNewlyUnlockedCountry(
        previousState: MapUnlockState?,
        newState: MapUnlockState
    ): String? {
        if (newState.unlockedCountryIds.isEmpty()) {
            return null
        }
        if (previousState == null) {
            return newState.unlockableCountryIds.firstOrNull { newState.unlockedCountryIds.contains(it) }
        }
        val newlyUnlocked = newState.unlockedCountryIds - previousState.unlockedCountryIds
        if (newlyUnlocked.isEmpty()) {
            return null
        }
        return newState.unlockableCountryIds.firstOrNull { newlyUnlocked.contains(it) }
            ?: newlyUnlocked.firstOrNull()
    }
}
