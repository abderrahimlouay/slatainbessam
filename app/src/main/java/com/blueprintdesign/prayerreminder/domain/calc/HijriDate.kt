package com.blueprintdesign.prayerreminder.domain.calc

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** Hijri (Umm al-Qura tabular) date with a user offset for local moon sighting. */
data class HijriDate(val day: Int, val month: Int, val year: Int) {
    companion object {
        fun from(date: LocalDate, offsetDays: Int = 0): HijriDate {
            val h = HijrahDate.from(date.plusDays(offsetDays.toLong()))
            return HijriDate(
                day = h.get(ChronoField.DAY_OF_MONTH),
                month = h.get(ChronoField.MONTH_OF_YEAR),
                year = h.get(ChronoField.YEAR),
            )
        }
    }
}
