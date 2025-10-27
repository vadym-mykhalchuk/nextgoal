package com.example.appmobile.ui

import androidx.annotation.StringRes
import com.example.appmobile.R
import java.util.Locale

enum class UkraineRegion(
    val id: String,
    @StringRes val nameRes: Int,
    private vararg val aliases: String
) {
    CHERKASY("CHERKASY", R.string.region_cherkasy, "UA71", "CHERKASKA"),
    CHERNIHIV("CHERNIHIV", R.string.region_chernihiv, "UA74", "CHERNIHIVSKA"),
    CHERNIVTSI("CHERNIVTSI", R.string.region_chernivtsi, "UA77", "CHERNIVETSKA"),
    CRIMEA("CRIMEA", R.string.region_crimea, "UA43", "AVTONOMNARESPUBLIKAKRYM", "KRYM"),
    DNIPROPETROVSK("DNIPROPETROVSK", R.string.region_dnipropetrovsk, "UA12", "DNIPROPETROVSKA"),
    DONETSK("DONETSK", R.string.region_donetsk, "UA14", "DONETSKA"),
    IVANO_FRANKIVSK("IVANO_FRANKIVSK", R.string.region_ivano_frankivsk, "UA26", "IVANOFRANKIVSKA"),
    KHARKIV("KHARKIV", R.string.region_kharkiv, "UA63", "KHARKIVSKA"),
    KHERSON("KHERSON", R.string.region_kherson, "UA65", "KHERSONSKA"),
    KHMELNYTSKYI("KHMELNYTSKYI", R.string.region_khmelnytskyi, "UA68", "KHMELNYTSKA"),
    KIROVOHRAD("KIROVOHRAD", R.string.region_kirovohrad, "UA35", "KIROVOHRADSKA"),
    KYIV_CITY("KYIV_CITY", R.string.region_kyiv_city, "UA30", "KYIV"),
    KYIV_OBLAST("KYIV_OBLAST", R.string.region_kyiv, "UA32", "KYIVSKA"),
    LUHANSK("LUHANSK", R.string.region_luhansk, "UA09", "LUHANSKA"),
    LVIV("LVIV", R.string.region_lviv, "UA46", "LVIVSKA"),
    MYKOLAIV("MYKOLAIV", R.string.region_mykolaiv, "UA48", "MYKOLAIVSKA"),
    ODESA("ODESA", R.string.region_odesa, "UA51", "ODESKA"),
    POLTAVA("POLTAVA", R.string.region_poltava, "UA53", "POLTAVSKA"),
    RIVNE("RIVNE", R.string.region_rivne, "UA56", "RIVNENSKA"),
    SUMY("SUMY", R.string.region_sumy, "UA59", "SUMSKA"),
    TERNOPIL("TERNOPIL", R.string.region_ternopil, "UA61", "TERNOPILSKA"),
    VINNYTSIA("VINNYTSIA", R.string.region_vinnytsia, "UA05", "VINNYTSKA"),
    VOLYN("VOLYN", R.string.region_volyn, "UA07", "VOLYNSKA"),
    ZAKARPATTIA("ZAKARPATTIA", R.string.region_zakarpattia, "UA21", "ZAKARPATSKA"),
    ZAPORIZHZHIA("ZAPORIZHZHIA", R.string.region_zaporizhzhia, "UA23", "ZAPORIZKA"),
    ZHYTOMYR("ZHYTOMYR", R.string.region_zhytomyr, "UA18", "ZHYTOMYRSKA");

    private val normalizedId = id.normalizeRegionKey()
    private val normalizedAliases = aliases.map { it.normalizeRegionKey() }

    private fun matchesNormalized(normalized: String): Boolean {
        return normalizedId == normalized || normalizedAliases.contains(normalized)
    }

    companion object {
        fun fromId(id: String): UkraineRegion? {
            return fromIdentifier(id, null)
        }

        fun fromIdentifier(id: String?, displayName: String?): UkraineRegion? {
            val normalizedCandidates = listOfNotNull(id, displayName)
                .mapNotNull { value ->
                    value.takeIf { it.isNotBlank() }?.normalizeRegionKey()
                }

            for (candidate in normalizedCandidates) {
                val match = values().firstOrNull { it.matchesNormalized(candidate) }
                if (match != null) {
                    return match
                }
            }
            return null
        }

        fun fromMapRegion(region: UkraineMapRegion): UkraineRegion? {
            return fromIdentifier(region.id, region.name)
        }
    }
}

private fun String.normalizeRegionKey(): String {
    return uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
}
