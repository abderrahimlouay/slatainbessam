package com.blueprintdesign.prayerreminder.domain

import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.reminder.PrayerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerStatusTest {

    private val calculator = PrayerTimesCalculator()
    private val date = LocalDate.of(2026, 12, 21)

    private fun day(d: LocalDate, s: AppSettings) = calculator.compute(d, s.location, s.method, s.adjustments)
    private fun status(now: ZonedDateTime, s: AppSettings) = PrayerStatus.at(now, s) { day(it, s) }

    @Test
    fun beforeAdhanCountsDownToAdhan() {
        val s = AppSettings()
        val asr = day(date, s)[Prayer.ASR]
        val st = status(asr.minusMinutes(40), s)
        assertTrue(st is PrayerStatus.UntilAdhan)
        assertEquals(Prayer.ASR, st.prayer)
        assertEquals(asr, st.target)
    }

    @Test
    fun atAdhanSwitchesToIqama() {
        val s = AppSettings().withIqama(Prayer.ASR, 15)
        val asr = day(date, s)[Prayer.ASR]
        val st = status(asr, s)
        assertTrue(st is PrayerStatus.UntilIqama)
        assertEquals(Prayer.ASR, st.prayer)
        assertEquals(asr.plusMinutes(15), st.target)
    }

    @Test
    fun atIqamaMovesToNextAdhan() {
        val s = AppSettings().withIqama(Prayer.ASR, 15)
        val asr = day(date, s)[Prayer.ASR]
        val st = status(asr.plusMinutes(15), s)
        assertTrue(st is PrayerStatus.UntilAdhan)
        assertEquals(Prayer.MAGHRIB, st.prayer)
    }

    @Test
    fun zeroIqamaSkipsStraightToNextAdhan() {
        val s = AppSettings().withIqama(Prayer.ASR, 0)
        val asr = day(date, s)[Prayer.ASR]
        val st = status(asr.plusMinutes(1), s)
        assertTrue(st is PrayerStatus.UntilAdhan)
        assertEquals(Prayer.MAGHRIB, st.prayer)
    }

    @Test
    fun afterIshaIqamaCountsDownToTomorrowsFajr() {
        val s = AppSettings().withIqama(Prayer.ISHA, 15)
        val isha = day(date, s)[Prayer.ISHA]
        val st = status(isha.plusMinutes(20), s)
        assertTrue(st is PrayerStatus.UntilAdhan)
        assertEquals(Prayer.FAJR, st.prayer)
        assertEquals(day(date.plusDays(1), s)[Prayer.FAJR], st.target)
    }

    @Test
    fun sunriseIsNeverATarget() {
        val s = AppSettings().withIqama(Prayer.FAJR, 20)
        val fajr = day(date, s)[Prayer.FAJR]
        val st = status(fajr.plusMinutes(30), s)
        assertEquals(Prayer.DHUHR, st.prayer)
    }

    @Test
    fun fajrIqamaAcrossMidnightInAnotherZone() {
        // The phone is in UTC, the location in Algiers (UTC+1): the status still follows Algiers days.
        val s = AppSettings().withIqama(Prayer.FAJR, 20)
        val fajr = day(date, s)[Prayer.FAJR]
        val st = status(fajr.plusMinutes(5).withZoneSameInstant(ZoneId.of("UTC")), s)
        assertTrue(st is PrayerStatus.UntilIqama)
        assertEquals(fajr.plusMinutes(20), st.target)
    }

    @Test
    fun iqamaIsClampedWhenSet() {
        assertEquals(AppSettings.MAX_IQAMA, AppSettings().withIqama(Prayer.ISHA, 500).iqama(Prayer.ISHA))
        assertEquals(0, AppSettings().withIqama(Prayer.ISHA, -3).iqama(Prayer.ISHA))
    }
}
