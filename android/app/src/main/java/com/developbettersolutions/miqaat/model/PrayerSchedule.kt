package com.developbettersolutions.miqaat.model

import java.time.LocalTime

/** A marker and its clock time on a given day. */
data class PrayerTime(val prayer: Prayer, val time: LocalTime)

/** One day's ordered prayer times for a location. */
data class PrayerSchedule(
    val times: List<PrayerTime>,
    val zoneId: String,
) {
    /**
     * The next upcoming marker relative to [now], or null if all have passed
     * today (callers roll over to tomorrow's Fajr, like the desktop
     * `useNextPrayer` logic this mirrors).
     *
     * java.time is available from API 26, the app's minSdk, with no desugaring.
     */
    fun next(now: LocalTime = LocalTime.now()): PrayerTime? =
        times.firstOrNull { it.time > now }
}
