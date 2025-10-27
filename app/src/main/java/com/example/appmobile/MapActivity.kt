package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.example.appmobile.ui.RegionDetailsBottomSheetFragment
import com.example.appmobile.ui.UkraineMapRegion
import com.example.appmobile.ui.UkraineRegion
class MapActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMapBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupBottomNavigation()
        binding.mapPlaceholder.isVisible = true
        binding.mapView.setOnMapReadyListener {
            binding.mapPlaceholder.isVisible = false
        }
        binding.mapView.setOnRegionClickListener { region ->
            showRegionDetails(region)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_map
    }

    private fun setupHeader() {
        binding.mapTitle.text = getString(R.string.map_title)
        binding.mapSubtitle.text = getString(R.string.map_subtitle)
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

    private fun showRegionDetails(region: UkraineMapRegion) {
        val knownRegion = UkraineRegion.fromMapRegion(region)
        val bottomSheet = if (knownRegion != null) {
            RegionDetailsBottomSheetFragment.newInstance(knownRegion)
        } else {
            RegionDetailsBottomSheetFragment.newInstance(region)
        }

        bottomSheet.show(supportFragmentManager, RegionDetailsBottomSheetFragment.TAG)
    }
}
