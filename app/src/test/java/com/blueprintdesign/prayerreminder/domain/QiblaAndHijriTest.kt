package com.blueprintdesign.prayerreminder.domain

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Qibla
import com.blueprintdesign.prayerreminder.domain.calc.HijriDate
import com.blueprintdesign.prayerreminder.domain.calc.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class QiblaAndHijriTest {

    @Test
    fun qiblaFromAinBessemMatchesAdhan() {
        val ours = QiblaCalculator.bearing(36.30, 3.67)
        val adhan = Qibla(Coordinates(36.30, 3.67)).direction
        assertEquals(adhan, ours, 0.05)
        // Roughly east-south-east from northern Algeria.
        assertEquals(105.0, ours, 3.0)
    }

    @Test
    fun hijriDateKnownValue() {
        // 1 Ramadan 1447 AH = 18 February 2026 (Umm al-Qura).
        assertEquals(HijriDate(1, 9, 1447), HijriDate.from(LocalDate.of(2026, 2, 18)))
        assertEquals(HijriDate(2, 9, 1447), HijriDate.from(LocalDate.of(2026, 2, 18), offsetDays = 1))
    }
}
