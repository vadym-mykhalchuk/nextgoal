package com.example.appmobile.ui

import androidx.annotation.StringRes
import com.example.appmobile.R

enum class UkraineRegion(val id: String, @StringRes val nameRes: Int) {
    KYIV("KYIV", R.string.region_kyiv),
    LVIV("LVIV", R.string.region_lviv),
    ODESA("ODESA", R.string.region_odesa);

    companion object {
        fun fromId(id: String): UkraineRegion? {
            return values().firstOrNull { it.id.equals(id, ignoreCase = true) }
        }
    }
}
