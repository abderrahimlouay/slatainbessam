package com.blueprintdesign.prayerreminder.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.di.ApplicationScope
import com.blueprintdesign.prayerreminder.notification.ReminderNotifications
import com.blueprintdesign.prayerreminder.notification.ReminderService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** "Snooze" and "Dismiss" notification actions (dismiss is also the swipe-away delete intent). */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var notifications: ReminderNotifications
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val payload = ReminderPayload.fromIntent(intent) ?: return
        when (intent.action) {
            ACTION_DISMISS -> {
                context.stopService(Intent(context, ReminderService::class.java))
                notifications.cancel(payload.notificationId)
            }
            ACTION_SNOOZE -> {
                context.stopService(Intent(context, ReminderService::class.java))
                notifications.cancel(payload.notificationId)
                val pending = goAsync()
                scope.launch {
                    try {
                        scheduler.scheduleSnooze(payload, settingsRepository.current().snoozeMinutes)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE = "com.blueprintdesign.prayerreminder.action.SNOOZE"
        const val ACTION_DISMISS = "com.blueprintdesign.prayerreminder.action.DISMISS"
    }
}
