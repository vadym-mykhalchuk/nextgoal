package com.example.appmobile.ui

import androidx.annotation.DrawableRes

/**
 * Represents a highlighted discovery that can be showcased for a world region.
 */
data class RegionDiscovery(
    val regionName: String,
    val highlight: String,
    val era: String,
    val description: String,
    @DrawableRes val imageRes: Int? = null
)

/**
 * Provides curated discoveries for regions displayed on the world map.
 * The catalog is intentionally empty until world map content is supplied.
 */
object RegionDiscoveryCatalog {

    private val regionDiscoveries: Map<String, List<RegionDiscovery>> = emptyMap()
    private val regionNames: Map<String, String> = emptyMap()

    fun getDiscoveries(regionId: String?): List<RegionDiscovery> {
        if (regionId.isNullOrBlank()) return emptyList()
        return regionDiscoveries[regionId].orEmpty()
    }

    fun getRegionDisplayName(regionId: String): String? {
        if (regionId.isBlank()) return null
        return regionNames[regionId]
    }
}
