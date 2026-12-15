package com.developbettersolutions.miqaat.service

/** A geographic point plus the civil time zone used to format its prayer times. */
data class Location(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
) {
    companion object {
        val MECCA = Location("Makkah", 21.4225, 39.8262, "Asia/Riyadh")
        val LONDON = Location("London", 51.5074, -0.1278, "Europe/London")

        /** Location shown before a device fix or a saved location is available. */
        val DEFAULT = MECCA
    }
}
