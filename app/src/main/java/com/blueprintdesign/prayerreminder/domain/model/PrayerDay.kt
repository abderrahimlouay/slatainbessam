package com.blueprintdesign.prayerreminder.domain.model

import java.time.LocalDate
import java.time.ZonedDateTime

/** Computed times for one calendar day at one location, in that location's time zone. */
data class PrayerDay(
    val date: LocalDate,
    val times: Map<Prayer, ZonedDateTime>,
) {
    operator fun get(prayer: Prayer): ZonedDateTime = times.getValue(prayer)
}
