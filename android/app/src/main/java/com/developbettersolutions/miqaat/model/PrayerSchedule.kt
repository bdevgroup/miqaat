package com.developbettersolutions.miqaat.model

import java.time.Instant

/** A marker and its absolute (UTC) instant on a given day. */
data class PrayerTime(val prayer: Prayer, val time: Instant)

/**
 * One day's ordered prayer times for a location, as absolute instants plus the
 * location's civil time zone (used only for display formatting).
 */
data class PrayerSchedule(
    val times: List<PrayerTime>,
    val zoneId: String,
) {
    /**
     * The next upcoming marker relative to [now], or null if all have passed
     * (callers roll over to tomorrow's Fajr, like the desktop `useNextPrayer`).
     */
    fun next(now: Instant = Instant.now()): PrayerTime? =
        times.firstOrNull { it.time.isAfter(now) }

    /** The marker currently in effect (most recently passed), or null before Fajr. */
    fun current(now: Instant = Instant.now()): PrayerTime? =
        times.lastOrNull { !it.time.isAfter(now) }
}
