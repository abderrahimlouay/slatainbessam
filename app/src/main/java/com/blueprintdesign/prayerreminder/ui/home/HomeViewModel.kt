package com.blueprintdesign.prayerreminder.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blueprintdesign.prayerreminder.data.ReliabilityChecker
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerDay
import com.blueprintdesign.prayerreminder.domain.model.PrayerReminderConfig
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern
import com.blueprintdesign.prayerreminder.domain.reminder.NextReminderFinder
import com.blueprintdesign.prayerreminder.notification.AlertPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

data class HomeUiState(
    val settings: AppSettings,
    val today: PrayerDay,
    val now: ZonedDateTime,
    val nextPrayer: Prayer,
    val nextTime: ZonedDateTime,
    val hasReliabilityIssue: Boolean,
) {
    val remaining: Duration get() = Duration.between(now, nextTime).coerceAtLeast(Duration.ZERO)
}

private fun Duration.coerceAtLeast(min: Duration) = if (this < min) min else this

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val reliabilityChecker: ReliabilityChecker,
    private val player: AlertPlayer,
    private val clock: Clock,
) : ViewModel() {

    private val reliabilityIssue = MutableStateFlow(false)
    private var cacheKey: Pair<LocalDate, AppSettings>? = null
    private var cachedDays: Pair<PrayerDay, PrayerDay>? = null

    /** Emits once per second, aligned to the start of each second for a smooth countdown. */
    private val ticker: Flow<Instant> = flow {
        while (true) {
            val now = Instant.now(clock)
            emit(now)
            delay(1000 - now.toEpochMilli() % 1000)
        }
    }

    val state: StateFlow<HomeUiState?> = combine(settingsRepository.settings, ticker, reliabilityIssue) { settings, instant, issue ->
        val zone = ZoneId.of(settings.location.zoneId)
        val now = instant.atZone(zone)
        val (today, tomorrow) = days(now.toLocalDate(), settings)
        val (next, nextTime) = NextReminderFinder.nextPrayer(now, today, tomorrow)
        HomeUiState(settings, today, now, next, nextTime, issue)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun days(date: LocalDate, settings: AppSettings): Pair<PrayerDay, PrayerDay> {
        val key = date to settings
        cachedDays?.takeIf { cacheKey == key }?.let { return it }
        val compute = { d: LocalDate -> calculator.compute(d, settings.location, settings.method, settings.adjustments) }
        return (compute(date) to compute(date.plusDays(1))).also {
            cacheKey = key
            cachedDays = it
        }
    }

    fun refreshReliability() {
        reliabilityIssue.value = reliabilityChecker.current().hasBlockingIssue
    }

    /** Quick toggle on the home list: a disabled prayer is switched on, otherwise the mode advances. */
    fun cycleMode(prayer: Prayer) = updatePrayer(prayer) { config ->
        if (!config.enabled) config.copy(enabled = true) else config.copy(mode = config.mode.next())
    }

    fun updatePrayer(prayer: Prayer, transform: (PrayerReminderConfig) -> PrayerReminderConfig) {
        viewModelScope.launch {
            settingsRepository.update { it.withConfig(prayer, transform(it.config(prayer))) }
        }
    }

    fun previewTone(tone: RingTone) = player.play(tone, null)

    fun previewVibration(pattern: VibrationPattern) = player.play(null, pattern)

    fun stopPreview() = player.stop()

    override fun onCleared() {
        player.stop()
    }
}
