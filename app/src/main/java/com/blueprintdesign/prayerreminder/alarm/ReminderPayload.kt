package com.blueprintdesign.prayerreminder.alarm

import android.content.Intent
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** What travels inside alarm / service / notification-action intents. */
data class ReminderPayload(
    val prayer: Prayer,
    val kind: ReminderKind,
    val triggerAt: Instant,
    val prayerTime: Instant,
    val zoneId: String,
    val source: Source,
) {
    enum class Source { SCHEDULED, SNOOZE, TEST }

    val notificationId: Int get() = if (source == Source.TEST) TEST_NOTIFICATION_ID else 100 + prayer.ordinal
    val zone: ZoneId get() = ZoneId.of(zoneId)
    val prayerDateTime: ZonedDateTime get() = prayerTime.atZone(zone)
    val minutesBefore: Long get() = java.time.Duration.between(triggerAt, prayerTime).toMinutes()

    fun writeTo(intent: Intent): Intent = intent
        .putExtra(EXTRA_PRAYER, prayer.name)
        .putExtra(EXTRA_KIND, kind.name)
        .putExtra(EXTRA_TRIGGER, triggerAt.toEpochMilli())
        .putExtra(EXTRA_PRAYER_TIME, prayerTime.toEpochMilli())
        .putExtra(EXTRA_ZONE, zoneId)
        .putExtra(EXTRA_SOURCE, source.name)

    companion object {
        const val TEST_NOTIFICATION_ID = 199
        private const val EXTRA_PRAYER = "prayer"
        private const val EXTRA_KIND = "kind"
        private const val EXTRA_TRIGGER = "trigger_at"
        private const val EXTRA_PRAYER_TIME = "prayer_time"
        private const val EXTRA_ZONE = "zone"
        private const val EXTRA_SOURCE = "source"

        fun from(event: ReminderEvent, source: Source = Source.SCHEDULED) = ReminderPayload(
            prayer = event.prayer,
            kind = event.kind,
            triggerAt = event.triggerAt.toInstant(),
            prayerTime = event.prayerTime.toInstant(),
            zoneId = event.prayerTime.zone.id,
            source = source,
        )

        fun fromIntent(intent: Intent?): ReminderPayload? {
            if (intent == null) return null
            return runCatching {
                ReminderPayload(
                    prayer = Prayer.valueOf(intent.getStringExtra(EXTRA_PRAYER)!!),
                    kind = ReminderKind.valueOf(intent.getStringExtra(EXTRA_KIND)!!),
                    triggerAt = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_TRIGGER, 0)),
                    prayerTime = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_PRAYER_TIME, 0)),
                    zoneId = intent.getStringExtra(EXTRA_ZONE)!!,
                    source = Source.valueOf(intent.getStringExtra(EXTRA_SOURCE)!!),
                )
            }.getOrNull()
        }
    }
}
