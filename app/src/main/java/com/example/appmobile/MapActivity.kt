package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.example.appmobile.ui.CountryMapView
import java.util.Locale

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding

    private data class CountryInfo(
        val title: String,
        val description: String,
        val imageResId: Int? = null
    )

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

            "COL" -> CountryInfo(
                title = getString(R.string.map_country_info_title_colombia),
                description = getString(R.string.map_country_info_description_colombia),
                imageResId = R.drawable.san_jose_galleon
            )

            "CHN" -> CountryInfo(
                title = getString(R.string.map_country_info_title_china),
                description = getString(R.string.map_country_info_description_china),
                imageResId = R.drawable.terracotta_army
            )

            "FRA" -> CountryInfo(
                title = getString(R.string.map_country_info_title_france),
                description = getString(R.string.map_country_info_description_france)
            )

            "GBR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_united_kingdom),
                description = getString(R.string.map_country_info_description_united_kingdom),
                imageResId = R.drawable.staffordshire_hoard
            )

            "GRC" -> CountryInfo(
                title = getString(R.string.map_country_info_title_greece),
                description = getString(R.string.map_country_info_description_greece),
                imageResId = R.drawable.atreus_treasury
            )

            "EGY" -> CountryInfo(
                title = getString(R.string.map_country_info_title_egypt),
                description = getString(R.string.map_country_info_description_egypt),
                imageResId = R.drawable.tutankhamun_mask
            )

            "IND" -> CountryInfo(
                title = getString(R.string.map_country_info_title_india),
                description = getString(R.string.map_country_info_description_india),
                imageResId = R.drawable.shiva_temple_treasure
            )

            "NLD" -> CountryInfo(
                title = getString(R.string.map_country_info_title_netherlands),
                description = getString(R.string.map_country_info_description_netherlands),
                imageResId = R.drawable.dutch_treasure
            )

            "EGY" -> CountryInfo(
                title = getString(R.string.map_country_info_title_egypt),
                description = getString(R.string.map_country_info_description_egypt),
                imageResId = R.drawable.tutankhamun_mask
            )

            "POL" -> CountryInfo(
                title = getString(R.string.map_country_info_title_poland),
                description = getString(R.string.map_country_info_description_poland)
            )

            "PRT" -> CountryInfo(
                title = getString(R.string.map_country_info_title_portugal),
                description = getString(R.string.map_country_info_description_portugal)
            )

            "SWE" -> CountryInfo(
                title = getString(R.string.map_country_info_title_sweden),
                description = getString(R.string.map_country_info_description_sweden),
                imageResId = R.drawable.swedish_treasure
            )

            "TUR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_turkey),
                description = getString(R.string.map_country_info_description_turkey),
                imageResId = R.drawable.troy_priams_treasure
            )

            "UKR" -> CountryInfo(
                title = getString(R.string.map_country_info_title_ukraine),
                description = getString(R.string.map_country_info_description_ukraine)
            )

            else -> {
                val isoKey = feature.id
                    ?.lowercase(Locale.ROOT)
                    ?.replace('-', '_')
                val nameResId = isoKey
                    ?.let { resources.getIdentifier("map_country_name_$it", "string", packageName) }
                    ?: 0
                val title = if (nameResId != 0) {
                    getString(nameResId)
                } else {
                    getString(R.string.map_country_info_unknown_title)
                }

                CountryInfo(
                    title = title,
                    description = getString(R.string.map_country_info_description_generic)
                )
            }
        }

        binding.countryInfoTitle.text = info.title
        binding.countryInfoDescription.text = info.description
        if (info.imageResId != null) {
            binding.countryInfoImage.setImageResource(info.imageResId)
            binding.countryInfoImage.isVisible = true
        } else {
            binding.countryInfoImage.isVisible = false
        }
        binding.countryInfoCard.isVisible = true
        binding.countryMap.interactionsEnabled = false
    }

    private fun hideCountryInfo() {
        binding.countryInfoCard.isVisible = false
        binding.countryMap.interactionsEnabled = true
    }
}
