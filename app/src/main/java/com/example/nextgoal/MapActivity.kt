package com.nextgoal.app

import android.content.Intent
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nextgoal.app.databinding.ActivityMapBinding
import com.nextgoal.app.databinding.ItemCountryFactBinding
import com.nextgoal.app.storage.GoalStorage
import com.nextgoal.app.ui.CountryMapView
import java.text.NumberFormat
import java.util.Locale

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding
    private val numberFormatter: NumberFormat by lazy {
        NumberFormat.getIntegerInstance(Locale.getDefault())
    }
    private val goalPrefs by lazy {
        getSharedPreferences(GOAL_PREFS_NAME, MODE_PRIVATE)
    }
    private var currentUnlockState: MapUnlockManager.MapUnlockState? = null
    private var pendingHighlightCountry: String? = null
    private var currentCountryImageResIds: List<Int> = emptyList()
    private var currentCountryImageIndex: Int = 0
    private var isCountryImageAnimating: Boolean = false

    private data class CountryInfo(
        val title: String,
        val facts: List<String>,
        val imageResIds: List<Int> = emptyList()
    )

    private companion object {
        private const val MAP_COUNTRY_VIEW_COUNT_PREFIX = MapUnlockManager.MAP_COUNTRY_VIEW_COUNT_PREFIX
        private const val REVISIT_COLOR_THRESHOLD = 1
        private const val GOAL_PREFS_NAME = "goal_prefs"
        private const val MAP_INSTRUCTIONS_SHOWN_KEY = "map_instructions_shown"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupBannerAds(binding.adContainer)
        pendingHighlightCountry = intent.getStringExtra(MapUnlockManager.EXTRA_HIGHLIGHT_COUNTRY)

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
        binding.mapInfoButton.setOnClickListener { showMapInstructionsDialog() }

        setupBottomNavigation()
        updateMapProgress()
        maybeShowMapInstructions()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        hideCountryInfo()
        updateMapProgress()
        maybeShowPendingHighlight()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) {
            setIntent(intent)
            pendingHighlightCountry = intent.getStringExtra(MapUnlockManager.EXTRA_HIGHLIGHT_COUNTRY)
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_planner -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_map -> true

                R.id.nav_insights -> {
                    startActivity(Intent(this, InsightsActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
                    overridePendingTransition(0, 0)
                    true
                }

                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    })
                    overridePendingTransition(0, 0)
                    true
                }

                else -> false
            }
        }
    }

    private fun showCountryInfo(feature: CountryMapView.Feature) {
        val isoCode = feature.id?.uppercase(Locale.ROOT)
        if (isoCode != null && currentUnlockState?.unavailableCountryIds?.contains(isoCode) == true) {
            hideCountryInfo()
            return
        }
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
        currentCountryImageResIds = info.imageResIds
        currentCountryImageIndex = 0
        renderCountryImages()
        binding.countryInfoAction.setText(R.string.map_country_info_action_acknowledge)
        binding.countryInfoAction.setOnClickListener { hideCountryInfo() }
        binding.countryInfoCard.isVisible = true
        binding.countryMap.interactionsEnabled = false
    }

    private fun showLockedCountryInfo(isoCode: String?) {
        val unlockState = currentUnlockState
        val countryName = isoCode?.let { MapCountryDefinitions.getCountryName(this, it) }
            ?: getString(R.string.map_country_info_unknown_title)
        val description = when {
            unlockState == null || !unlockState.hasGoals -> {
                getString(R.string.map_locked_country_message_no_goals)
            }

            isoCode != null && unlockState.thresholdsByCountry.containsKey(isoCode) -> {
                val requirement = unlockState.thresholdsByCountry.getValue(isoCode)
                val remaining = (requirement - unlockState.totalSaved).coerceAtLeast(0L)
                getString(
                    R.string.map_locked_country_message_amount,
                    formatAmount(remaining, unlockState.unlockCurrency)
                )
            }

            unlockState.limitedAccess -> {
                getString(R.string.map_locked_country_message_limit)
            }

            else -> getString(R.string.map_locked_country_message_no_goals)
        }

        binding.countryInfoTitle.text = getString(R.string.map_locked_country_title, countryName)
        renderCountryFacts(listOf(description))
        currentCountryImageResIds = emptyList()
        currentCountryImageIndex = 0
        renderCountryImages()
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
        val normalizedIso = isoCode?.uppercase(Locale.ROOT)
        if (normalizedIso != null) {
            MapCountryDefinitions.definitions[normalizedIso]?.let { definition ->
                return CountryInfo(
                    title = getString(definition.titleRes),
                    facts = parseFacts(getString(definition.descriptionRes)),
                    imageResIds = listOfNotNull(definition.imageRes, definition.secondaryImageRes)
                )
            }
        }

        val title = normalizedIso?.let { MapCountryDefinitions.getCountryDisplayName(this, it) }
            ?: feature.name
            ?: getString(R.string.map_country_info_unknown_title)

        return CountryInfo(
            title = title,
            facts = parseFacts(getString(R.string.map_country_info_description_generic))
        )
    }

    private fun buildCountryInfo(isoCode: String): CountryInfo {
        val normalizedIso = isoCode.uppercase(Locale.ROOT)
        val definition = MapCountryDefinitions.definitions[normalizedIso]
        if (definition != null) {
            return CountryInfo(
                title = getString(definition.titleRes),
                facts = parseFacts(getString(definition.descriptionRes)),
                imageResIds = listOfNotNull(definition.imageRes, definition.secondaryImageRes)
            )
        }
        val title = MapCountryDefinitions.getCountryDisplayName(this, normalizedIso)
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

    private fun renderCountryImages() {
        val images = currentCountryImageResIds
        val hasImages = images.isNotEmpty()
        val hasMultiple = images.size > 1

        if (!hasImages) {
            binding.countryInfoImageContainer.isVisible = false
            binding.countryInfoImageHint.isVisible = false
            binding.countryInfoImageContainer.isClickable = false
            binding.countryInfoImageContainer.isFocusable = false
            binding.countryInfoImageContainer.setOnClickListener(null)
            binding.countryInfoImageHint.isClickable = false
            binding.countryInfoImageHint.isFocusable = false
            binding.countryInfoImageHint.setOnClickListener(null)
            return
        }

        binding.countryInfoImage.animate().cancel()
        currentCountryImageIndex = currentCountryImageIndex.coerceIn(0, images.lastIndex)
        binding.countryInfoImage.alpha = 1f
        binding.countryInfoImage.setImageResource(images[currentCountryImageIndex])
        binding.countryInfoImageContainer.isVisible = true
        binding.countryInfoImageHint.isVisible = hasMultiple
        binding.countryInfoImageContainer.isClickable = false
        binding.countryInfoImageContainer.isFocusable = false
        binding.countryInfoImageHint.isClickable = hasMultiple
        binding.countryInfoImageHint.isFocusable = hasMultiple
        isCountryImageAnimating = false

        if (hasMultiple) {
            binding.countryInfoImageHint.setOnClickListener {
                if (isCountryImageAnimating) return@setOnClickListener
                val nextIndex = (currentCountryImageIndex + 1) % images.size
                animateCountryImageChange(images[nextIndex]) {
                    currentCountryImageIndex = nextIndex
                }
            }
        } else {
            binding.countryInfoImageHint.setOnClickListener(null)
        }
    }

    private fun animateCountryImageChange(@androidx.annotation.DrawableRes imageResId: Int, onComplete: () -> Unit) {
        isCountryImageAnimating = true
        binding.countryInfoImage.animate()
            .alpha(0f)
            .setDuration(140L)
            .withEndAction {
                binding.countryInfoImage.setImageResource(imageResId)
                binding.countryInfoImage.animate()
                    .alpha(1f)
                    .setDuration(140L)
                    .withEndAction {
                        isCountryImageAnimating = false
                        onComplete()
                    }
                    .start()
            }
            .start()
    }

    private fun parseFacts(rawText: String): List<String> {
        return rawText
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun updateMapProgress() {
        val unlockState = calculateUnlockState()
        currentUnlockState = unlockState
        updateMapStyles(unlockState)
        updateMapSubtitle(unlockState)
    }

    private fun calculateUnlockState(): MapUnlockManager.MapUnlockState {
        val goals = GoalStorage.loadGoals(goalPrefs)
        return MapUnlockManager.calculateUnlockState(this, goals)
    }

    private fun updateMapStyles(unlockState: MapUnlockManager.MapUnlockState) {
        val unlockedFill = ContextCompat.getColor(this, R.color.map_unlocked_fill)
        val unlockedStroke = ContextCompat.getColor(this, R.color.map_unlocked_stroke)
        val revisitedFill = ContextCompat.getColor(this, R.color.map_revisited_fill)
        val revisitedStroke = ContextCompat.getColor(this, R.color.map_revisited_stroke)
        val unavailableFill = ContextCompat.getColor(this, R.color.map_unavailable_fill)
        val unavailableStroke = ContextCompat.getColor(this, R.color.map_unavailable_stroke)
        val styles = mutableMapOf<String, CountryMapView.FeatureStyle>()

        unlockState.unlockedCountryIds.forEach { isoCode ->
            styles[isoCode] = if (hasCountryBeenViewedAtLeastOnce(isoCode)) {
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

        unlockState.unavailableCountryIds.forEach { isoCode ->
            if (!styles.containsKey(isoCode)) {
                styles[isoCode] = CountryMapView.FeatureStyle(
                    fillColor = unavailableFill,
                    strokeColor = unavailableStroke
                )
            }
        }
        binding.countryMap.setFeatureStyles(styles)
    }

    private fun updateMapSubtitle(unlockState: MapUnlockManager.MapUnlockState) {
        val unlocked = unlockState.unlockedCountryIds.size
        val unlockable = unlockState.unlockableCountryIds.size
        val subtitle = when {
            !unlockState.hasGoals || unlockable == 0 -> {
                getString(R.string.map_progress_empty)
            }

            unlocked >= unlockable && unlockable > 0 -> {
                if (unlockState.limitedAccess) {
                    getString(
                        R.string.map_progress_all_unlocked_limited,
                        unlocked,
                        unlockable
                    )
                } else {
                    getString(R.string.map_progress_all_unlocked, unlocked)
                }
            }

            unlockState.nextUnlockRemaining != null -> {
                val formatted = formatAmount(
                    unlockState.nextUnlockRemaining,
                    unlockState.unlockCurrency
                )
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

    private fun formatAmount(value: Long, currency: GoalCurrency): String {
        return getString(
            R.string.map_progress_amount_with_currency,
            formatNumber(value),
            currency.shortLabel
        )
    }

    private fun formatNumber(value: Long): String = numberFormatter.format(value)

    private fun hideCountryInfo() {
        binding.countryInfoCard.isVisible = false
        binding.countryMap.interactionsEnabled = true
    }

    private fun registerCountryView(isoCode: String?) {
        if (isoCode.isNullOrBlank()) return
        val key = getCountryViewCountKey(isoCode)
        val current = goalPrefs.getInt(key, 0)
        goalPrefs.edit()
            .putInt(key, current + 1)
            .apply()
        val updatedState = calculateUnlockState()
        currentUnlockState = updatedState
        updateMapStyles(updatedState)
    }

    private fun hasCountryBeenViewedAtLeastOnce(isoCode: String): Boolean {
        return getCountryViewCount(isoCode) >= REVISIT_COLOR_THRESHOLD
    }

    private fun getCountryViewCount(isoCode: String): Int {
        val key = getCountryViewCountKey(isoCode)
        return goalPrefs.getInt(key, 0)
    }

    private fun getCountryViewCountKey(isoCode: String): String {
        val normalized = isoCode.uppercase(Locale.ROOT)
        return "${MAP_COUNTRY_VIEW_COUNT_PREFIX}_$normalized"
    }

    private fun maybeShowPendingHighlight() {
        val isoCode = pendingHighlightCountry?.uppercase(Locale.ROOT) ?: return
        pendingHighlightCountry = null
        intent?.removeExtra(MapUnlockManager.EXTRA_HIGHLIGHT_COUNTRY)
        val unlockState = currentUnlockState
        if (unlockState?.unlockedCountryIds?.contains(isoCode) == true) {
            binding.countryMap.focusOnCountry(isoCode, animate = true)
        }
    }

    private fun showCountryInfoForIso(isoCode: String) {
        val info = buildCountryInfo(isoCode)
        registerCountryView(isoCode)
        renderCountryInfo(info)
    }

    private fun maybeShowMapInstructions() {
        val hasSeenInstructions = goalPrefs.getBoolean(MAP_INSTRUCTIONS_SHOWN_KEY, false)
        if (!hasSeenInstructions) {
            showMapInstructionsDialog()
        }
    }

    private fun showMapInstructionsDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.map_instructions_title)
            .setMessage(R.string.map_instructions_message)
            .setPositiveButton(R.string.map_instructions_action_acknowledge, null)
            .show()
        goalPrefs.edit()
            .putBoolean(MAP_INSTRUCTIONS_SHOWN_KEY, true)
            .apply()
    }
}
