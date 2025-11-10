package com.example.appmobile

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.appmobile.databinding.ActivityMapBinding
import org.json.JSONObject

class MapActivity : LocalizedActivity() {

    private lateinit var binding: ActivityMapBinding
    private var suppressNextToast = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()
        setupWorldMap()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_map
        binding.worldMapView.onResume()
        binding.worldMapView.resumeTimers()
    }

    override fun onPause() {
        binding.worldMapView.onPause()
        binding.worldMapView.pauseTimers()
        super.onPause()
    }

    override fun onDestroy() {
        binding.worldMapView.apply {
            loadUrl("about:blank")
            removeJavascriptInterface("Android")
            destroy()
        }
        super.onDestroy()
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

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWorldMap() {
        binding.worldMapView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowFileAccessFromFileURLs = true
            settings.allowUniversalAccessFromFileURLs = true
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            webViewClient = object : WebViewClient() {}
            addJavascriptInterface(MapJavascriptInterface(), "Android")
            loadUrl("file:///android_asset/world_map.html")
        }
    }

    private fun onCountrySelected(countryName: String) {
        val formattedName = countryName.trim().ifEmpty { return }
        binding.mapSelectedCountry.text = getString(R.string.map_selected_country, formattedName)
        if (suppressNextToast) {
            suppressNextToast = false
        } else {
            Toast.makeText(this, getString(R.string.map_country_selected_toast, formattedName), Toast.LENGTH_SHORT).show()
        }

        val quotedCountry = JSONObject.quote(formattedName)
        binding.worldMapView.post {
            binding.worldMapView.evaluateJavascript("highlightCountry($quotedCountry);", null)
        }
    }

    private inner class MapJavascriptInterface {
        @JavascriptInterface
        fun onCountrySelected(countryName: String) {
            runOnUiThread {
                onCountrySelected(countryName)
            }
        }
    }
}
