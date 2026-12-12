package com.blueprintdesign.prayerreminder.notification

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.blueprintdesign.prayerreminder.MainActivity
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.alarm.StatusRefreshReceiver
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.common.labelResOn
import com.blueprintdesign.prayerreminder.common.withAppLanguage
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.reminder.PrayerStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The ongoing "next prayer" notification: a live countdown to the adhan, then to the iqama.
 *
 * The countdown is a notification chronometer, so the system ticks it without waking the app.
 * The app only re-posts at each phase change (adhan, iqama), through a non-wakeup alarm: while
 * the phone sleeps nobody sees the notification, and the alarm is delivered as soon as it wakes.
 */
@Singleton
class StatusNotifier @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val clock: Clock,
) {
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    suspend fun refresh() {
        val settings = settingsRepository.current()
        if (!settings.statusNotification || !settings.onboardingDone) {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
            alarmManager.cancel(refreshIntent())
            return
        }
        val zone = ZoneId.of(settings.location.zoneId)
        val now = ZonedDateTime.now(clock).withZoneSameInstant(zone)
        val status = PrayerStatus.at(now, settings) { calculator.compute(it, settings.location, settings.method, settings.adjustments) }

        scheduleRefresh(status.target.toInstant().toEpochMilli())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, build(status, settings))
    }

    private fun build(status: PrayerStatus, settings: AppSettings): Notification {
        val context = appContext.withAppLanguage(settings.languageTag)
        val digits = settings.arabicDigits
        val name = context.getString(status.prayer.labelResOn(status.adhan.toLocalDate()))
        val adhanTime = Formatting.time(context, status.adhan, digits)
        val (title, text) = when (status) {
            is PrayerStatus.UntilAdhan ->
                context.getString(R.string.status_adhan_title, name, adhanTime) to
                    context.getString(R.string.status_adhan_text)
            is PrayerStatus.UntilIqama ->
                context.getString(R.string.status_iqama_title, name, Formatting.time(context, status.iqama, digits)) to
                    context.getString(R.string.status_iqama_text, adhanTime)
        }
        return NotificationCompat.Builder(context, NotificationChannels.STATUS_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(ContextCompat.getColor(context, R.color.brand_emerald))
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(Formatting.locationName(context, settings.location))
            // Live countdown drawn by the system, no app wake-ups needed.
            .setWhen(status.target.toInstant().toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setLocalOnly(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Android 16+: show as a Live Update with a status-bar chip when the system allows it.
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(name)
            .setContentIntent(openAppIntent(context))
            .build()
    }

    private fun scheduleRefresh(atMillis: Long) {
        val pending = refreshIntent()
        // RTC (not _WAKEUP): delivered on time while the phone is awake, else as soon as it wakes.
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            try {
                alarmManager.setExact(AlarmManager.RTC, atMillis + REFRESH_DELAY_MS, pending)
                return
            } catch (_: SecurityException) {
                // Revoked between the check and the call: fall through.
            }
        }
        alarmManager.setWindow(AlarmManager.RTC, atMillis + REFRESH_DELAY_MS, 60_000L, pending)
    }

    private fun refreshIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        REQUEST_CODE,
        Intent(appContext, StatusRefreshReceiver::class.java).setAction(StatusRefreshReceiver.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_CODE,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val NOTIFICATION_ID = 7
        const val REQUEST_CODE = 60
        /** Lands just after the boundary so the recomputed status is already the next phase. */
        const val REFRESH_DELAY_MS = 500L
    }
}
