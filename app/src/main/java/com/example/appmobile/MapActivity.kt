package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.example.appmobile.ui.CountryMapView

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding

    private data class CountryInfo(
        val title: String,
        val description: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.countryMap.loadCountryFromGeoJson(
            R.raw.countries,
            featureIds = setOf("POL", "UKR", "BGR", "PRT", "GBR", "FRA")
        )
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
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        hideCountryInfo()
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
        val info = when (feature.id) {
            "POL" -> CountryInfo(
                title = getString(R.string.map_country_info_title_poland),
                description = getString(R.string.map_country_info_description_poland)
            )

            "UKR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_ukraine),
                description = getString(R.string.map_country_info_description_ukraine)
            )

            "BGR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_bulgaria),
                description = getString(R.string.map_country_info_description_bulgaria)
            )

            "PRT" -> CountryInfo(
                title = getString(R.string.map_country_info_title_portugal),
                description = getString(R.string.map_country_info_description_portugal)
            )

            "GBR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_united_kingdom),
                description = getString(R.string.map_country_info_description_united_kingdom)
            )

            "FRA" -> CountryInfo(
                title = getString(R.string.map_country_info_title_france),
                description = getString(R.string.map_country_info_description_france)
            )

            else -> CountryInfo(
                title = feature.name ?: getString(R.string.map_country_info_unknown_title),
                description = getString(R.string.map_country_info_description_generic)
            )
        }

        binding.countryInfoTitle.text = info.title
        binding.countryInfoDescription.text = info.description
        binding.countryInfoCard.isVisible = true
    }

    private fun hideCountryInfo() {
        binding.countryInfoCard.isVisible = false
    }
}
