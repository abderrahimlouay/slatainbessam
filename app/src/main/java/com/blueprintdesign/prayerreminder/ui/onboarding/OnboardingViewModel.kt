package com.blueprintdesign.prayerreminder.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val location: StateFlow<SavedLocation?> = settingsRepository.settings
        .map { it.location }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun finish() {
        viewModelScope.launch { settingsRepository.update { it.copy(onboardingDone = true) } }
    }
}
