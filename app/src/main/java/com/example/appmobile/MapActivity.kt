package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.example.appmobile.databinding.ItemCountryFactBinding
import com.example.appmobile.storage.GoalStorage
import com.example.appmobile.ui.CountryMapView
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding
    private val numberFormatter: NumberFormat by lazy {
        NumberFormat.getIntegerInstance(Locale.getDefault())
    }
    private val mapUnlockPrefs by lazy {
        getSharedPreferences(MAP_UNLOCK_PREFS, MODE_PRIVATE)
    }
    private var currentUnlockState: MapUnlockState? = null

    private data class CountryInfo(
        val title: String,
        val facts: List<String>,
        val imageResId: Int? = null
    )

    private data class CountryInfoDefinition(
        val titleRes: Int,
        val descriptionRes: Int,
        val imageRes: Int? = null
    )

    private data class MapUnlockState(
        val totalSaved: Int,
        val totalTarget: Int,
        val unlockableCountryIds: List<String>,
        val unlockedCountryIds: Set<String>,
        val thresholdsByCountry: Map<String, Int>,
        val nextUnlockRemaining: Int?,
        val limitedAccess: Boolean
    )

    private val countryInfoDefinitions = mapOf(
        "AFG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_afghanistan,
            descriptionRes = R.string.map_country_info_description_afghanistan
        ),
        "AGO" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_angola,
            descriptionRes = R.string.map_country_info_description_angola
        ),
        "ALB" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_albania,
            descriptionRes = R.string.map_country_info_description_albania
        ),
        "ARE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_united_arab_emirates,
            descriptionRes = R.string.map_country_info_description_united_arab_emirates
        ),
        "ARG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_argentina,
            descriptionRes = R.string.map_country_info_description_argentina
        ),
        "ARM" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_armenia,
            descriptionRes = R.string.map_country_info_description_armenia
        ),
        "ATA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_antarctica,
            descriptionRes = R.string.map_country_info_description_antarctica
        ),
        "ATF" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_french_southern_and_antarctic_lands,
            descriptionRes = R.string.map_country_info_description_french_southern_and_antarctic_lands
        ),
        "AUS" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_australia,
            descriptionRes = R.string.map_country_info_description_australia
        ),
        "AUT" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_austria,
            descriptionRes = R.string.map_country_info_description_austria
        ),
        "AZE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_azerbaijan,
            descriptionRes = R.string.map_country_info_description_azerbaijan
        ),
        "BDI" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_burundi,
            descriptionRes = R.string.map_country_info_description_burundi
        ),
        "BEL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_belgium,
            descriptionRes = R.string.map_country_info_description_belgium
        ),
        "BEN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_benin,
            descriptionRes = R.string.map_country_info_description_benin
        ),
        "BFA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_burkina_faso,
            descriptionRes = R.string.map_country_info_description_burkina_faso
        ),
        "BGR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_bulgaria,
            descriptionRes = R.string.map_country_info_description_bulgaria
        ),
        "COL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_colombia,
            descriptionRes = R.string.map_country_info_description_colombia,
            imageRes = R.drawable.san_jose_galleon
        ),
        "CHN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_china,
            descriptionRes = R.string.map_country_info_description_china,
            imageRes = R.drawable.terracotta_army
        ),
        "FRA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_france,
            descriptionRes = R.string.map_country_info_description_france
        ),
        "GBR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_united_kingdom,
            descriptionRes = R.string.map_country_info_description_united_kingdom,
            imageRes = R.drawable.staffordshire_hoard
        ),
        "GRC" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_greece,
            descriptionRes = R.string.map_country_info_description_greece,
            imageRes = R.drawable.atreus_treasury
        ),
        "EGY" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_egypt,
            descriptionRes = R.string.map_country_info_description_egypt,
            imageRes = R.drawable.tutankhamun_mask
        ),
        "IND" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_india,
            descriptionRes = R.string.map_country_info_description_india,
            imageRes = R.drawable.shiva_temple_treasure
        ),
        "NLD" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_netherlands,
            descriptionRes = R.string.map_country_info_description_netherlands,
            imageRes = R.drawable.dutch_treasure
        ),
        "POL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_poland,
            descriptionRes = R.string.map_country_info_description_poland
        ),
        "PRT" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_portugal,
            descriptionRes = R.string.map_country_info_description_portugal
        ),
        "SWE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_sweden,
            descriptionRes = R.string.map_country_info_description_sweden,
            imageRes = R.drawable.swedish_treasure
        ),
        "TUR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_turkey,
            descriptionRes = R.string.map_country_info_description_turkey,
            imageRes = R.drawable.troy_priams_treasure
        ),
        "UKR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_ukraine,
            descriptionRes = R.string.map_country_info_description_ukraine
        )
    )

    private companion object {
        private const val MAP_UNLOCK_PREFS = "map_unlock_prefs"
        private const val MAP_UNLOCK_ORDER_KEY = "country_unlock_order"
        private const val MAP_COUNTRY_VIEW_COUNT_PREFIX = "country_view_count"
        private const val SMALL_TOTAL_TARGET_THRESHOLD = 100_000
        private const val LIMITED_UNLOCKABLE_COUNTRIES = 30
        private const val MIN_COUNTRY_UNLOCK_REQUIREMENT = 500
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.countryMap.loadCountryFromGeoJson(R.raw.countries)
        binding.countryMap.setOnFeatureClickListener { feature ->
            if (feature == null) {
                hideCountryInfo()
            } else {
                showCountryInfo(feature)
            }
        }

        binding.countryInfoClose.setOnClickListener { hideCountryInfo() }
        binding.countryInfoAction.setOnClickListener { hideCountryInfo() }

        setupBottomNavigation()
        updateMapProgress()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        hideCountryInfo()
        updateMapProgress()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_planner -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_map -> true

                R.id.nav_insights -> {
                    startActivity(Intent(this, InsightsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }

                else -> false
            }
        }
    }

    private fun showCountryInfo(feature: CountryMapView.Feature) {
        val isoCode = feature.id?.uppercase(Locale.ROOT)
        val isUnlocked = isoCode != null && currentUnlockState?.unlockedCountryIds?.contains(isoCode) == true

        if (!isUnlocked) {
            showLockedCountryInfo(isoCode)
            return
        }

        val info = buildCountryInfo(feature, isoCode)
        registerCountryView(isoCode)
        renderCountryInfo(info)
    }

    private fun renderCountryInfo(info: CountryInfo) {
        binding.countryInfoTitle.text = info.title
        renderCountryFacts(info.facts)
        if (info.imageResId != null) {
            binding.countryInfoImage.setImageResource(info.imageResId)
            binding.countryInfoImage.isVisible = true
        } else {
            binding.countryInfoImage.isVisible = false
        }
        binding.countryInfoAction.setText(R.string.map_country_info_action_acknowledge)
        binding.countryInfoAction.setOnClickListener { hideCountryInfo() }
        binding.countryInfoCard.isVisible = true
        binding.countryMap.interactionsEnabled = false
    }

    private fun showLockedCountryInfo(isoCode: String?) {
        val unlockState = currentUnlockState
        val countryName = isoCode?.let { getCountryDisplayName(it) }
            ?: getString(R.string.map_country_info_unknown_title)
        val description = when {
            unlockState == null || unlockState.totalTarget <= 0 -> {
                getString(R.string.map_locked_country_message_no_goals)
            }

            isoCode != null && unlockState.thresholdsByCountry.containsKey(isoCode) -> {
                val requirement = unlockState.thresholdsByCountry.getValue(isoCode)
                val remaining = (requirement - unlockState.totalSaved).coerceAtLeast(0)
                getString(
                    R.string.map_locked_country_message_amount,
                    formatNumber(remaining)
                )
            }

            unlockState.limitedAccess -> {
                getString(R.string.map_locked_country_message_limit)
            }

            else -> getString(R.string.map_locked_country_message_no_goals)
        }

        binding.countryInfoTitle.text = getString(R.string.map_locked_country_title, countryName)
        renderCountryFacts(listOf(description))
        binding.countryInfoImage.isVisible = false
        binding.countryInfoAction.setText(R.string.map_locked_country_action)
        binding.countryInfoAction.setOnClickListener {
            hideCountryInfo()
            binding.bottomNavigation.selectedItemId = R.id.nav_planner
            startActivity(Intent(this, MainActivity::class.java))
            overridePendingTransition(0, 0)
        }
        binding.countryInfoCard.isVisible = true
        binding.countryMap.interactionsEnabled = false
    }

    private fun buildCountryInfo(
        feature: CountryMapView.Feature,
        isoCode: String?
    ): CountryInfo {
        val definition = isoCode?.let { countryInfoDefinitions[it] }
        if (definition != null) {
            return CountryInfo(
                title = getString(definition.titleRes),
                facts = parseFacts(getString(definition.descriptionRes)),
                imageResId = definition.imageRes
            )
        }

        val title = isoCode?.let { getCountryDisplayName(it) }
            ?: feature.name
            ?: getString(R.string.map_country_info_unknown_title)

        return CountryInfo(
            title = title,
            facts = parseFacts(getString(R.string.map_country_info_description_generic))
        )
    }

    private fun renderCountryFacts(facts: List<String>) {
        val container = binding.countryInfoFactsContainer
        container.removeAllViews()
        val entries = facts.ifEmpty {
            listOf(getString(R.string.map_country_info_description_generic))
        }
        entries.forEachIndexed { index, fact ->
            val factBinding = ItemCountryFactBinding.inflate(layoutInflater, container, false)
            factBinding.factIndex.text = getString(R.string.map_country_fact_index_format, index + 1)
            factBinding.factText.text = fact
            container.addView(factBinding.root)
        }
        binding.countryInfoFactsScroll.post {
            binding.countryInfoFactsScroll.scrollTo(0, 0)
        }
    }

    private fun parseFacts(rawText: String): List<String> {
        return rawText
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun getCountryDisplayName(isoCode: String): String {
        val definition = countryInfoDefinitions[isoCode]
        if (definition != null) {
            return getString(definition.titleRes)
        }
        val nameResId = resources.getIdentifier(
            "map_country_name_${isoCode.lowercase(Locale.ROOT)}",
            "string",
            packageName
        )
        return if (nameResId != 0) {
            getString(nameResId)
        } else {
            getString(R.string.map_country_info_unknown_title)
        }
    }

    private fun updateMapProgress() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val goals = GoalStorage.loadGoals(sharedPreferences)
        val unlockState = calculateUnlockState(goals)
        currentUnlockState = unlockState
        updateMapStyles(unlockState)
        updateMapSubtitle(unlockState)
    }

    private fun calculateUnlockState(goals: List<FinancialGoal>): MapUnlockState {
        val totalTarget = goals.sumOf { it.targetAmount.coerceAtLeast(0) }
        val totalSaved = goals.sumOf { it.savedAmount.coerceAtLeast(0) }
        val availableCountries = countryInfoDefinitions.keys.toList()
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

        val unlockOrder = getCountryUnlockOrder(availableCountries)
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
            .toInt()
            .coerceAtLeast(MIN_COUNTRY_UNLOCK_REQUIREMENT)

        val thresholds = mutableMapOf<String, Int>()
        unlockableIds.forEachIndexed { index, countryId ->
            thresholds[countryId] = perCountryRequirement * (index + 1)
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
            nextUnlockRemaining = nextThreshold?.minus(totalSaved)?.coerceAtLeast(0),
            limitedAccess = limitedAccess
        )
    }

    private fun determineMaxUnlockableCountries(
        totalTarget: Int,
        totalAvailable: Int
    ): Int {
        if (totalTarget <= 0 || totalAvailable <= 0) return 0
        return if (totalTarget < SMALL_TOTAL_TARGET_THRESHOLD) {
            min(LIMITED_UNLOCKABLE_COUNTRIES, totalAvailable)
        } else {
            totalAvailable
        }
    }

    private fun getCountryUnlockOrder(availableCountries: List<String>): List<String> {
        val stored = mapUnlockPrefs.getString(MAP_UNLOCK_ORDER_KEY, null)
        if (!stored.isNullOrBlank()) {
            val parsed = stored.split(",")
                .mapNotNull { it.trim().takeIf { trimmed -> trimmed.isNotEmpty() } }
                .map { it.uppercase(Locale.ROOT) }
            if (parsed.size == availableCountries.size && parsed.containsAll(availableCountries)) {
                return parsed
            }
        }

        val newOrder = availableCountries.shuffled()
        mapUnlockPrefs.edit()
            .putString(MAP_UNLOCK_ORDER_KEY, newOrder.joinToString(","))
            .apply()
        return newOrder
    }

    private fun updateMapStyles(unlockState: MapUnlockState) {
        val unlockedFill = ContextCompat.getColor(this, R.color.map_unlocked_fill)
        val unlockedStroke = ContextCompat.getColor(this, R.color.map_unlocked_stroke)
        val revisitedFill = ContextCompat.getColor(this, R.color.map_revisited_fill)
        val revisitedStroke = ContextCompat.getColor(this, R.color.map_revisited_stroke)
        val styles = unlockState.unlockedCountryIds.associateWith { isoCode ->
            if (hasCountryBeenRevisited(isoCode)) {
                CountryMapView.FeatureStyle(
                    fillColor = revisitedFill,
                    strokeColor = revisitedStroke
                )
            } else {
                CountryMapView.FeatureStyle(
                    fillColor = unlockedFill,
                    strokeColor = unlockedStroke
                )
            }
        }
        binding.countryMap.setFeatureStyles(styles)
    }

    private fun updateMapSubtitle(unlockState: MapUnlockState) {
        val unlocked = unlockState.unlockedCountryIds.size
        val unlockable = unlockState.unlockableCountryIds.size
        val subtitle = when {
            unlockState.totalTarget <= 0 || unlockable == 0 -> {
                getString(R.string.map_progress_empty)
            }

            unlocked >= unlockable && unlockable > 0 -> {
                if (unlockState.limitedAccess) {
                    getString(
                        R.string.map_progress_all_unlocked_limited,
                        unlocked,
                        countryInfoDefinitions.size
                    )
                } else {
                    getString(R.string.map_progress_all_unlocked, unlocked)
                }
            }

            unlockState.nextUnlockRemaining != null -> {
                val formatted = formatNumber(unlockState.nextUnlockRemaining)
                if (unlockState.limitedAccess) {
                    getString(
                        R.string.map_progress_summary_locked_limited,
                        unlocked,
                        unlockable,
                        formatted
                    )
                } else {
                    getString(
                        R.string.map_progress_summary_locked,
                        unlocked,
                        unlockable,
                        formatted
                    )
                }
            }

            else -> getString(R.string.map_progress_empty)
        }

        binding.mapSubtitle.text = subtitle
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)

    private fun hideCountryInfo() {
        binding.countryInfoCard.isVisible = false
        binding.countryMap.interactionsEnabled = true
    }

    private fun registerCountryView(isoCode: String?) {
        if (isoCode.isNullOrBlank()) return
        val key = getCountryViewCountKey(isoCode)
        val current = mapUnlockPrefs.getInt(key, 0)
        mapUnlockPrefs.edit()
            .putInt(key, current + 1)
            .apply()
        currentUnlockState?.let { updateMapStyles(it) }
    }

    private fun hasCountryBeenRevisited(isoCode: String): Boolean {
        val key = getCountryViewCountKey(isoCode)
        return mapUnlockPrefs.getInt(key, 0) >= 2
    }

    private fun getCountryViewCountKey(isoCode: String): String {
        val normalized = isoCode.uppercase(Locale.ROOT)
        return "${MAP_COUNTRY_VIEW_COUNT_PREFIX}_$normalized"
    }
}
