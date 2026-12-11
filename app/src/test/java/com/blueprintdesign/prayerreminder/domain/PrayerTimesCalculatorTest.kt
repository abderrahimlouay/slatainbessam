package com.blueprintdesign.prayerreminder.domain

import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.CalculationMethodType
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Aïn Bessem (36.30 N, 3.67 E, Africa/Algiers = UTC+1, no DST), Algerian method.
 *
 * Expected values come from an independent implementation of the PrayTimes.org algorithm
 * (Fajr 18°, Isha 17°, Shafi'i Asr, sunrise/sunset at −0.833°, Dhuhr +1 min), not from adhan,
 * so this test cross-checks the library. A tolerance of ±2 min absorbs the different solar models
 * and minute rounding.
 */
class PrayerTimesCalculatorTest {

    private val calculator = PrayerTimesCalculator()
    private val location = SavedLocation.AIN_BESSEM

    private val reference: Map<LocalDate, List<String>> = mapOf(
        // fajr, sunrise, dhuhr, asr, maghrib, isha
        LocalDate.of(2026, 3, 20) to listOf("05:23", "06:49", "12:54", "16:20", "18:57", "20:18"),
        LocalDate.of(2026, 6, 21) to listOf("03:37", "05:28", "12:48", "16:38", "20:06", "21:49"),
        LocalDate.of(2026, 9, 23) to listOf("05:08", "06:34", "12:39", "16:04", "18:41", "20:02"),
        LocalDate.of(2026, 12, 21) to listOf("06:20", "07:53", "12:44", "15:16", "17:34", "19:01"),
    )

    @Test
    fun matchesReferenceTimesForAinBessem() {
        reference.forEach { (date, expected) ->
            val day = calculator.compute(date, location, CalculationMethodType.ALGERIA)
            Prayer.entries.forEachIndexed { i, prayer ->
                val actual = day[prayer].toLocalTime()
                val diff = Duration.between(LocalTime.parse(expected[i]), actual).abs().toMinutes()
                assertTrue("$date $prayer expected ${expected[i]} got $actual", diff <= 2)
            }
        }
    }

    @Test
    fun timesAreInAlgiersZoneWithUtcPlusOneOffset() {
        val day = calculator.compute(LocalDate.of(2026, 7, 1), location, CalculationMethodType.ALGERIA)
        Prayer.entries.forEach { assertEquals(ZoneOffset.ofHours(1), day[it].offset) }
    }

    @Test
    fun prayersAreInChronologicalOrder() {
        val month = calculator.computeMonth(java.time.YearMonth.of(2026, 1), location, CalculationMethodType.ALGERIA)
        month.forEach { day ->
            Prayer.entries.zipWithNext().forEach { (a, b) -> assertTrue(day[a].isBefore(day[b])) }
        }
    }

    @Test
    fun manualAdjustmentShiftsOnlyThatPrayer() {
        val date = LocalDate.of(2026, 12, 21)
        val base = calculator.compute(date, location, CalculationMethodType.ALGERIA)
        val adjusted = calculator.compute(date, location, CalculationMethodType.ALGERIA, mapOf(Prayer.MAGHRIB to 3))
        assertEquals(base[Prayer.MAGHRIB].plusMinutes(3), adjusted[Prayer.MAGHRIB])
        assertEquals(base[Prayer.ISHA], adjusted[Prayer.ISHA])
    }

    @Test
    fun otherMethodsDifferAsExpected() {
        val date = LocalDate.of(2026, 12, 21)
        val algeria = calculator.compute(date, location, CalculationMethodType.ALGERIA)
        val egypt = calculator.compute(date, location, CalculationMethodType.EGYPTIAN)
        val ummAlQura = calculator.compute(date, location, CalculationMethodType.UMM_AL_QURA)
        // Egyptian uses a deeper Fajr angle (19.5°) → earlier Fajr.
        assertTrue(egypt[Prayer.FAJR].isBefore(algeria[Prayer.FAJR]))
        // Umm al-Qura: Isha is a fixed 90 minutes after Maghrib.
        assertEquals(90, Duration.between(ummAlQura[Prayer.MAGHRIB], ummAlQura[Prayer.ISHA]).toMinutes())
    }
}
