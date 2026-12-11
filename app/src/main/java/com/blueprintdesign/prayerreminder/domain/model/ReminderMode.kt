package com.blueprintdesign.prayerreminder.domain.model

/** How a reminder alerts the user. There is deliberately no adhan option. */
enum class ReminderMode {
    RING_VIBRATE,
    RING,
    VIBRATE,
    SILENT;

    val rings: Boolean get() = this == RING_VIBRATE || this == RING
    val vibrates: Boolean get() = this == RING_VIBRATE || this == VIBRATE

    /** Order used by the quick toggle on the home screen. */
    fun next(): ReminderMode = entries[(ordinal + 1) % entries.size]
}
