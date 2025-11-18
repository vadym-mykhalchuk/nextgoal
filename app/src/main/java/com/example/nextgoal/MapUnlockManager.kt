package com.example.nextgoal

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
    private val PRIORITY_COUNTRY_CODES = listOf(
        "UKR",
        "USA",
        "CAN",
        "GBR",
        "DEU",
        "FRA",
        "ESP",
        "ITA",
        "NLD",
        "BEL",
        "LUX",
        "CHE",
        "AUT",
        "IRL",
        "PRT",
        "GRC",
        "SWE",
        "NOR",
        "DNK",
        "FIN",
        "ISL",
        "POL",
        "CZE",
        "SVK",
        "SVN",
        "HUN",
        "ROU",
        "BGR",
        "HRV",
        "EST",
        "LVA",
        "LTU",
        "MLT",
        "CYP",
        "AUS",
        "NZL",
        "JPN",
        "KOR",
        "SGP",
        "HKG",
        "ARE"
    )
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
        val hasGoals: Boolean,
        val unavailableCountryIds: Set<String>,
        val unlockCurrency: GoalCurrency
    )

    fun getUnlockPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(MAP_UNLOCK_PREFS, Context.MODE_PRIVATE)
    }

    fun calculateUnlockState(context: Context, goals: List<FinancialGoal>): MapUnlockState {
        val totalTarget = goals.fold(0L) { acc, goal ->
            acc + goal.targetAmount.coerceAtLeast(0).toLong()
        }
        val totalSavedByCurrency = GoalCurrency.values()
            .associateWith { 0L }
            .toMutableMap()
        goals.forEach { goal ->
            val amount = goal.savedAmount.coerceAtLeast(0).toLong()
            val currency = goal.currency
            totalSavedByCurrency[currency] = totalSavedByCurrency.getValue(currency) + amount
        }
        val unlockCurrency = selectUnlockCurrency(totalSavedByCurrency)
        val totalSaved = totalSavedByCurrency.getOrDefault(unlockCurrency, 0L)
        val hasGoals = goals.isNotEmpty()
        val availableCountries = getAvailableCountryIds(context)
        val countriesWithImages = availableCountries.filter { countryId ->
            MapCountryDefinitions.definitions[countryId]?.imageRes != null
        }
        val unavailableCountries = (availableCountries - countriesWithImages.toSet()).toSet()

        if (availableCountries.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = false,
                hasGoals = hasGoals,
                unavailableCountryIds = emptySet(),
                unlockCurrency = unlockCurrency
            )
        }

        if (countriesWithImages.isEmpty()) {
            return MapUnlockState(
                totalSaved = totalSaved,
                totalTarget = totalTarget,
                unlockableCountryIds = emptyList(),
                unlockedCountryIds = emptySet(),
                thresholdsByCountry = emptyMap(),
                nextUnlockRemaining = null,
                limitedAccess = false,
                hasGoals = hasGoals,
                unavailableCountryIds = unavailableCountries,
                unlockCurrency = unlockCurrency
            )
        }

        val unlockOrder = getCountryUnlockOrder(context, countriesWithImages)
        val maxUnlockable = countriesWithImages.size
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
                hasGoals = hasGoals,
                unavailableCountryIds = unavailableCountries,
                unlockCurrency = unlockCurrency
            )
        }

        val perCountryRequirement = getCountryUnlockRequirement(unlockCurrency)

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
            hasGoals = hasGoals,
            unavailableCountryIds = unavailableCountries,
            unlockCurrency = unlockCurrency
        )
    }

    private fun selectUnlockCurrency(totalsByCurrency: Map<GoalCurrency, Long>): GoalCurrency {
        if (totalsByCurrency.isEmpty()) return GoalCurrency.UAH

        return totalsByCurrency.maxByOrNull { (currency, total) ->
            val requirement = getCountryUnlockRequirement(currency)
            total.toDouble() / requirement
        }?.key ?: GoalCurrency.UAH
    }

    private fun getCountryUnlockRequirement(currency: GoalCurrency): Long {
        return when (currency) {
            GoalCurrency.USD, GoalCurrency.EUR -> 10L
            else -> STATIC_COUNTRY_UNLOCK_REQUIREMENT
        }
    }

    private fun getCountryUnlockOrder(
        context: Context,
        availableCountries: List<String>
    ): List<String> {
        val prefs = getUnlockPrefs(context)
        val stored = prefs.getString(MAP_UNLOCK_ORDER_KEY, null)
        val prioritizedCountries = buildPrioritizedCountryList(availableCountries)
        if (!stored.isNullOrBlank()) {
            val parsed = stored.split(",")
                .mapNotNull { it.trim().takeIf { trimmed -> trimmed.isNotEmpty() } }
                .map { it.uppercase(Locale.ROOT) }
            if (
                parsed.size == availableCountries.size &&
                parsed.containsAll(availableCountries) &&
                parsed.take(prioritizedCountries.size) == prioritizedCountries
            ) {
                return parsed
            }
        }

        val remainingCountries = availableCountries.filterNot { prioritizedCountries.contains(it) }
        val newOrder = prioritizedCountries + remainingCountries.shuffled()
        prefs.edit()
            .putString(MAP_UNLOCK_ORDER_KEY, newOrder.joinToString(","))
            .apply()
        return newOrder
    }

    private fun buildPrioritizedCountryList(availableCountries: List<String>): List<String> {
        val availableSet = availableCountries.toSet()
        return PRIORITY_COUNTRY_CODES.filter { availableSet.contains(it) }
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
