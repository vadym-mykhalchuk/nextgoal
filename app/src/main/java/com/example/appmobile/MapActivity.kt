package com.example.appmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.core.view.isVisible
import com.example.appmobile.databinding.ActivityMapBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.PolygonOptions
import org.json.JSONArray
import org.json.JSONObject

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding
    private val hasMapsApiKey = BuildConfig.HAS_GOOGLE_MAPS_KEY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (hasMapsApiKey) {
            binding.mapView.onCreate(savedInstanceState)
            loadGeoJsonPolygons()
        } else {
            binding.mapView.isVisible = false
            binding.mapSubtitle.setText(R.string.map_api_key_missing)
        }

        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        if (hasMapsApiKey) {
            binding.mapView.onResume()
        }
        binding.bottomNavigation.selectedItemId = R.id.nav_map
    }

    override fun onStart() {
        super.onStart()
        if (hasMapsApiKey) {
            binding.mapView.onStart()
        }
    }

    override fun onPause() {
        if (hasMapsApiKey) {
            binding.mapView.onPause()
        }
        super.onPause()
    }

    override fun onStop() {
        if (hasMapsApiKey) {
            binding.mapView.onStop()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (hasMapsApiKey) {
            binding.mapView.onDestroy()
        }
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (hasMapsApiKey) {
            binding.mapView.onLowMemory()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (hasMapsApiKey) {
            binding.mapView.onSaveInstanceState(outState)
        }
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

    private fun loadGeoJsonPolygons() {
        binding.mapView.getMapAsync { googleMap ->
            val geoJsonText = resources.openRawResource(R.raw.countries)
                .bufferedReader()
                .use { it.readText() }

            val featureCollection = JSONObject(geoJsonText)
            val features = featureCollection.getJSONArray("features")

            val boundsBuilder = LatLngBounds.Builder()
            var hasCoordinates = false

            for (i in 0 until features.length()) {
                val feature = features.getJSONObject(i)
                val geometry = feature.getJSONObject("geometry")
                val type = geometry.getString("type")

                when (type) {
                    "Polygon" -> {
                        hasCoordinates = drawPolygon(geometry.getJSONArray("coordinates"), googleMap, boundsBuilder) || hasCoordinates
                    }

                    "MultiPolygon" -> {
                        val polygons = geometry.getJSONArray("coordinates")
                        for (j in 0 until polygons.length()) {
                            hasCoordinates = drawPolygon(polygons.getJSONArray(j), googleMap, boundsBuilder) || hasCoordinates
                        }
                    }
                }
            }

            if (hasCoordinates) {
                try {
                    val bounds = boundsBuilder.build()
                    val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, 80)
                    googleMap.moveCamera(cameraUpdate)
                } catch (_: IllegalStateException) {
                    // Ignore if the bounds could not be built due to insufficient points.
                }
            }
        }
    }

    private fun drawPolygon(
        rings: JSONArray,
        googleMap: com.google.android.gms.maps.GoogleMap,
        boundsBuilder: LatLngBounds.Builder
    ): Boolean {
        var polygonDrawn = false

        for (i in 0 until rings.length()) {
            val ring = rings.getJSONArray(i)
            if (ring.length() == 0) continue

            val polygonOptions = PolygonOptions()
                .strokeColor(Color.argb(200, 0, 122, 255))
                .strokeWidth(3f)
                .fillColor(Color.argb(60, 0, 122, 255))

            for (j in 0 until ring.length()) {
                val coordinate = ring.getJSONArray(j)
                if (coordinate.length() < 2) continue
                val latLng = LatLng(coordinate.getDouble(1), coordinate.getDouble(0))
                polygonOptions.add(latLng)
                boundsBuilder.include(latLng)
            }

            if (polygonOptions.points.isNotEmpty()) {
                googleMap.addPolygon(polygonOptions)
                polygonDrawn = true
            }
        }

        return polygonDrawn
    }
}
