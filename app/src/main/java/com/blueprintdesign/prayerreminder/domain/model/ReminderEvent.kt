package com.blueprintdesign.prayerreminder.domain.model

import java.time.ZonedDateTime

enum class ReminderKind { MAIN, PRE }

/** One scheduled alert: either at the prayer time or N minutes before it. */
data class ReminderEvent(
    val prayer: Prayer,
    val kind: ReminderKind,
    val triggerAt: ZonedDateTime,
    val prayerTime: ZonedDateTime,
) {
    val minutesBefore: Long
        get() = java.time.Duration.between(triggerAt, prayerTime).toMinutes()
}
