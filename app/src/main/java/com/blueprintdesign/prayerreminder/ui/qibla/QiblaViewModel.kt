package com.blueprintdesign.prayerreminder.ui.qibla

import android.hardware.GeomagneticField
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.CityCatalog
import com.blueprintdesign.prayerreminder.data.CompassReading
import com.blueprintdesign.prayerreminder.data.CompassSensor
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.QiblaCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class QiblaUiState(
    val sensorAvailable: Boolean,
    /** Great-circle bearing to the Kaaba, degrees from true north. */
    val qiblaBearing: Double,
    val distanceKm: Int,
    /** Phone heading from true north, or null until the first reading. */
    val heading: Float?,
    val needsCalibration: Boolean,
) {
    /** Where the Qibla is relative to the top of the phone: −180…180, negative = to the left. */
    val relativeAngle: Float? get() = heading?.let { (((qiblaBearing - it) % 360 + 540) % 360 - 180).toFloat() }
}

@HiltViewModel
class QiblaViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val compass: CompassSensor,
) : ViewModel() {

    val state: StateFlow<QiblaUiState?> = combine(
        settingsRepository.settings,
        compass.readings().onStart<CompassReading?> { emit(null) },
    ) { settings, reading ->
        val loc = settings.location
        // Magnetic → true north using the World Magnetic Model for this place and date.
        val declination = GeomagneticField(loc.latitude.toFloat(), loc.longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        QiblaUiState(
            sensorAvailable = compass.isAvailable,
            qiblaBearing = QiblaCalculator.bearing(loc.latitude, loc.longitude),
            distanceKm = CityCatalog.distanceKm(loc.latitude, loc.longitude, QiblaCalculator.KAABA_LAT, QiblaCalculator.KAABA_LON).toInt(),
            heading = reading?.let { (it.magneticHeading + declination + 360f) % 360f },
            needsCalibration = reading?.needsCalibration == true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(2_000), null)
}
