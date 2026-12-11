package com.blueprintdesign.prayerreminder.ui.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.City
import com.blueprintdesign.prayerreminder.data.CityCatalog
import com.blueprintdesign.prayerreminder.data.DeviceLocationProvider
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class GpsState { IDLE, LOCATING, FAILED, DENIED }

@HiltViewModel
class LocationViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val locationProvider: DeviceLocationProvider,
) : ViewModel() {

    val current: StateFlow<SavedLocation?> = settingsRepository.settings
        .map { it.location }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _gps = MutableStateFlow(GpsState.IDLE)
    val gps: StateFlow<GpsState> = _gps.asStateFlow()

    fun selectCity(city: City, localizedName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(location = city.toLocation(localizedName)) }
            onDone()
        }
    }

    fun onPermissionDenied() {
        _gps.value = GpsState.DENIED
    }

    /**
     * One GPS/network fix. Near a known city (≤ 15 km) we use that city (stable name, Algiers zone);
     * otherwise we keep the raw coordinates and the phone's current time zone.
     */
    fun useDeviceLocation(gpsLabelFormat: (String, String) -> String, onDone: () -> Unit) {
        _gps.value = GpsState.LOCATING
        viewModelScope.launch {
            val fix = locationProvider.currentLocation()
            if (fix == null) {
                _gps.value = GpsState.FAILED
                return@launch
            }
            val near = CityCatalog.nearest(fix.latitude, fix.longitude)
            val location = near?.toLocation(near.id) ?: SavedLocation(
                cityId = null,
                label = gpsLabelFormat(
                    String.format(Locale.ROOT, "%.2f", fix.latitude),
                    String.format(Locale.ROOT, "%.2f", fix.longitude),
                ),
                latitude = fix.latitude,
                longitude = fix.longitude,
                zoneId = java.util.TimeZone.getDefault().id,
            )
            settingsRepository.update { it.copy(location = location) }
            _gps.value = GpsState.IDLE
            onDone()
        }
    }
}
