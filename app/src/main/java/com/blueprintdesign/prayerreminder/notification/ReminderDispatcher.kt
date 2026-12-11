package com.blueprintdesign.prayerreminder.notification

import android.app.NotificationManager
import android.content.Context
import androidx.core.content.ContextCompat
import com.blueprintdesign.prayerreminder.alarm.ReminderPayload
import com.blueprintdesign.prayerreminder.alarm.ReminderScheduler
import com.blueprintdesign.prayerreminder.common.withAppLanguage
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerReminderConfig
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern
import com.blueprintdesign.prayerreminder.domain.reminder.ModeResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Turns a fired alarm into a ring/vibration + notification, applying DND and Friday rules. */
@Singleton
class ReminderDispatcher @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifications: ReminderNotifications,
    private val clock: Clock,
) {
    suspend fun deliver(payload: ReminderPayload) {
        val now = Instant.now(clock)
        // An alarm delivered very late (phone was off, clock changed) would be confusing: skip it.
        if (Duration.between(payload.triggerAt, now) > STALE_AFTER) return

        val stored = settingsRepository.current()
        val settings = if (payload.source == ReminderPayload.Source.TEST) testSettings(stored) else stored
        NotificationChannels.ensure(context.withAppLanguage(settings.languageTag))

        val nm = context.getSystemService(NotificationManager::class.java)
        val filter = nm.currentInterruptionFilter
        val dndActive = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN

        val zone = payload.zone
        val event = ReminderEvent(payload.prayer, payload.kind, payload.triggerAt.atZone(zone), payload.prayerDateTime)
        val dhuhr = scheduler.day(event.triggerAt.toLocalDate(), settings)[Prayer.DHUHR]
        val plan = ModeResolver.resolve(event, settings, dndActive, nm.isNotificationPolicyAccessGranted, dhuhr)

        val config = settings.config(payload.prayer)
        val tone = config.tone.takeIf { plan.playSound }
        val pattern = config.vibration.takeIf { plan.vibrate }
        if (tone == null && pattern == null) {
            notifications.post(payload, plan, settings)
            return
        }
        val notification = notifications.build(payload, plan, settings, playedByApp = true)
        try {
            ContextCompat.startForegroundService(
                context,
                ReminderService.startIntent(context, payload.notificationId, notification, tone, pattern),
            )
        } catch (_: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException (a subclass): let the channel itself alert.
            notifications.post(payload, plan, settings)
        }
    }

    /** The test reminder always uses ring + vibrate with the default tone, but still honours DND. */
    private fun testSettings(settings: AppSettings) = settings
        .withConfig(
            Prayer.DHUHR,
            PrayerReminderConfig(mode = ReminderMode.RING_VIBRATE, tone = RingTone.SOFT_CHIME, vibration = VibrationPattern.DOUBLE),
        )
        .copy(fridaySilentUntilJumuah = false)

    private companion object {
        val STALE_AFTER: Duration = Duration.ofMinutes(10)
    }
}
