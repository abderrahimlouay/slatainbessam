package com.blueprintdesign.prayerreminder.notification

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.channelNameRes
import com.blueprintdesign.prayerreminder.common.rawRes
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern

/**
 * One channel per reminder mode, because a channel's sound and vibration can't be changed after creation.
 *
 * In the normal path the app plays the user's chosen tone/pattern itself (foreground service) and posts
 * the notification silently; the channel's own sound/vibration is the fallback used only if the service
 * can't start. "_dnd" twins are created only once Do Not Disturb access is granted, because Android
 * honours setBypassDnd() only for apps holding that access at channel creation time.
 */
object NotificationChannels {
    const val GROUP_ID = "prayer_reminders"
    /** Quiet channel for the ongoing "next prayer" countdown. */
    const val STATUS_ID = "status_next_prayer"
    private const val PREFIX = "reminder_"
    private const val DND_SUFFIX = "_dnd"

    fun idFor(mode: ReminderMode, bypassDnd: Boolean): String =
        PREFIX + mode.name.lowercase() + if (bypassDnd) DND_SUFFIX else ""

    fun allIds(includeDnd: Boolean): List<String> =
        ReminderMode.entries.flatMap { mode ->
            listOfNotNull(idFor(mode, false), idFor(mode, true).takeIf { includeDnd })
        }

    /** Idempotent: creating an existing channel only updates its name/description. */
    fun ensure(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannelGroup(NotificationChannelGroup(GROUP_ID, context.getString(R.string.channel_group)))
        val withDnd = nm.isNotificationPolicyAccessGranted
        val channels = ReminderMode.entries.flatMap { mode ->
            listOfNotNull(build(context, mode, bypassDnd = false), if (withDnd) build(context, mode, bypassDnd = true) else null)
        }
        nm.createNotificationChannels(channels)
        nm.createNotificationChannel(
            NotificationChannel(STATUS_ID, context.getString(R.string.channel_status), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.channel_status_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
        )
    }

    private fun build(context: Context, mode: ReminderMode, bypassDnd: Boolean): NotificationChannel {
        val baseName = context.getString(mode.channelNameRes)
        val name = if (bypassDnd) context.getString(R.string.channel_dnd_suffix, baseName) else baseName
        val importance = if (mode == ReminderMode.SILENT) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_HIGH
        return NotificationChannel(idFor(mode, bypassDnd), name, importance).apply {
            description = context.getString(R.string.channel_desc)
            group = GROUP_ID
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            if (mode.rings) {
                setSound(toneUri(context, RingTone.SOFT_CHIME), alarmAudioAttributes())
            } else {
                setSound(null, null)
            }
            enableVibration(mode.vibrates)
            if (mode.vibrates) vibrationPattern = VibrationPattern.DOUBLE.timings
            if (bypassDnd) setBypassDnd(true)
        }
    }

    fun toneUri(context: Context, tone: RingTone): Uri =
        Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(context.resources.getResourceTypeName(tone.rawRes))
            .appendPath(context.resources.getResourceEntryName(tone.rawRes))
            .build()

    /** Alarm usage: the volume follows the phone's alarm stream. */
    fun alarmAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
}
