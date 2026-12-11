package com.blueprintdesign.prayerreminder.domain.model

/** The five daily prayers plus sunrise (shown for reference; its reminder is off by default). */
enum class Prayer {
    FAJR,
    SUNRISE,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA;

    val isObligatory: Boolean get() = this != SUNRISE

    companion object {
        val obligatory: List<Prayer> = entries.filter { it.isObligatory }
    }
}
