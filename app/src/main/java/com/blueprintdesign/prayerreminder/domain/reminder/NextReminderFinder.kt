package com.blueprintdesign.prayerreminder.domain.reminder

import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Pure scheduling logic: given "now" and the settings, finds the single next alert to arm.
 * Only one alarm is ever scheduled; after it fires the next one is computed again from here.
 */
object NextReminderFinder {

    /** Number of days scanned ahead; 2 is enough unless every reminder is disabled. */
    private const val LOOKAHEAD_DAYS = 3L

    fun findNext(
        after: ZonedDateTime,
        settings: AppSettings,
        dayProvider: (LocalDate) -> PrayerDay,
    ): ReminderEvent? {
        val zone = java.time.ZoneId.of(settings.location.zoneId)
        // Start one day back: a pre-reminder for tomorrow's Fajr could fall today, and a
        // location east of the phone's zone may already be "tomorrow".
        val start = after.withZoneSameInstant(zone).toLocalDate().minusDays(1)
        return (0..LOOKAHEAD_DAYS)
            .asSequence()
            .flatMap { offset -> eventsFor(dayProvider(start.plusDays(offset)), settings) }
            .filter { it.triggerAt.toInstant().isAfter(after.toInstant()) }
            .minWithOrNull(compareBy<ReminderEvent> { it.triggerAt.toInstant() }.thenBy { it.prayer.ordinal })
    }

    fun eventsFor(day: PrayerDay, settings: AppSettings): List<ReminderEvent> =
        Prayer.entries.flatMap { prayer ->
            val config = settings.config(prayer)
            if (!config.enabled) return@flatMap emptyList()
            val time = day[prayer]
            buildList {
                if (config.preReminderMinutes > 0) {
                    add(ReminderEvent(prayer, ReminderKind.PRE, time.minusMinutes(config.preReminderMinutes.toLong()), time))
                }
                add(ReminderEvent(prayer, ReminderKind.MAIN, time, time))
            }
        }

    /** The next prayer (sunrise excluded) for the home screen card, regardless of reminder settings. */
    fun nextPrayer(
        now: ZonedDateTime,
        today: PrayerDay,
        tomorrow: PrayerDay,
    ): Pair<Prayer, ZonedDateTime> {
        val candidates = listOf(today, tomorrow).flatMap { day ->
            Prayer.obligatory.map { it to day[it] }
        }
        return candidates.first { it.second.toInstant().isAfter(now.toInstant()) }
    }
}
