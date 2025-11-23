package com.example.nextgoal

import android.content.Context
import java.util.Locale

object MapCountryDefinitions {

    data class CountryInfoDefinition(
        val titleRes: Int,
        val descriptionRes: Int,
        val imageRes: Int? = null,
        val secondaryImageRes: Int? = null
    )

    val definitions = mapOf(
        "AFG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_afghanistan,
            descriptionRes = R.string.map_country_info_description_afghanistan
        ),
        "AGO" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_angola,
            descriptionRes = R.string.map_country_info_description_angola
        ),
        "ALB" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_albania,
            descriptionRes = R.string.map_country_info_description_albania
        ),
        "ARE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_united_arab_emirates,
            descriptionRes = R.string.map_country_info_description_united_arab_emirates
        ),
        "ARG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_argentina,
            descriptionRes = R.string.map_country_info_description_argentina
        ),
        "ARM" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_armenia,
            descriptionRes = R.string.map_country_info_description_armenia
        ),
        "ATA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_antarctica,
            descriptionRes = R.string.map_country_info_description_antarctica
        ),
        "ATF" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_french_southern_and_antarctic_lands,
            descriptionRes = R.string.map_country_info_description_french_southern_and_antarctic_lands
        ),
        "AUS" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_australia,
            descriptionRes = R.string.map_country_info_description_australia
        ),
        "AUT" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_austria,
            descriptionRes = R.string.map_country_info_description_austria,
            imageRes = R.drawable.coin_anthropocene_obverse,
            secondaryImageRes = R.drawable.coin_anthropocene_reverse
        ),
        "AZE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_azerbaijan,
            descriptionRes = R.string.map_country_info_description_azerbaijan
        ),
        "CAN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_canada,
            descriptionRes = R.string.map_country_info_description_canada,
            imageRes = R.drawable.coin_ukrainian_pysanka_egg_obverse,
            secondaryImageRes = R.drawable.coin_ukrainian_pysanka_egg_reverse
        ),
        "DEU" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_germany,
            descriptionRes = R.string.map_country_info_description_germany,
            imageRes = R.drawable.karl_albrecht
        ),
        "BDI" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_burundi,
            descriptionRes = R.string.map_country_info_description_burundi
        ),
        "BEL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_belgium,
            descriptionRes = R.string.map_country_info_description_belgium
        ),
        "BEN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_benin,
            descriptionRes = R.string.map_country_info_description_benin
        ),
        "BFA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_burkina_faso,
            descriptionRes = R.string.map_country_info_description_burkina_faso
        ),
        "BGR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_bulgaria,
            descriptionRes = R.string.map_country_info_description_bulgaria
        ),
        "COK" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_cook_islands,
            descriptionRes = R.string.map_country_info_description_cook_islands,
            imageRes = R.drawable.coin_chicxulub_obverse,
            secondaryImageRes = R.drawable.coin_chicxulub_reverse
        ),
        "COL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_colombia,
            descriptionRes = R.string.map_country_info_description_colombia,
            imageRes = R.drawable.san_jose_galleon
        ),
        "CHN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_china,
            descriptionRes = R.string.map_country_info_description_china,
            imageRes = R.drawable.terracotta_army
        ),
        "CZE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_czechia,
            descriptionRes = R.string.map_country_info_description_czechia,
            imageRes = R.drawable.zvicina_hill_hoard
        ),
        "ESP" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_spain,
            descriptionRes = R.string.map_country_info_description_spain,
            imageRes = R.drawable.amancio_ortega
        ),
        "DNK" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_denmark,
            descriptionRes = R.string.map_country_info_description_denmark,
            imageRes = R.drawable.coin_snow_queen_obverse,
            secondaryImageRes = R.drawable.coin_snow_queen_reverse
        ),
        "FRA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_france,
            descriptionRes = R.string.map_country_info_description_france,
            imageRes = R.drawable.bernard_arnault
        ),
        "FIN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_finland,
            descriptionRes = R.string.map_country_info_description_finland,
            imageRes = R.drawable.coin_peace_and_security_obverse,
            secondaryImageRes = R.drawable.coin_peace_and_security_reverse
        ),
        "GBR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_united_kingdom,
            descriptionRes = R.string.map_country_info_description_united_kingdom,
            imageRes = R.drawable.staffordshire_hoard
        ),
        "GRC" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_greece,
            descriptionRes = R.string.map_country_info_description_greece,
            imageRes = R.drawable.atreus_treasury
        ),
        "HKG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_hong_kong,
            descriptionRes = R.string.map_country_info_description_hong_kong,
            imageRes = R.drawable.li_kashin
        ),
        "HUN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_hungary,
            descriptionRes = R.string.map_country_info_description_hungary,
            imageRes = R.drawable.george_soros
        ),
        "EGY" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_egypt,
            descriptionRes = R.string.map_country_info_description_egypt,
            imageRes = R.drawable.tutankhamun_mask
        ),
        "IND" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_india,
            descriptionRes = R.string.map_country_info_description_india,
            imageRes = R.drawable.shiva_temple_treasure
        ),
        "IRL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_ireland,
            descriptionRes = R.string.map_country_info_description_ireland,
            imageRes = R.drawable.chuck_feeney
        ),
        "ISL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_iceland,
            descriptionRes = R.string.map_country_info_description_iceland,
            imageRes = R.drawable.het_wapen_van_amsterdam
        ),
        "ITA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_italy,
            descriptionRes = R.string.map_country_info_description_italy,
            imageRes = R.drawable.sardinia_coin_hoard
        ),
        "JPN" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_japan,
            descriptionRes = R.string.map_country_info_description_japan,
            imageRes = R.drawable.akio_morita
        ),
        "KAZ" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_kazakhstan,
            descriptionRes = R.string.map_country_info_description_kazakhstan,
            imageRes = R.drawable.coin_chinggis_khan_obverse,
            secondaryImageRes = R.drawable.coin_chinggis_khan_reverse
        ),
        "LVA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_latvia,
            descriptionRes = R.string.map_country_info_description_latvia,
            imageRes = R.drawable.coin_personal_freedom_obverse,
            secondaryImageRes = R.drawable.coin_personal_freedom_reverse
        ),
        "MDA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_moldova,
            descriptionRes = R.string.map_country_info_description_moldova,
            imageRes = R.drawable.ciocalteni_coin_hoard
        ),
        "MNG" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_mongolia,
            descriptionRes = R.string.map_country_info_description_mongolia,
            imageRes = R.drawable.coin_gulo_gulo_obverse,
            secondaryImageRes = R.drawable.coin_gulo_gulo_reverse
        ),
        "NLD" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_netherlands,
            descriptionRes = R.string.map_country_info_description_netherlands,
            imageRes = R.drawable.dutch_treasure
        ),
        "POL" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_poland,
            descriptionRes = R.string.map_country_info_description_poland,
            imageRes = R.drawable.sluszkow_silver_hoard
        ),
        "PRT" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_portugal,
            descriptionRes = R.string.map_country_info_description_portugal,
            imageRes = R.drawable.moncarapacho_silver_hoard
        ),
        "SWE" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_sweden,
            descriptionRes = R.string.map_country_info_description_sweden,
            imageRes = R.drawable.ingvar_kamprad
        ),
        "TUR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_turkey,
            descriptionRes = R.string.map_country_info_description_turkey,
            imageRes = R.drawable.troy_priams_treasure
        ),
        "UKR" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_ukraine,
            descriptionRes = R.string.map_country_info_description_ukraine,
            imageRes = R.drawable.coin_courage_to_be_ua_obverse,
            secondaryImageRes = R.drawable.coin_courage_to_be_ua_reverse
        ),
        "USA" to CountryInfoDefinition(
            titleRes = R.string.map_country_info_title_united_states,
            descriptionRes = R.string.map_country_info_description_united_states,
            imageRes = R.drawable.john_d_rockefeller
        )
    )

    fun getCountryDisplayName(context: Context, isoCode: String): String {
        val normalizedCode = isoCode.uppercase(Locale.ROOT)
        val definition = definitions[normalizedCode]
        if (definition != null) {
            return context.getString(definition.titleRes)
        }
        return getCountryName(context, normalizedCode)
    }

    fun getCountryName(context: Context, isoCode: String): String {
        val normalizedCode = isoCode.uppercase(Locale.ROOT)
        val nameResId = context.resources.getIdentifier(
            "map_country_name_${normalizedCode.lowercase(Locale.ROOT)}",
            "string",
            context.packageName
        )
        return if (nameResId != 0) {
            context.getString(nameResId)
        } else {
            context.getString(R.string.map_country_info_unknown_title)
        }
    }
}
