package com.blueprintdesign.prayerreminder.domain.model

import kotlinx.serialization.Serializable

/** Everything the user can configure, persisted as one JSON document in DataStore. */
@Serializable
data class AppSettings(
    val onboardingDone: Boolean = false,
    val location: SavedLocation = SavedLocation.AIN_BESSEM,
    val method: CalculationMethodType = CalculationMethodType.ALGERIA,
    val prayers: Map<Prayer, PrayerReminderConfig> = Prayer.entries.associateWith { PrayerReminderConfig.defaultFor(it) },
    val fridaySilentUntilJumuah: Boolean = false,
    val overrideDnd: Boolean = false,
    val snoozeEnabled: Boolean = true,
    val snoozeMinutes: Int = 5,
    /** BCP-47 tag ("ar", "fr", "en") or empty for the system language. */
    val languageTag: String = "",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val arabicDigits: Boolean = false,
    /** Correction for local moon sighting, in days (−2…+2). */
    val hijriOffsetDays: Int = 0,
) {
    fun config(prayer: Prayer): PrayerReminderConfig = prayers[prayer] ?: PrayerReminderConfig.defaultFor(prayer)

    fun withConfig(prayer: Prayer, config: PrayerReminderConfig): AppSettings =
        copy(prayers = prayers + (prayer to config))

    val adjustments: Map<Prayer, Int> get() = Prayer.entries.associateWith { config(it).adjustmentMinutes }
}
