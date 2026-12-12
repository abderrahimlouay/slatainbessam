package com.blueprintdesign.prayerreminder.alarm

import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.domain.reminder.NextReminderFinder
import com.blueprintdesign.prayerreminder.notification.StatusNotifier
import com.blueprintdesign.prayerreminder.widget.WidgetUpdater
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Arms exactly one alarm: the next reminder. Called after each alarm fires, after boot, time/zone
 * changes, app updates and every settings change, so times are always recomputed from scratch.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val alarmScheduler: AlarmScheduler,
    private val widgetUpdater: WidgetUpdater,
    private val statusNotifier: StatusNotifier,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    fun day(date: LocalDate, settings: AppSettings): PrayerDay =
        calculator.compute(date, settings.location, settings.method, settings.adjustments)

    /** Next reminder that would fire after [after] (default: now), without scheduling anything. */
    suspend fun peekNext(after: Instant? = null): ReminderEvent? {
        val settings = settingsRepository.current()
        val now = Instant.now(clock)
        val from = if (after != null && after.isAfter(now)) after else now
        val zone = ZoneId.of(settings.location.zoneId)
        return NextReminderFinder.findNext(from.atZone(zone), settings) { day(it, settings) }
    }

    /** @param after skip events at or before this instant (the alarm that just fired). */
    suspend fun rescheduleNext(after: Instant? = null): ReminderEvent? = mutex.withLock {
        val next = peekNext(after)
        if (next == null) {
            alarmScheduler.cancel(AlarmScheduler.Slot.NEXT)
        } else {
            alarmScheduler.schedule(AlarmScheduler.Slot.NEXT, ReminderPayload.from(next))
        }
        widgetUpdater.requestUpdate()
        runCatching { statusNotifier.refresh() }
        next
    }

    suspend fun scheduleSnooze(payload: ReminderPayload, minutes: Int) {
        val at = Instant.now(clock).plus(minutes.toLong(), ChronoUnit.MINUTES)
        alarmScheduler.schedule(
            AlarmScheduler.Slot.SNOOZE,
            payload.copy(triggerAt = at, source = ReminderPayload.Source.SNOOZE),
        )
    }

    /** Schedules a test reminder one minute from now through the exact same path as real ones. */
    suspend fun scheduleTest(): ZonedDateTime {
        val settings = settingsRepository.current()
        val zone = ZoneId.of(settings.location.zoneId)
        val at = ZonedDateTime.now(clock).withZoneSameInstant(zone).plusMinutes(1)
        val event = ReminderEvent(Prayer.DHUHR, ReminderKind.MAIN, at, at)
        alarmScheduler.schedule(AlarmScheduler.Slot.TEST, ReminderPayload.from(event, ReminderPayload.Source.TEST))
        return at
    }

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()
}
