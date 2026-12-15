package com.developbettersolutions.miqaat.service

import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.model.PrayerSchedule
import com.developbettersolutions.miqaat.model.PrayerTime
import com.developbettersolutions.miqaat.prayer.ComputeOptions
import com.developbettersolutions.miqaat.prayer.DateComponents
import com.developbettersolutions.miqaat.prayer.computePrayerTimes
import java.time.LocalDate

/**
 * Computes a day's [PrayerSchedule] for a location, backed by the Kotlin adhan
 * port in `:core`. Results match the desktop server, the iOS app and the Expo
 * scaffold to the minute (see the `:core` parity test).
 */
interface PrayerTimeService {
    /**
     * Times for [civilDate] (the calendar day in the location's own time zone)
     * at [location], or null for polar day/night where they do not exist.
     */
    fun schedule(
        civilDate: LocalDate,
        location: Location,
        settings: CalculationSettings = CalculationSettings.DEFAULT,
    ): PrayerSchedule?
}

/** Real service backed by the adhan port. */
class AdhanPrayerTimeService : PrayerTimeService {
    override fun schedule(
        civilDate: LocalDate,
        location: Location,
        settings: CalculationSettings,
    ): PrayerSchedule? {
        val result = computePrayerTimes(
            ComputeOptions(
                lat = location.latitude,
                lng = location.longitude,
                date = DateComponents(civilDate.year, civilDate.monthValue, civilDate.dayOfMonth),
                method = settings.method,
                madhab = settings.madhab,
                customFajrAngle = settings.customFajrAngle,
                customIshaAngle = settings.customIshaAngle,
                customIshaInterval = settings.customIshaInterval,
            ),
        ) ?: return null

        val times = result.ordered.map { (name, instant) -> PrayerTime(Prayer.from(name), instant) }
        return PrayerSchedule(times, location.zoneId)
    }
}
