package com.blueprintdesign.prayerreminder.domain.model

/**
 * Vibration waveforms. [timings] alternate off/on durations in ms (starting with a delay),
 * [amplitudes] are 0–255 for each segment, as expected by VibrationEffect.createWaveform.
 */
enum class VibrationPattern(val timings: LongArray, val amplitudes: IntArray) {
    SHORT(longArrayOf(0, 300), intArrayOf(0, 200)),
    DOUBLE(longArrayOf(0, 250, 200, 250), intArrayOf(0, 200, 0, 200)),
    LONG(longArrayOf(0, 1200), intArrayOf(0, 180)),
    GENTLE_WAVE(
        longArrayOf(0, 200, 100, 300, 100, 400, 100, 300, 100, 200),
        intArrayOf(0, 60, 0, 120, 0, 180, 0, 120, 0, 60),
    );

    val totalDurationMs: Long get() = timings.sum()
}
