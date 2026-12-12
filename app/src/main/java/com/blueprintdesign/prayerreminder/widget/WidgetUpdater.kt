package com.blueprintdesign.prayerreminder.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.reminder.NextReminderFinder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Refreshes the home-screen widget, and arms a cheap non-wakeup alarm at the next prayer time so
 * the widget moves on to the following prayer even when that prayer's reminder is turned off.
 */
@Singleton
class WidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val calculator: PrayerTimesCalculator,
    private val clock: Clock,
) {
    suspend fun requestUpdate() {
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, PrayerWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        runCatching {
            val stamp = clock.millis()
            val widget = PrayerWidget()
            GlanceAppWidgetManager(context).getGlanceIds(PrayerWidget::class.java).forEach { id ->
                updateAppWidgetState(context, id) { it[REFRESH_STAMP] = stamp }
                widget.update(context, id)
            }
        }
        scheduleRefreshAtNextPrayer(ids)
    }

    private suspend fun scheduleRefreshAtNextPrayer(ids: IntArray) {
        val settings = settingsRepository.current()
        val zone = ZoneId.of(settings.location.zoneId)
        val now = ZonedDateTime.now(clock).withZoneSameInstant(zone)
        val day = { d: java.time.LocalDate -> calculator.compute(d, settings.location, settings.method, settings.adjustments) }
        val (_, nextTime) = NextReminderFinder.nextPrayer(now, day(now.toLocalDate()), day(now.toLocalDate().plusDays(1)))
        val intent = Intent(context, PrayerWidgetReceiver::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // RTC (not _WAKEUP): never wakes the phone, but delivered within a minute when it is awake.
        // A plain set() lets Android defer it by up to an hour, leaving a past prayer on screen.
        context.getSystemService(AlarmManager::class.java)
            .setWindow(AlarmManager.RTC, nextTime.toInstant().toEpochMilli() + 1_000, REFRESH_WINDOW_MS, pending)
    }

    private companion object {
        const val REQUEST_CODE = 50
        const val REFRESH_WINDOW_MS = 60_000L
    }
}
