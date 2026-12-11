package com.blueprintdesign.prayerreminder.domain.calc

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Great-circle initial bearing from a point to the Kaaba, in degrees clockwise from true north. */
object QiblaCalculator {
    const val KAABA_LAT = 21.4225241
    const val KAABA_LON = 39.8261818

    fun bearing(latitude: Double, longitude: Double): Double {
        val phi = Math.toRadians(latitude)
        val kaabaPhi = Math.toRadians(KAABA_LAT)
        val dLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(dLambda)
        val x = cos(phi) * tan(kaabaPhi) - sin(phi) * cos(dLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }
}
