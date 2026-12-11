package com.blueprintdesign.prayerreminder.domain.model

import kotlinx.serialization.Serializable

/** Per-prayer reminder settings. */
@Serializable
data class PrayerReminderConfig(
    val enabled: Boolean = true,
    val mode: ReminderMode = ReminderMode.RING_VIBRATE,
    val tone: RingTone = RingTone.SOFT_CHIME,
    val vibration: VibrationPattern = VibrationPattern.DOUBLE,
    /** 0 = no pre-reminder; otherwise one of [PRE_REMINDER_CHOICES]. */
    val preReminderMinutes: Int = 0,
    val preReminderMode: ReminderMode = ReminderMode.VIBRATE,
    /** Manual correction applied to the computed time, in minutes (−30…+30). */
    val adjustmentMinutes: Int = 0,
) {
    companion object {
        val PRE_REMINDER_CHOICES = listOf(5, 10, 15, 20, 30)
        const val MAX_ADJUSTMENT = 30

        fun defaultFor(prayer: Prayer): PrayerReminderConfig =
            if (prayer == Prayer.SUNRISE) {
                PrayerReminderConfig(enabled = false, mode = ReminderMode.SILENT)
            } else {
                PrayerReminderConfig()
            }
    }
}
