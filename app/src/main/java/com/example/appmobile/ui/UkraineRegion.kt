package com.example.appmobile.ui

import androidx.annotation.StringRes
import com.example.appmobile.R

enum class UkraineRegion(val id: String, @StringRes val nameRes: Int) {
    CHERKASY("CHERKASY", R.string.region_cherkasy),
    CHERNIHIV("CHERNIHIV", R.string.region_chernihiv),
    CHERNIVTSI("CHERNIVTSI", R.string.region_chernivtsi),
    CRIMEA("CRIMEA", R.string.region_crimea),
    DNIPROPETROVSK("DNIPROPETROVSK", R.string.region_dnipropetrovsk),
    DONETSK("DONETSK", R.string.region_donetsk),
    IVANO_FRANKIVSK("IVANO_FRANKIVSK", R.string.region_ivano_frankivsk),
    KHARKIV("KHARKIV", R.string.region_kharkiv),
    KHERSON("KHERSON", R.string.region_kherson),
    KHMELNYTSKYI("KHMELNYTSKYI", R.string.region_khmelnytskyi),
    KIROVOHRAD("KIROVOHRAD", R.string.region_kirovohrad),
    KYIV_CITY("KYIV_CITY", R.string.region_kyiv_city),
    KYIV_OBLAST("KYIV_OBLAST", R.string.region_kyiv),
    LUHANSK("LUHANSK", R.string.region_luhansk),
    LVIV("LVIV", R.string.region_lviv),
    MYKOLAIV("MYKOLAIV", R.string.region_mykolaiv),
    ODESA("ODESA", R.string.region_odesa),
    POLTAVA("POLTAVA", R.string.region_poltava),
    RIVNE("RIVNE", R.string.region_rivne),
    SUMY("SUMY", R.string.region_sumy),
    TERNOPIL("TERNOPIL", R.string.region_ternopil),
    VINNYTSIA("VINNYTSIA", R.string.region_vinnytsia),
    VOLYN("VOLYN", R.string.region_volyn),
    ZAKARPATTIA("ZAKARPATTIA", R.string.region_zakarpattia),
    ZAPORIZHZHIA("ZAPORIZHZHIA", R.string.region_zaporizhzhia),
    ZHYTOMYR("ZHYTOMYR", R.string.region_zhytomyr);

    companion object {
        fun fromId(id: String): UkraineRegion? {
            return values().firstOrNull { it.id.equals(id, ignoreCase = true) }
        }
    }
}
