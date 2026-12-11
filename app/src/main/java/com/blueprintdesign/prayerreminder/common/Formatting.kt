package com.blueprintdesign.prayerreminder.common

import android.content.Context
import android.content.res.Configuration
import android.text.format.DateFormat
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.data.CityCatalog
import com.blueprintdesign.prayerreminder.domain.calc.HijriDate
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Number/time formatting that is independent of the locale's default numbering system,
 * so the "Arabic-Indic digits" setting is the single switch for ٠١٢ vs 012.
 */
object Formatting {
    private const val ARABIC_INDIC = "٠١٢٣٤٥٦٧٨٩"
    private val time24: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val time12: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm", Locale.ROOT)

    fun digits(text: String, arabic: Boolean): String =
        if (!arabic) text else buildString(text.length) {
            text.forEach { c -> append(if (c in '0'..'9') ARABIC_INDIC[c - '0'] else c) }
        }

    fun number(value: Int, arabic: Boolean): String = digits(value.toString(), arabic)

    fun signedNumber(value: Int, arabic: Boolean): String =
        digits(if (value > 0) "+$value" else value.toString(), arabic)

    /** "HH:mm" (or "h:mm" when the phone uses 12-hour time), with the chosen digits. */
    fun time(context: Context, time: ZonedDateTime, arabic: Boolean): String {
        val formatter = if (DateFormat.is24HourFormat(context)) time24 else time12
        return digits(formatter.format(time), arabic)
    }

    fun twoDigits(value: Long, arabic: Boolean): String = digits(value.toString().padStart(2, '0'), arabic)

    fun gregorianDate(date: LocalDate, locale: Locale, arabic: Boolean): String =
        digits(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale).format(date), arabic)

    fun hijriDate(context: Context, date: LocalDate, offsetDays: Int, arabic: Boolean): String {
        val h = HijriDate.from(date, offsetDays)
        val month = context.resources.getStringArray(R.array.hijri_months)[h.month - 1]
        return context.getString(R.string.hijri_date_format, number(h.day, arabic), month, number(h.year, arabic))
    }

    fun locationName(context: Context, location: SavedLocation): String =
        CityCatalog.byId(location.cityId)?.let { context.getString(it.nameRes) } ?: location.label
}

/** Context whose resources use the in-app language, for notifications posted outside an Activity. */
fun Context.withAppLanguage(languageTag: String): Context {
    if (languageTag.isEmpty()) return this
    val config = Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(languageTag)) }
    return createConfigurationContext(config)
}
