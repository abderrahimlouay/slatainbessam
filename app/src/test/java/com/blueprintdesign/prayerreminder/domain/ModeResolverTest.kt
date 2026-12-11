package com.blueprintdesign.prayerreminder.domain

import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerReminderConfig
import com.blueprintdesign.prayerreminder.domain.model.ReminderEvent
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.domain.reminder.ModeResolver
import com.blueprintdesign.prayerreminder.domain.reminder.SilencedReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ModeResolverTest {

    private val zone = ZoneId.of("Africa/Algiers")
    // 2026-12-18 is a Friday, 2026-12-17 a Thursday.
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) = ZonedDateTime.of(LocalDateTime.of(y, m, d, h, min), zone)
    private val fridayDhuhr = at(2026, 12, 18, 12, 42)

    private fun event(prayer: Prayer, time: ZonedDateTime, kind: ReminderKind = ReminderKind.MAIN, pre: Long = 0) =
        ReminderEvent(prayer, kind, time.minusMinutes(pre), time)

    private fun resolve(
        e: ReminderEvent,
        s: AppSettings = AppSettings(),
        dnd: Boolean = false,
        access: Boolean = false,
        dhuhr: ZonedDateTime = fridayDhuhr,
    ) = ModeResolver.resolve(e, s, dnd, access, dhuhr)

    @Test
    fun usesPerPrayerModeForMainAndPreModeForPre() {
        val s = AppSettings().withConfig(
            Prayer.ASR,
            PrayerReminderConfig(mode = ReminderMode.RING, preReminderMinutes = 10, preReminderMode = ReminderMode.VIBRATE),
        )
        val asr = at(2026, 12, 17, 15, 16)
        assertEquals(ReminderMode.RING, resolve(event(Prayer.ASR, asr), s).effectiveMode)
        val pre = resolve(event(Prayer.ASR, asr, ReminderKind.PRE, 10), s)
        assertEquals(ReminderMode.VIBRATE, pre.effectiveMode)
        assertTrue(pre.vibrate)
        assertFalse(pre.playSound)
    }

    @Test
    fun dndSilencesUnlessOverrideEnabledAndAccessGranted() {
        val e = event(Prayer.ISHA, at(2026, 12, 17, 19, 1))
        val silenced = resolve(e, dnd = true)
        assertEquals(ReminderMode.SILENT, silenced.effectiveMode)
        assertEquals(SilencedReason.DO_NOT_DISTURB, silenced.reason)

        // Override enabled but access not granted → still silenced.
        assertEquals(ReminderMode.SILENT, resolve(e, AppSettings(overrideDnd = true), dnd = true, access = false).effectiveMode)

        val overridden = resolve(e, AppSettings(overrideDnd = true), dnd = true, access = true)
        assertEquals(ReminderMode.RING_VIBRATE, overridden.effectiveMode)
        assertTrue(overridden.bypassDnd)
        assertNull(overridden.reason)
    }

    @Test
    fun noDndMeansNoBypassChannel() {
        val plan = resolve(event(Prayer.ISHA, at(2026, 12, 17, 19, 1)), AppSettings(overrideDnd = true), dnd = false, access = true)
        assertFalse(plan.bypassDnd)
    }

    @Test
    fun fridayMorningIsSilentUntilJumuah() {
        val s = AppSettings(fridaySilentUntilJumuah = true)
        val fajr = resolve(event(Prayer.FAJR, at(2026, 12, 18, 6, 18)), s)
        assertEquals(ReminderMode.SILENT, fajr.effectiveMode)
        assertEquals(SilencedReason.FRIDAY_MORNING, fajr.reason)

        // A pre-reminder for Jumu'ah (before Dhuhr) is also quiet…
        assertEquals(ReminderMode.SILENT, resolve(event(Prayer.DHUHR, fridayDhuhr, ReminderKind.PRE, 15), s).effectiveMode)
        // …but the Jumu'ah (Dhuhr) reminder itself and later prayers ring normally.
        assertEquals(ReminderMode.RING_VIBRATE, resolve(event(Prayer.DHUHR, fridayDhuhr), s).effectiveMode)
        assertEquals(ReminderMode.RING_VIBRATE, resolve(event(Prayer.ASR, at(2026, 12, 18, 15, 15)), s).effectiveMode)
    }

    @Test
    fun fridayRuleOffOrOtherDayHasNoEffect() {
        val fajrFriday = event(Prayer.FAJR, at(2026, 12, 18, 6, 18))
        assertEquals(ReminderMode.RING_VIBRATE, resolve(fajrFriday).effectiveMode)
        val thursday = event(Prayer.FAJR, at(2026, 12, 17, 6, 17))
        assertEquals(
            ReminderMode.RING_VIBRATE,
            resolve(thursday, AppSettings(fridaySilentUntilJumuah = true), dhuhr = at(2026, 12, 17, 12, 41)).effectiveMode,
        )
    }

    @Test
    fun silentStaysSilentWithoutReason() {
        val s = AppSettings().withConfig(Prayer.FAJR, PrayerReminderConfig(mode = ReminderMode.SILENT))
        val plan = resolve(event(Prayer.FAJR, at(2026, 12, 17, 6, 17)), s, dnd = true)
        assertEquals(ReminderMode.SILENT, plan.effectiveMode)
        assertNull(plan.reason)
    }

    @Test
    fun quickToggleCyclesThroughAllModes() {
        var m = ReminderMode.RING_VIBRATE
        val seen = mutableListOf<ReminderMode>()
        repeat(4) { seen += m; m = m.next() }
        assertEquals(ReminderMode.entries.toList(), seen)
        assertEquals(ReminderMode.RING_VIBRATE, m)
    }
}
