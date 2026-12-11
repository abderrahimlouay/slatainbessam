package com.blueprintdesign.prayerreminder.notification

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Very short-lived foreground service ("shortService" type on Android 14+) that keeps the process
 * alive while one tone/vibration plays with the screen off, then detaches its notification
 * (which stays in the shade) and stops. It never runs for more than a few seconds.
 */
@AndroidEntryPoint
class ReminderService : Service() {

    @Inject lateinit var player: AlertPlayer

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finish(removeNotification = true)
            return START_NOT_STICKY
        }
        val notification = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_NOTIFICATION, Notification::class.java) }
        if (notification == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, notificationId, notification, type)

        val tone = intent.getStringExtra(EXTRA_TONE)?.let { runCatching { RingTone.valueOf(it) }.getOrNull() }
        val pattern = intent.getStringExtra(EXTRA_PATTERN)?.let { runCatching { VibrationPattern.valueOf(it) }.getOrNull() }
        player.play(tone, pattern) { finish(removeNotification = false) }
        return START_NOT_STICKY
    }

    private fun finish(removeNotification: Boolean) {
        player.stop()
        ServiceCompat.stopForeground(
            this,
            if (removeNotification) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH,
        )
        stopSelf()
    }

    /** Android 15+: the short-service time limit was reached (never expected: alerts last ≤ 5 s). */
    override fun onTimeout(startId: Int, fgsType: Int) {
        finish(removeNotification = false)
    }

    /** Android 14 variant of the same callback. */
    @Deprecated("Replaced by onTimeout(Int, Int) on Android 15")
    override fun onTimeout(startId: Int) {
        finish(removeNotification = false)
    }

    override fun onDestroy() {
        player.stop()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.blueprintdesign.prayerreminder.action.STOP_ALERT"
        private const val EXTRA_NOTIFICATION = "notification"
        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val EXTRA_TONE = "tone"
        private const val EXTRA_PATTERN = "pattern"

        fun startIntent(
            context: Context,
            notificationId: Int,
            notification: Notification,
            tone: RingTone?,
            pattern: VibrationPattern?,
        ): Intent = Intent(context, ReminderService::class.java)
            .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            .putExtra(EXTRA_NOTIFICATION, notification)
            .putExtra(EXTRA_TONE, tone?.name)
            .putExtra(EXTRA_PATTERN, pattern?.name)
    }
}
