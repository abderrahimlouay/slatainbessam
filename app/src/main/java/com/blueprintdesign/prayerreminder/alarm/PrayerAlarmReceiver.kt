package com.blueprintdesign.prayerreminder.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.blueprintdesign.prayerreminder.di.ApplicationScope
import com.blueprintdesign.prayerreminder.notification.ReminderDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Receives every reminder alarm, delivers it, then arms the following one. */
@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var dispatcher: ReminderDispatcher
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val payload = ReminderPayload.fromIntent(intent)
        val pending = goAsync()
        scope.launch {
            try {
                if (payload != null) runCatching { dispatcher.deliver(payload) }
                // Re-arm from the fired trigger time so the same event can never fire twice.
                val after = payload?.takeIf { it.source == ReminderPayload.Source.SCHEDULED }?.triggerAt
                scheduler.rescheduleNext(after)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.blueprintdesign.prayerreminder.action.FIRE_REMINDER"
    }
}
