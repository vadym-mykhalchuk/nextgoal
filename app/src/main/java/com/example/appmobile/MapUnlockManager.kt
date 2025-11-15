package com.example.appmobile

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

object MapUnlockManager {

    const val EXTRA_HIGHLIGHT_COUNTRY = "extra_highlight_country"
    const val MAP_UNLOCK_PREFS = "map_unlock_prefs"
    const val MAP_UNLOCK_ORDER_KEY = "country_unlock_order"
    const val MAP_COUNTRY_VIEW_COUNT_PREFIX = "country_view_count"

    private const val STATIC_COUNTRY_UNLOCK_REQUIREMENT = 500L
    @Volatile
    private var cachedCountryIds: List<String>? = null

    data class MapUnlockState(
        val totalSaved: Long,
        val totalTarget: Long,
        val unlockableCountryIds: List<String>,
        val unlockedCountryIds: Set<String>,
        val thresholdsByCountry: Map<String, Long>,
        val nextUnlockRemaining: Long?,
        val limitedAccess: Boolean,
        val hasGoals: Boolean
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
        val hasGoals = goals.isNotEmpty()
        val availableCountries = getAvailableCountryIds(context)
        if (availableCountries.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = false,
                hasGoals = hasGoals
            )
        }

        val unlockOrder = getCountryUnlockOrder(context, availableCountries)
        val maxUnlockable = availableCountries.size
        val unlockableIds = unlockOrder.take(maxUnlockable)
        if (unlockableIds.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = false,
                hasGoals = hasGoals
            )
        }

        val perCountryRequirement = STATIC_COUNTRY_UNLOCK_REQUIREMENT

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

        return MapUnlockState(
            totalSaved = totalSaved,
            totalTarget = totalTarget,
            unlockableCountryIds = unlockableIds,
            unlockedCountryIds = unlockedCountryIds,
            thresholdsByCountry = thresholds,
            nextUnlockRemaining = nextThreshold?.minus(totalSaved)?.coerceAtLeast(0L),
            limitedAccess = false,
            hasGoals = hasGoals
        )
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

    internal fun getAvailableCountryIds(context: Context): List<String> {
        cachedCountryIds?.let { return it }

        val geoJsonText = context.resources.openRawResource(R.raw.countries)
            .bufferedReader()
            .use { it.readText() }

        val featureCollection = JSONObject(geoJsonText)
        val features = featureCollection.optJSONArray("features") ?: JSONArray()

        val parsedIds = mutableListOf<String>()
        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val id = feature.optString("id", "").trim()
            if (id.isNotEmpty()) {
                parsedIds.add(id.uppercase(Locale.ROOT))
            }
        }

        val distinctIds = parsedIds.distinct()
        cachedCountryIds = distinctIds
        return distinctIds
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
