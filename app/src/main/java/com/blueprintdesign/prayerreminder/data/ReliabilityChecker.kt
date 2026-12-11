package com.blueprintdesign.prayerreminder.data

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.blueprintdesign.prayerreminder.alarm.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class Oem { XIAOMI, HUAWEI, SAMSUNG, OPPO, VIVO, OTHER }

data class ReliabilityState(
    val notificationsEnabled: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryUnrestricted: Boolean,
    val dndAccessGranted: Boolean,
    val oem: Oem,
) {
    /** The essentials; battery and DND are advisory. */
    val hasBlockingIssue: Boolean get() = !notificationsEnabled || !exactAlarmsAllowed
}

/** Reads the current state of everything that affects reminder delivery. */
@Singleton
class ReliabilityChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val alarmScheduler: AlarmScheduler,
) {
    fun current(): ReliabilityState {
        val power = context.getSystemService(PowerManager::class.java)
        val nm = context.getSystemService(NotificationManager::class.java)
        return ReliabilityState(
            notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            exactAlarmsAllowed = alarmScheduler.canScheduleExactAlarms(),
            batteryUnrestricted = power.isIgnoringBatteryOptimizations(context.packageName),
            dndAccessGranted = nm.isNotificationPolicyAccessGranted,
            oem = detectOem(),
        )
    }

    private fun detectOem(): Oem {
        val maker = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        return when {
            listOf("xiaomi", "redmi", "poco").any { it in maker } -> Oem.XIAOMI
            listOf("huawei", "honor").any { it in maker } -> Oem.HUAWEI
            "samsung" in maker -> Oem.SAMSUNG
            listOf("oppo", "realme", "oneplus").any { it in maker } -> Oem.OPPO
            listOf("vivo", "iqoo").any { it in maker } -> Oem.VIVO
            else -> Oem.OTHER
        }
    }
}
