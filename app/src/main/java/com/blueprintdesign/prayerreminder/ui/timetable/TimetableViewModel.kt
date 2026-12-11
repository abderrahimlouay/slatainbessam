package com.blueprintdesign.prayerreminder.ui.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

data class TimetableUiState(val month: YearMonth, val today: LocalDate, val days: List<PrayerDay>, val hijriOffset: Int)

@HiltViewModel
class TimetableViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val clock: Clock,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now(clock))

    val state: StateFlow<TimetableUiState?> = combine(settingsRepository.settings, month) { settings, ym ->
        val today = LocalDate.now(clock.withZone(ZoneId.of(settings.location.zoneId)))
        TimetableUiState(
            month = ym,
            today = today,
            days = calculator.computeMonth(ym, settings.location, settings.method, settings.adjustments),
            hijriOffset = settings.hijriOffsetDays,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun previousMonth() = month.update { it.minusMonths(1) }
    fun nextMonth() = month.update { it.plusMonths(1) }
}
