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
            featureIds = setOf(
                "AFG",
                "AGO",
                "ALB",
                "ARE",
                "ARG",
                "ARM",
                "ATA",
                "ATF",
                "AUS",
                "AUT",
                "AZE",
                "BDI",
                "BEL",
                "BEN",
                "BFA",
                "BGR",
                "FRA",
                "GBR",
                "POL",
                "PRT",
                "UKR"
            )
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
            "AFG" -> CountryInfo(
                title = getString(R.string.map_country_info_title_afghanistan),
                description = getString(R.string.map_country_info_description_afghanistan)
            )

            "AGO" -> CountryInfo(
                title = getString(R.string.map_country_info_title_angola),
                description = getString(R.string.map_country_info_description_angola)
            )

            "ALB" -> CountryInfo(
                title = getString(R.string.map_country_info_title_albania),
                description = getString(R.string.map_country_info_description_albania)
            )

            "ARE" -> CountryInfo(
                title = getString(R.string.map_country_info_title_united_arab_emirates),
                description = getString(R.string.map_country_info_description_united_arab_emirates)
            )

            "ARG" -> CountryInfo(
                title = getString(R.string.map_country_info_title_argentina),
                description = getString(R.string.map_country_info_description_argentina)
            )

            "ARM" -> CountryInfo(
                title = getString(R.string.map_country_info_title_armenia),
                description = getString(R.string.map_country_info_description_armenia)
            )

            "ATA" -> CountryInfo(
                title = getString(R.string.map_country_info_title_antarctica),
                description = getString(R.string.map_country_info_description_antarctica)
            )

            "ATF" -> CountryInfo(
                title = getString(R.string.map_country_info_title_french_southern_and_antarctic_lands),
                description = getString(R.string.map_country_info_description_french_southern_and_antarctic_lands)
            )

            "AUS" -> CountryInfo(
                title = getString(R.string.map_country_info_title_australia),
                description = getString(R.string.map_country_info_description_australia)
            )

            "AUT" -> CountryInfo(
                title = getString(R.string.map_country_info_title_austria),
                description = getString(R.string.map_country_info_description_austria)
            )

            "AZE" -> CountryInfo(
                title = getString(R.string.map_country_info_title_azerbaijan),
                description = getString(R.string.map_country_info_description_azerbaijan)
            )

            "BDI" -> CountryInfo(
                title = getString(R.string.map_country_info_title_burundi),
                description = getString(R.string.map_country_info_description_burundi)
            )

            "BEL" -> CountryInfo(
                title = getString(R.string.map_country_info_title_belgium),
                description = getString(R.string.map_country_info_description_belgium)
            )

            "BEN" -> CountryInfo(
                title = getString(R.string.map_country_info_title_benin),
                description = getString(R.string.map_country_info_description_benin)
            )

            "BFA" -> CountryInfo(
                title = getString(R.string.map_country_info_title_burkina_faso),
                description = getString(R.string.map_country_info_description_burkina_faso)
            )

            "BGR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_bulgaria),
                description = getString(R.string.map_country_info_description_bulgaria)
            )

            "FRA" -> CountryInfo(
                title = getString(R.string.map_country_info_title_france),
                description = getString(R.string.map_country_info_description_france)
            )

            "GBR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_united_kingdom_localized),
                description = getString(R.string.map_country_info_description_united_kingdom_localized)
            )

            "POL" -> CountryInfo(
                title = getString(R.string.map_country_info_title_poland),
                description = getString(R.string.map_country_info_description_poland)
            )

            "PRT" -> CountryInfo(
                title = getString(R.string.map_country_info_title_portugal_localized),
                description = getString(R.string.map_country_info_description_portugal_localized)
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
