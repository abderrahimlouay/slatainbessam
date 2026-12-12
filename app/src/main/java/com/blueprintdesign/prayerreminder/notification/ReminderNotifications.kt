package com.blueprintdesign.prayerreminder.notification

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.blueprintdesign.prayerreminder.MainActivity
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.alarm.NotificationActionReceiver
import com.blueprintdesign.prayerreminder.alarm.ReminderPayload
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.common.labelResOn
import com.blueprintdesign.prayerreminder.common.withAppLanguage
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.domain.reminder.AlertPlan
import com.blueprintdesign.prayerreminder.domain.reminder.SilencedReason
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotifications @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
) {
    /**
     * @param playedByApp true when the foreground service plays the tone/vibration itself; the
     * notification is then posted silently so the channel's fallback sound doesn't double up.
     */
    fun build(payload: ReminderPayload, plan: AlertPlan, settings: AppSettings, playedByApp: Boolean): Notification {
        val context = appContext.withAppLanguage(settings.languageTag)
        val digits = settings.arabicDigits
        val prayerName = context.getString(payload.prayer.labelResOn(payload.prayerDateTime.toLocalDate()))
        val time = Formatting.time(context, payload.prayerDateTime, digits)
        val minutesBefore = payload.minutesBefore

        val (title, text) = when {
            payload.source == ReminderPayload.Source.TEST ->
                context.getString(R.string.notif_test_title) to context.getString(R.string.notif_test_body)
            payload.kind == ReminderKind.PRE && minutesBefore > 0 ->
                context.getString(R.string.notif_pre_title, prayerName, Formatting.number(minutesBefore.toInt(), digits)) to
                    context.getString(R.string.notif_pre_body, prayerName, time)
            else ->
                context.getString(R.string.notif_main_title, prayerName) to
                    context.getString(R.string.notif_main_body, prayerName, time)
        }

        val builder = NotificationCompat.Builder(context, NotificationChannels.idFor(plan.effectiveMode, plan.bypassDnd))
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(ContextCompat.getColor(context, R.color.brand_emerald))
            .setContentTitle(title)
            .setContentText(text)
            .setWhen(payload.prayerTime.toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (plan.bypassDnd) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .setDeleteIntent(actionIntent(context, NotificationActionReceiver.ACTION_DISMISS, payload))
            .setSilent(playedByApp)

        when (plan.reason) {
            SilencedReason.DO_NOT_DISTURB -> builder.setSubText(context.getString(R.string.notif_silenced_dnd))
            SilencedReason.FRIDAY_MORNING -> builder.setSubText(context.getString(R.string.notif_silenced_friday))
            null -> Unit
        }
        if (settings.snoozeEnabled && payload.source != ReminderPayload.Source.TEST) {
            builder.addAction(
                0,
                context.getString(R.string.notif_snooze, Formatting.number(settings.snoozeMinutes, digits)),
                actionIntent(context, NotificationActionReceiver.ACTION_SNOOZE, payload),
            )
        }
        builder.addAction(0, context.getString(R.string.notif_dismiss), actionIntent(context, NotificationActionReceiver.ACTION_DISMISS, payload))
        return builder.build()
    }

    /** Posts directly (no service). Used for silent reminders and as the fallback path. */
    fun post(payload: ReminderPayload, plan: AlertPlan, settings: AppSettings) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            return
        }
        NotificationManagerCompat.from(appContext)
            .notify(payload.notificationId, build(payload, plan, settings, playedByApp = false))
    }

    fun cancel(notificationId: Int) = NotificationManagerCompat.from(appContext).cancel(notificationId)

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun actionIntent(context: Context, action: String, payload: ReminderPayload): PendingIntent {
        val intent = payload.writeTo(Intent(context, NotificationActionReceiver::class.java).setAction(action))
        val requestCode = payload.notificationId * 10 + if (action == NotificationActionReceiver.ACTION_SNOOZE) 1 else 2
        return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
