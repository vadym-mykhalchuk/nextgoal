package com.example.nextgoal

import android.content.Context
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val STORAGE_DATE_PATTERN = "yyyy-MM-dd"
private const val DISPLAY_DATE_PATTERN = "dd MMMM yyyy"

fun Context.currentLocale(): Locale = resources.configuration.locales[0]

fun Date.toStorageDateString(): String =
    SimpleDateFormat(STORAGE_DATE_PATTERN, Locale.US).apply { isLenient = false }.format(this)

fun formatExpectedDateForLocale(expectedDate: String, locale: Locale): String {
    val parsedDate = parseExpectedDate(expectedDate) ?: return expectedDate
    return SimpleDateFormat(DISPLAY_DATE_PATTERN, locale).format(parsedDate)
}

fun normalizeExpectedDate(expectedDate: String): String {
    val parsedDate = parseExpectedDate(expectedDate) ?: return expectedDate
    return parsedDate.toStorageDateString()
}

private fun parseExpectedDate(expectedDate: String): Date? {
    val formatters = listOf(
        SimpleDateFormat(STORAGE_DATE_PATTERN, Locale.US),
        SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale("uk", "UA")),
        SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale("uk")),
        SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale.ENGLISH),
        SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale.getDefault())
    ).onEach { formatter ->
        formatter.isLenient = false
    }

    formatters.forEach { formatter ->
        try {
            return formatter.parse(expectedDate)
        } catch (_: ParseException) {
            // Try the next formatter
        }
    }

    return null
}
