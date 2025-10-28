package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.example.appmobile.ui.MapRegion
import com.example.appmobile.ui.RegionDetailsBottomSheetFragment
import com.example.appmobile.ui.RegionDiscoveryCatalog

class MapActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMapBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupBottomNavigation()
        setupWorldMap()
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

    private fun setupWorldMap() {
        setupMapPlaceholder()

        binding.mapView.setOnMapReadyListener {
            binding.mapView.isVisible = true
            binding.mapPlaceholder.isVisible = false
        }

        binding.mapView.setOnRegionClickListener { region ->
            val displayName = RegionDiscoveryCatalog.getRegionDisplayName(region.id) ?: region.name
            Toast.makeText(
                this,
                getString(R.string.map_region_selected_toast, displayName),
                Toast.LENGTH_SHORT
            ).show()
            showRegionDetails(region.copy(name = displayName))
        }

        binding.mapView.loadGeoJsonAsset(WORLD_MAP_ASSET_PATH)
    }

    private fun setupMapPlaceholder() {
        binding.mapView.clearMap()
        binding.mapView.isVisible = false
        binding.mapPlaceholder.text = getString(R.string.map_placeholder)
        binding.mapPlaceholder.isVisible = true
    }

    private fun showRegionDetails(region: MapRegion) {
        val bottomSheet = RegionDetailsBottomSheetFragment.newInstance(region)
        bottomSheet.show(supportFragmentManager, RegionDetailsBottomSheetFragment.TAG)
    }
}

private const val WORLD_MAP_ASSET_PATH = "geojson/world_map.geojson"
