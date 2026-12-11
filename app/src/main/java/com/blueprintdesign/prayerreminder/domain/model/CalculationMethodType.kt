package com.blueprintdesign.prayerreminder.domain.model

/** Supported calculation conventions. ALGERIA is the default (Fajr 18°, Isha 17°, standard Asr). */
enum class CalculationMethodType {
    ALGERIA,
    MWL,
    UMM_AL_QURA,
    EGYPTIAN,
}
