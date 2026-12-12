package com.blueprintdesign.prayerreminder

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.notification.NotificationChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationChannelsTest {

    private lateinit var context: Context
    private lateinit var nm: NotificationManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        nm = context.getSystemService(NotificationManager::class.java)
        NotificationChannels.ensure(context)
    }

    @Test
    fun createsOneChannelPerModeWithMatchingSoundAndVibration() {
        ReminderMode.entries.forEach { mode ->
            val channel = nm.getNotificationChannel(NotificationChannels.idFor(mode, bypassDnd = false))
            assertNotNull("missing channel for $mode", channel)
            assertEquals(NotificationChannels.GROUP_ID, channel.group)
            assertEquals("sound for $mode", mode.rings, channel.sound != null)
            assertEquals("vibration for $mode", mode.vibrates, channel.shouldVibrate())
            if (mode.rings) {
                // Plays on the alarm stream, so it follows the alarm volume.
                assertEquals(AudioAttributes.USAGE_ALARM, channel.audioAttributes.usage)
            }
            val expectedImportance = if (mode == ReminderMode.SILENT) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_HIGH
            assertEquals(expectedImportance, channel.importance)
        }
    }

    @Test
    fun dndBypassChannelsExistOnlyWithDndAccess() {
        val bypass = nm.getNotificationChannel(NotificationChannels.idFor(ReminderMode.RING, bypassDnd = true))
        if (nm.isNotificationPolicyAccessGranted) assertNotNull(bypass) else assertNull(bypass)
    }

    @Test
    fun ensureIsIdempotent() {
        val before = nm.notificationChannels.size
        NotificationChannels.ensure(context)
        NotificationChannels.ensure(context)
        assertEquals(before, nm.notificationChannels.size)
    }
}
