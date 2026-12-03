package com.developbettersolutions.miqaat.service

/** A geographic point plus the civil time zone used to format its prayer times. */
data class Location(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
) {
    companion object {
        val MECCA = Location("Mecca", 21.4225, 39.8262, "Asia/Riyadh")
        val LONDON = Location("London", 51.5074, -0.1278, "Europe/London")
    }
}

/**
 * Supplies the current location.
 *
 * TODO: replace [StubLocationProvider] with a FusedLocationProvider-backed
 * implementation (permissions, updates) plus a saved-location picker.
 */
interface LocationProvider {
    fun current(): Location
}

/** Hardcoded location, same placeholder the Expo scaffold uses (Mecca default). */
class StubLocationProvider(private val location: Location = Location.MECCA) : LocationProvider {
    override fun current(): Location = location
}
