package com.blueprintdesign.prayerreminder.domain.reminder

import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import java.time.DayOfWeek
import java.time.ZonedDateTime

/** What the device should actually do when a reminder fires. */
data class AlertPlan(
    val requestedMode: ReminderMode,
    val effectiveMode: ReminderMode,
    val bypassDnd: Boolean,
    val reason: SilencedReason?,
) {
    val playSound: Boolean get() = effectiveMode.rings
    val vibrate: Boolean get() = effectiveMode.vibrates
}

enum class SilencedReason { DO_NOT_DISTURB, FRIDAY_MORNING }

/**
 * Turns the user's per-prayer choice into the concrete alert, applying the global rules:
 * - "Silent on Friday morning until Jumu'ah": anything firing on Friday before Dhuhr is notification-only.
 * - Do Not Disturb is respected (notification-only) unless the user enabled "Override DND"
 *   and granted Do Not Disturb access.
 */
object ModeResolver {

    fun resolve(
        event: ReminderEvent,
        settings: AppSettings,
        dndActive: Boolean,
        dndAccessGranted: Boolean,
        dhuhrOfEventDay: ZonedDateTime,
    ): AlertPlan {
        val config = settings.config(event.prayer)
        val requested = if (event.kind == ReminderKind.PRE) config.preReminderMode else config.mode

        if (settings.fridaySilentUntilJumuah && isFridayMorning(event, dhuhrOfEventDay)) {
            return AlertPlan(requested, ReminderMode.SILENT, bypassDnd = false, reason = SilencedReason.FRIDAY_MORNING)
        }
        val canOverride = settings.overrideDnd && dndAccessGranted
        if (dndActive && !canOverride && requested != ReminderMode.SILENT) {
            return AlertPlan(requested, ReminderMode.SILENT, bypassDnd = false, reason = SilencedReason.DO_NOT_DISTURB)
        }
        return AlertPlan(requested, requested, bypassDnd = canOverride && dndActive, reason = null)
    }

    /** Friday, before Jumu'ah. The Dhuhr (Jumu'ah) reminder itself still alerts normally. */
    fun isFridayMorning(event: ReminderEvent, dhuhrOfEventDay: ZonedDateTime): Boolean {
        val trigger = event.triggerAt.withZoneSameInstant(dhuhrOfEventDay.zone)
        if (trigger.dayOfWeek != DayOfWeek.FRIDAY) return false
        if (event.prayer == Prayer.DHUHR && event.kind == ReminderKind.MAIN) return false
        return trigger.toInstant().isBefore(dhuhrOfEventDay.toInstant())
    }
}
