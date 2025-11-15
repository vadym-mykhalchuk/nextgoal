package com.example.appmobile

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.min

object MapUnlockManager {

    const val EXTRA_HIGHLIGHT_COUNTRY = "extra_highlight_country"
    const val MAP_UNLOCK_PREFS = "map_unlock_prefs"
    const val MAP_UNLOCK_ORDER_KEY = "country_unlock_order"
    const val MAP_COUNTRY_VIEW_COUNT_PREFIX = "country_view_count"

    private const val SMALL_TOTAL_TARGET_THRESHOLD = 100_000
    private const val LIMITED_UNLOCKABLE_COUNTRIES = 30
    private const val MIN_COUNTRY_UNLOCK_REQUIREMENT = 500

    data class MapUnlockState(
        val totalSaved: Int,
        val totalTarget: Int,
        val unlockableCountryIds: List<String>,
        val unlockedCountryIds: Set<String>,
        val thresholdsByCountry: Map<String, Int>,
        val nextUnlockRemaining: Int?,
        val limitedAccess: Boolean
    )

    fun getUnlockPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(MAP_UNLOCK_PREFS, Context.MODE_PRIVATE)
    }

    fun calculateUnlockState(context: Context, goals: List<FinancialGoal>): MapUnlockState {
        val totalTarget = goals.sumOf { it.targetAmount.coerceAtLeast(0) }
        val totalSaved = goals.sumOf { it.savedAmount.coerceAtLeast(0) }
        val availableCountries = MapCountryDefinitions.definitions.keys.toList()
        if (totalTarget <= 0 || availableCountries.isEmpty()) {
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

        val thresholds = mutableMapOf<String, Int>()
        var previousThreshold = 0
        unlockableIds.forEachIndexed { index, countryId ->
            val baseThreshold = ((index + 1) * totalTarget + maxUnlockable - 1) / maxUnlockable
            val minStepThresholdCandidate = previousThreshold + MIN_COUNTRY_UNLOCK_REQUIREMENT
            val enforceableThreshold = if (minStepThresholdCandidate <= totalTarget) {
                minStepThresholdCandidate
            } else {
                previousThreshold
            }
            val threshold = maxOf(baseThreshold, enforceableThreshold, previousThreshold)
            thresholds[countryId] = threshold
            previousThreshold = threshold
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
            nextUnlockRemaining = when {
                thresholds.isEmpty() -> null
                nextThreshold != null -> nextThreshold.minus(totalSaved).coerceAtLeast(0)
                else -> 0
            },
            limitedAccess = limitedAccess
        )
    }

    private fun determineMaxUnlockableCountries(totalTarget: Int, totalAvailable: Int): Int {
        if (totalTarget <= 0 || totalAvailable <= 0) return 0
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
