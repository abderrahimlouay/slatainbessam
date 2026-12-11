package com.blueprintdesign.prayerreminder.domain.calc

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.blueprintdesign.prayerreminder.domain.model.CalculationMethodType
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Computes prayer times on-device with the adhan library (astronomy only).
 * Results are converted to the location's own time zone (Africa/Algiers for Algerian cities),
 * so they stay correct whatever time zone the phone itself is set to.
 */
@Singleton
class PrayerTimesCalculator @Inject constructor() {

    fun compute(
        date: LocalDate,
        location: SavedLocation,
        method: CalculationMethodType,
        adjustments: Map<Prayer, Int> = emptyMap(),
    ): PrayerDay {
        val params = parametersFor(method).apply {
            madhab = Madhab.SHAFI // "standard" Asr: shadow length = object length
            this.adjustments = PrayerAdjustments(
                adjustments[Prayer.FAJR] ?: 0,
                adjustments[Prayer.SUNRISE] ?: 0,
                adjustments[Prayer.DHUHR] ?: 0,
                adjustments[Prayer.ASR] ?: 0,
                adjustments[Prayer.MAGHRIB] ?: 0,
                adjustments[Prayer.ISHA] ?: 0,
            )
        }
        val pt = PrayerTimes(
            Coordinates(location.latitude, location.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        val zone = ZoneId.of(location.zoneId)
        // adhan rounds to the minute but keeps stray milliseconds; normalise to whole minutes.
        fun Date.zoned(): ZonedDateTime = toInstant().atZone(zone).truncatedTo(ChronoUnit.MINUTES)
        return PrayerDay(
            date = date,
            times = mapOf(
                Prayer.FAJR to pt.fajr.zoned(),
                Prayer.SUNRISE to pt.sunrise.zoned(),
                Prayer.DHUHR to pt.dhuhr.zoned(),
                Prayer.ASR to pt.asr.zoned(),
                Prayer.MAGHRIB to pt.maghrib.zoned(),
                Prayer.ISHA to pt.isha.zoned(),
            ),
        )
    }

    fun computeMonth(
        month: YearMonth,
        location: SavedLocation,
        method: CalculationMethodType,
        adjustments: Map<Prayer, Int> = emptyMap(),
    ): List<PrayerDay> = (1..month.lengthOfMonth()).map { day ->
        compute(month.atDay(day), location, method, adjustments)
    }

    companion object {
        /**
         * Algerian Ministry of Religious Affairs: Fajr 18°, Isha 17°, Shafi'i Asr.
         * Dhuhr gets the customary +1 min safety margin after the sun's transit.
         */
        fun parametersFor(method: CalculationMethodType): CalculationParameters = when (method) {
            CalculationMethodType.ALGERIA -> CalculationParameters(18.0, 17.0)
                .withMethodAdjustments(PrayerAdjustments(0, 0, 1, 0, 0, 0))
            CalculationMethodType.MWL -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalculationMethodType.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalculationMethodType.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
        }
    }
}
