package com.blueprintdesign.prayerreminder.ui.reliability

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.alarm.ReminderScheduler
import com.blueprintdesign.prayerreminder.data.ReliabilityChecker
import com.blueprintdesign.prayerreminder.data.ReliabilityState
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import javax.inject.Inject

data class ReliabilityUiState(
    val checks: ReliabilityState? = null,
    val nextReminder: ReminderEvent? = null,
    val nextLoaded: Boolean = false,
    val testScheduledAt: ZonedDateTime? = null,
)

/** Shared by the reliability checklist and the onboarding permissions step. */
@HiltViewModel
class ReliabilityViewModel @Inject constructor(
    private val checker: ReliabilityChecker,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    private val _state = MutableStateFlow(ReliabilityUiState())
    val state: StateFlow<ReliabilityUiState> = _state.asStateFlow()

    /** Call on every resume: the user may have just changed something in system settings. */
    fun refresh() {
        _state.update { it.copy(checks = checker.current()) }
        viewModelScope.launch {
            // Re-arm too: granting exact alarms upgrades an inexact pending alarm to an exact one.
            val next = scheduler.rescheduleNext()
            _state.update { it.copy(nextReminder = next, nextLoaded = true) }
        }
    }

    fun scheduleTest() {
        viewModelScope.launch {
            val at = scheduler.scheduleTest()
            _state.update { it.copy(testScheduledAt = at) }
        }
    }
}
