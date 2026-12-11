package com.blueprintdesign.prayerreminder.domain.model

import kotlinx.serialization.Serializable

/**
 * A place prayer times are computed for. [cityId] references the built-in city catalog
 * (localized name); when null the location came from GPS and [label] is shown instead.
 */
@Serializable
data class SavedLocation(
    val cityId: String?,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
) {
    companion object {
        const val ALGIERS_ZONE = "Africa/Algiers"

        val AIN_BESSEM = SavedLocation(
            cityId = "ain_bessem",
            label = "Aïn Bessem",
            latitude = 36.30,
            longitude = 3.67,
            zoneId = ALGIERS_ZONE,
        )
    }
}
