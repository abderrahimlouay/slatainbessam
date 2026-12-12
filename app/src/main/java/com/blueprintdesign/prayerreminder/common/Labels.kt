package com.blueprintdesign.prayerreminder.common

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.domain.model.CalculationMethodType
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.ThemeMode
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern

/** Resource mappings for domain enums, shared by UI, notifications and the widget. */

@get:StringRes
val Prayer.labelRes: Int
    get() = when (this) {
        Prayer.FAJR -> R.string.prayer_fajr
        Prayer.SUNRISE -> R.string.prayer_sunrise
        Prayer.DHUHR -> R.string.prayer_dhuhr
        Prayer.ASR -> R.string.prayer_asr
        Prayer.MAGHRIB -> R.string.prayer_maghrib
        Prayer.ISHA -> R.string.prayer_isha
    }

/** Dhuhr is called Jumu’ah on Fridays. */
@StringRes
fun Prayer.labelResOn(date: java.time.LocalDate): Int =
    if (this == Prayer.DHUHR && date.dayOfWeek == java.time.DayOfWeek.FRIDAY) R.string.prayer_jumuah else labelRes

@get:StringRes
val ReminderMode.labelRes: Int
    get() = when (this) {
        ReminderMode.RING_VIBRATE -> R.string.mode_ring_vibrate
        ReminderMode.RING -> R.string.mode_ring
        ReminderMode.VIBRATE -> R.string.mode_vibrate
        ReminderMode.SILENT -> R.string.mode_silent
    }

@get:StringRes
val ReminderMode.shortLabelRes: Int
    get() = when (this) {
        ReminderMode.RING_VIBRATE -> R.string.mode_short_ring_vibrate
        ReminderMode.RING -> R.string.mode_short_ring
        ReminderMode.VIBRATE -> R.string.mode_short_vibrate
        ReminderMode.SILENT -> R.string.mode_short_silent
    }

@get:StringRes
val ReminderMode.channelNameRes: Int
    get() = when (this) {
        ReminderMode.RING_VIBRATE -> R.string.channel_ring_vibrate
        ReminderMode.RING -> R.string.channel_ring
        ReminderMode.VIBRATE -> R.string.channel_vibrate
        ReminderMode.SILENT -> R.string.channel_silent
    }

@get:StringRes
val RingTone.labelRes: Int
    get() = when (this) {
        RingTone.SOFT_CHIME -> R.string.tone_soft_chime
        RingTone.CRYSTAL_BELL -> R.string.tone_crystal_bell
        RingTone.GENTLE_HARP -> R.string.tone_gentle_harp
        RingTone.MORNING_DEW -> R.string.tone_morning_dew
    }

@get:RawRes
val RingTone.rawRes: Int
    get() = when (this) {
        RingTone.SOFT_CHIME -> R.raw.tone_soft_chime
        RingTone.CRYSTAL_BELL -> R.raw.tone_crystal_bell
        RingTone.GENTLE_HARP -> R.raw.tone_gentle_harp
        RingTone.MORNING_DEW -> R.raw.tone_morning_dew
    }

@get:StringRes
val VibrationPattern.labelRes: Int
    get() = when (this) {
        VibrationPattern.SHORT -> R.string.vib_short
        VibrationPattern.DOUBLE -> R.string.vib_double
        VibrationPattern.LONG -> R.string.vib_long
        VibrationPattern.GENTLE_WAVE -> R.string.vib_gentle_wave
    }

@get:StringRes
val CalculationMethodType.labelRes: Int
    get() = when (this) {
        CalculationMethodType.ALGERIA -> R.string.method_algeria
        CalculationMethodType.MWL -> R.string.method_mwl
        CalculationMethodType.UMM_AL_QURA -> R.string.method_umm_al_qura
        CalculationMethodType.EGYPTIAN -> R.string.method_egyptian
    }

@get:StringRes
val CalculationMethodType.descriptionRes: Int
    get() = when (this) {
        CalculationMethodType.ALGERIA -> R.string.method_algeria_desc
        CalculationMethodType.MWL -> R.string.method_mwl_desc
        CalculationMethodType.UMM_AL_QURA -> R.string.method_umm_al_qura_desc
        CalculationMethodType.EGYPTIAN -> R.string.method_egyptian_desc
    }

@get:StringRes
val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
