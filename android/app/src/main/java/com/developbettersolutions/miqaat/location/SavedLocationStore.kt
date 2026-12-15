package com.developbettersolutions.miqaat.location

import android.content.Context
import com.developbettersolutions.miqaat.service.Location

/**
 * Persists the last resolved [Location] across launches via SharedPreferences,
 * so the app can show prayer times immediately on the next start without
 * waiting for a fresh device fix. A richer saved-location picker is a next step.
 */
class SavedLocationStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): Location? {
        val name = prefs.getString(KEY_NAME, null) ?: return null
        val zoneId = prefs.getString(KEY_ZONE, null) ?: return null
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAT, 0))
        val lng = Double.fromBits(prefs.getLong(KEY_LNG, 0))
        return Location(name, lat, lng, zoneId)
    }

    fun save(location: Location) {
        prefs.edit()
            .putString(KEY_NAME, location.name)
            .putString(KEY_ZONE, location.zoneId)
            .putLong(KEY_LAT, location.latitude.toRawBits())
            .putLong(KEY_LNG, location.longitude.toRawBits())
            .apply()
    }

    private companion object {
        const val PREFS = "miqaat_location"
        const val KEY_NAME = "name"
        const val KEY_ZONE = "zone"
        const val KEY_LAT = "lat"
        const val KEY_LNG = "lng"
    }
}
