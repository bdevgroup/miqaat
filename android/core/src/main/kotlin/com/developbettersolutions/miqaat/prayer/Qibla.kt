package com.developbettersolutions.miqaat.prayer

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Qibla bearing (degrees from TRUE north, 0..360) and great-circle distance to
 * the Kaaba in kilometres. A direct port of the iOS `Qibla.swift` (itself a port
 * of the desktop `server/src/qibla/qibla.controller.ts`), so the numbers match
 * to the digit across platforms.
 *
 * The bearing is a pure geographic azimuth: magnetic declination is NOT applied
 * here. The Android heading source adds `GeomagneticField.declination` to the
 * magnetic azimuth to get true north (iOS gets true heading from CoreLocation).
 */
data class Qibla(val bearing: Double, val distanceKm: Double) {
    companion object {
        const val MAKKAH_LAT = 21.4225
        const val MAKKAH_LNG = 39.8262
        private const val EARTH_RADIUS_KM = 6371.0

        fun from(latitude: Double, longitude: Double): Qibla = Qibla(
            bearing = bearing(latitude, longitude, MAKKAH_LAT, MAKKAH_LNG),
            distanceKm = haversine(latitude, longitude, MAKKAH_LAT, MAKKAH_LNG),
        )

        private fun toRad(d: Double): Double = d * Math.PI / 180.0
        private fun toDeg(r: Double): Double = r * 180.0 / Math.PI

        private fun bearing(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val phi1 = toRad(lat1)
            val phi2 = toRad(lat2)
            val dLng = toRad(lng2 - lng1)
            val y = sin(dLng) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLng)
            val br = toDeg(atan2(y, x))
            return (br + 360.0) % 360.0
        }

        private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val dLat = toRad(lat2 - lat1)
            val dLng = toRad(lng2 - lng1)
            val a = sin(dLat / 2).let { it * it } +
                cos(toRad(lat1)) * cos(toRad(lat2)) * sin(dLng / 2).let { it * it }
            return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
        }
    }
}
