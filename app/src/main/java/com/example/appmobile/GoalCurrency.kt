package com.example.appmobile

import android.content.Context
import androidx.annotation.StringRes

enum class GoalCurrency(
    val code: String,
    @StringRes private val labelRes: Int,
    val shortLabel: String
) {
    UAH("UAH", R.string.currency_uah_label, "грн"),
    USD("USD", R.string.currency_usd_label, "$"),
    EUR("EUR", R.string.currency_eur_label, "€");

    fun displayName(context: Context): String = context.getString(labelRes)

    companion object {
        fun fromCode(code: String?): GoalCurrency {
            if (code.isNullOrBlank()) return UAH
            return values().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UAH
        }

        fun all(): Array<GoalCurrency> = values()
    }
}
