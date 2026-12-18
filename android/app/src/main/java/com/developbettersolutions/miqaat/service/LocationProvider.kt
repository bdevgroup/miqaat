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
        val MADINAH = Location("Madinah", 24.4672, 39.6111, "Asia/Riyadh")
        val ISTANBUL = Location("Istanbul", 41.0082, 28.9784, "Europe/Istanbul")
        val CAIRO = Location("Cairo", 30.0444, 31.2357, "Africa/Cairo")
        val LONDON = Location("London", 51.5074, -0.1278, "Europe/London")
        val NEW_YORK = Location("New York", 40.7128, -74.0060, "America/New_York")
        val JAKARTA = Location("Jakarta", -6.2088, 106.8456, "Asia/Jakarta")

        /** Offline quick-pick presets for the Settings location section (iOS parity). */
        val PRESETS = listOf(MECCA, MADINAH, ISTANBUL, CAIRO, LONDON, NEW_YORK, JAKARTA)

        /** Location shown before a device fix or a saved location is available. */
        val DEFAULT = MECCA
    }
}
