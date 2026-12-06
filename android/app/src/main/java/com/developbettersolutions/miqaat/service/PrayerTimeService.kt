package com.developbettersolutions.miqaat.service

import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.model.PrayerSchedule
import com.developbettersolutions.miqaat.model.PrayerTime
import java.time.LocalTime

/**
 * Computes a day's [PrayerSchedule] for a location.
 *
 * TODO (parity): port the desktop server's Aladhan-method -> parameter mapping
 * (`server/src/prayer-times/adhan-compute.ts`) and the `adhan` algorithm to
 * Kotlin, covered by a parity test against the canonical fixtures so Android,
 * iOS, desktop, and the Expo scaffold agree to the minute.
 */
interface PrayerTimeService {
    fun schedule(location: Location): PrayerSchedule
}

/**
 * Placeholder returning fixed, plausible times so the UI renders during
 * scaffolding. NOT astronomically correct: replace with the real port.
 */
class StubPrayerTimeService : PrayerTimeService {
    override fun schedule(location: Location): PrayerSchedule = PrayerSchedule(
        times = listOf(
            PrayerTime(Prayer.FAJR, LocalTime.of(5, 12)),
            PrayerTime(Prayer.SUNRISE, LocalTime.of(6, 34)),
            PrayerTime(Prayer.DHUHR, LocalTime.of(12, 18)),
            PrayerTime(Prayer.ASR, LocalTime.of(15, 41)),
            PrayerTime(Prayer.MAGHRIB, LocalTime.of(18, 2)),
            PrayerTime(Prayer.ISHA, LocalTime.of(19, 24)),
        ),
        zoneId = location.zoneId,
    )
}
