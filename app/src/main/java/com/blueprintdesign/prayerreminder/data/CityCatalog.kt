package com.blueprintdesign.prayerreminder.data

import androidx.annotation.StringRes
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.domain.model.SavedLocation
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class City(
    val id: String,
    @param:StringRes val nameRes: Int,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String = SavedLocation.ALGIERS_ZONE,
) {
    fun toLocation(label: String) = SavedLocation(id, label, latitude, longitude, zoneId)
}

/** Built-in, offline list: Aïn Bessem, the rest of Bouira wilaya, and major Algerian cities. */
object CityCatalog {
    val cities: List<City> = listOf(
        City("ain_bessem", R.string.city_ain_bessem, 36.30, 3.67),
        City("bouira", R.string.city_bouira, 36.3750, 3.9000),
        City("sour_el_ghozlane", R.string.city_sour_el_ghozlane, 36.1478, 3.6906),
        City("lakhdaria", R.string.city_lakhdaria, 36.5639, 3.5936),
        City("mchedallah", R.string.city_mchedallah, 36.3667, 4.2667),
        City("algiers", R.string.city_algiers, 36.7538, 3.0588),
        City("blida", R.string.city_blida, 36.4700, 2.8277),
        City("medea", R.string.city_medea, 36.2642, 2.7539),
        City("tizi_ouzou", R.string.city_tizi_ouzou, 36.7169, 4.0497),
        City("bejaia", R.string.city_bejaia, 36.7509, 5.0567),
        City("bordj_bou_arreridj", R.string.city_bordj_bou_arreridj, 36.0732, 4.7630),
        City("msila", R.string.city_msila, 35.7058, 4.5419),
        City("setif", R.string.city_setif, 36.1911, 5.4137),
        City("djelfa", R.string.city_djelfa, 34.6704, 3.2630),
        City("constantine", R.string.city_constantine, 36.3650, 6.6147),
        City("annaba", R.string.city_annaba, 36.9000, 7.7667),
        City("batna", R.string.city_batna, 35.5550, 6.1741),
        City("biskra", R.string.city_biskra, 34.8504, 5.7280),
        City("chlef", R.string.city_chlef, 36.1650, 1.3340),
        City("oran", R.string.city_oran, 35.6971, -0.6308),
        City("tlemcen", R.string.city_tlemcen, 34.8783, -1.3150),
        City("ghardaia", R.string.city_ghardaia, 32.4900, 3.6700),
        City("ouargla", R.string.city_ouargla, 31.9493, 5.3250),
        City("bechar", R.string.city_bechar, 31.6167, -2.2167),
        City("tamanrasset", R.string.city_tamanrasset, 22.7850, 5.5228),
    )

    fun byId(id: String?): City? = cities.firstOrNull { it.id == id }

    /** Nearest catalog city within [maxKm], used to name a GPS fix without any network geocoding. */
    fun nearest(latitude: Double, longitude: Double, maxKm: Double = 15.0): City? =
        cities.map { it to distanceKm(latitude, longitude, it.latitude, it.longitude) }
            .filter { it.second <= maxKm }
            .minByOrNull { it.second }
            ?.first

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * 6371.0 * asin(sqrt(a))
    }
}
