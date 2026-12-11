package com.blueprintdesign.prayerreminder

import android.app.Application
import com.blueprintdesign.prayerreminder.alarm.ReminderScheduler
import com.blueprintdesign.prayerreminder.common.withAppLanguage
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.di.ApplicationScope
import com.blueprintdesign.prayerreminder.notification.NotificationChannels
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PrayerReminderApp : Application() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensure(this)
        // Any settings change (location, method, per-prayer config, language…) recomputes and re-arms
        // the next alarm. This also runs on every process start, which heals a missed reschedule.
        scope.launch {
            settingsRepository.settings.collectLatest { settings ->
                NotificationChannels.ensure(withAppLanguage(settings.languageTag))
                scheduler.rescheduleNext()
            }
        }
    }
}
