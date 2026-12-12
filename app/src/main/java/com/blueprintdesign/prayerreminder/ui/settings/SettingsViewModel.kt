package com.blueprintdesign.prayerreminder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.ReliabilityChecker
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.CalculationMethodType
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val reliabilityChecker: ReliabilityChecker,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _dndAccess = MutableStateFlow(false)
    val dndAccess: StateFlow<Boolean> = _dndAccess.asStateFlow()

    fun refresh() {
        _dndAccess.value = reliabilityChecker.current().dndAccessGranted
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun setMethod(method: CalculationMethodType) = update { it.copy(method = method) }
    fun setTheme(theme: ThemeMode) = update { it.copy(theme = theme) }
    fun setLanguage(tag: String) = update { it.copy(languageTag = tag) }
    fun setDynamicColor(on: Boolean) = update { it.copy(dynamicColor = on) }
    fun setArabicDigits(on: Boolean) = update { it.copy(arabicDigits = on) }
    fun setFridaySilent(on: Boolean) = update { it.copy(fridaySilentUntilJumuah = on) }
    fun setSnooze(on: Boolean) = update { it.copy(snoozeEnabled = on) }
    fun setOverrideDnd(on: Boolean) = update { it.copy(overrideDnd = on) }
    fun setHijriOffset(days: Int) = update { it.copy(hijriOffsetDays = days.coerceIn(-2, 2)) }
    fun setStatusNotification(on: Boolean) = update { it.copy(statusNotification = on) }
    fun setIqama(prayer: Prayer, minutes: Int) = update { it.withIqama(prayer, minutes) }
}
