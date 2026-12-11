package com.blueprintdesign.prayerreminder.domain

import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerReminderConfig
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.domain.reminder.NextReminderFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class NextReminderFinderTest {

    private val calculator = PrayerTimesCalculator()
    private val zone = ZoneId.of("Africa/Algiers")
    private val date = LocalDate.of(2026, 12, 21)

    private fun day(d: LocalDate, s: AppSettings) = calculator.compute(d, s.location, s.method, s.adjustments)
    private fun next(after: ZonedDateTime, s: AppSettings) = NextReminderFinder.findNext(after, s) { day(it, s) }

    @Test
    fun picksNextEnabledPrayerOfTheDay() {
        val s = AppSettings()
        val dhuhr = day(date, s)[Prayer.DHUHR]
        val event = next(dhuhr.minusMinutes(30), s)!!
        assertEquals(Prayer.DHUHR, event.prayer)
        assertEquals(ReminderKind.MAIN, event.kind)
        assertEquals(dhuhr, event.triggerAt)
    }

    @Test
    fun sunriseIsSkippedByDefault() {
        val s = AppSettings()
        val fajr = day(date, s)[Prayer.FAJR]
        val event = next(fajr, s)!! // strictly after Fajr
        assertEquals(Prayer.DHUHR, event.prayer)
    }

    @Test
    fun eventAtExactlyTheCursorIsNotReturnedAgain() {
        val s = AppSettings()
        val asr = day(date, s)[Prayer.ASR]
        assertEquals(Prayer.MAGHRIB, next(asr, s)!!.prayer)
    }

    @Test
    fun preReminderComesFirst() {
        val s = AppSettings().withConfig(Prayer.MAGHRIB, PrayerReminderConfig(preReminderMinutes = 10))
        val maghrib = day(date, s)[Prayer.MAGHRIB]
        val asr = day(date, s)[Prayer.ASR]

        val pre = next(asr, s)!!
        assertEquals(ReminderKind.PRE, pre.kind)
        assertEquals(maghrib.minusMinutes(10), pre.triggerAt)
        assertEquals(10L, pre.minutesBefore)

        val main = next(pre.triggerAt, s)!!
        assertEquals(ReminderKind.MAIN, main.kind)
        assertEquals(maghrib, main.triggerAt)
    }

    @Test
    fun afterIshaRollsOverToTomorrowsFajr() {
        val s = AppSettings()
        val isha = day(date, s)[Prayer.ISHA]
        val event = next(isha, s)!!
        assertEquals(Prayer.FAJR, event.prayer)
        assertEquals(date.plusDays(1), event.triggerAt.toLocalDate())
    }

    @Test
    fun preReminderForTomorrowsFajrCanFallBeforeMidnightOfCursorDay() {
        // 30 min before Fajr is still "tomorrow", but the finder must also scan the previous/next day.
        val s = AppSettings().withConfig(Prayer.FAJR, PrayerReminderConfig(preReminderMinutes = 30))
        val isha = day(date, s)[Prayer.ISHA]
        val event = next(isha, s)!!
        assertEquals(Prayer.FAJR, event.prayer)
        assertEquals(ReminderKind.PRE, event.kind)
    }

    @Test
    fun cursorInAnotherTimeZoneIsHandled() {
        // Phone set to UTC; location is Algiers (UTC+1). Same instant → same answer.
        val s = AppSettings()
        val dhuhr = day(date, s)[Prayer.DHUHR]
        val inUtc = dhuhr.minusMinutes(5).withZoneSameInstant(ZoneId.of("UTC"))
        val event = next(inUtc, s)!!
        assertEquals(dhuhr.toInstant(), event.triggerAt.toInstant())
        assertEquals(zone, event.triggerAt.zone)
    }

    @Test
    fun allDisabledMeansNothingToSchedule() {
        val s = Prayer.entries.fold(AppSettings()) { acc, p -> acc.withConfig(p, PrayerReminderConfig(enabled = false)) }
        assertNull(next(ZonedDateTime.of(date.atTime(12, 0), zone), s))
    }

    @Test
    fun nextPrayerForHomeCardIgnoresSunriseAndRollsOver() {
        val s = AppSettings()
        val today = day(date, s)
        val tomorrow = day(date.plusDays(1), s)
        val (afterFajr, _) = NextReminderFinder.nextPrayer(today[Prayer.FAJR].plusMinutes(1), today, tomorrow)
        assertEquals(Prayer.DHUHR, afterFajr)
        val (afterIsha, time) = NextReminderFinder.nextPrayer(today[Prayer.ISHA].plusMinutes(1), today, tomorrow)
        assertEquals(Prayer.FAJR, afterIsha)
        assertTrue(time.toLocalDate() == date.plusDays(1))
    }
}
