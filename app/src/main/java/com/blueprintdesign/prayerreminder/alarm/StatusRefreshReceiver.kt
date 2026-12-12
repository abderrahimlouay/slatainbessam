package com.blueprintdesign.prayerreminder.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.blueprintdesign.prayerreminder.di.ApplicationScope
import com.blueprintdesign.prayerreminder.notification.StatusNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Moves the "next prayer" notification to its next phase at each adhan and iqama. */
@AndroidEntryPoint
class StatusRefreshReceiver : BroadcastReceiver() {

    @Inject lateinit var statusNotifier: StatusNotifier
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH) return
        val pending = goAsync()
        scope.launch {
            try {
                runCatching { statusNotifier.refresh() }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.blueprintdesign.prayerreminder.action.REFRESH_STATUS"
    }
}
