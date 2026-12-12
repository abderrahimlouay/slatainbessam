package com.blueprintdesign.prayerreminder.domain.reminder

import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import java.time.ZonedDateTime

/** What the ongoing status notification counts down to right now. */
sealed interface PrayerStatus {
    val prayer: Prayer
    val adhan: ZonedDateTime

    /** The instant the countdown targets; the status must be recomputed then. */
    val target: ZonedDateTime

    data class UntilAdhan(override val prayer: Prayer, override val adhan: ZonedDateTime) : PrayerStatus {
        override val target: ZonedDateTime get() = adhan
    }

    data class UntilIqama(
        override val prayer: Prayer,
        override val adhan: ZonedDateTime,
        val iqama: ZonedDateTime,
    ) : PrayerStatus {
        override val target: ZonedDateTime get() = iqama
    }

    companion object {
        /**
         * Between a prayer's adhan and its iqama (adhan + the user's iqama minutes) the countdown is
         * to the iqama; otherwise it is to the next adhan. Sunrise is never a target.
         */
        fun at(now: ZonedDateTime, settings: AppSettings, dayProvider: (java.time.LocalDate) -> PrayerDay): PrayerStatus {
            val today = now.withZoneSameInstant(java.time.ZoneId.of(settings.location.zoneId)).toLocalDate()
            val days = (-1L..1L).map { dayProvider(today.plusDays(it)) }
            val instant = now.toInstant()

            for (day in days) {
                for (prayer in Prayer.obligatory) {
                    val minutes = settings.iqama(prayer)
                    if (minutes <= 0) continue
                    val adhan = day[prayer]
                    val iqama = adhan.plusMinutes(minutes.toLong())
                    if (!instant.isBefore(adhan.toInstant()) && instant.isBefore(iqama.toInstant())) {
                        return UntilIqama(prayer, adhan, iqama)
                    }
                }
            }
            val (prayer, adhan) = days.flatMap { day -> Prayer.obligatory.map { it to day[it] } }
                .first { it.second.toInstant().isAfter(instant) }
            return UntilAdhan(prayer, adhan)
        }
    }
}
