package com.developbettersolutions.miqaat.prayer

import java.time.Instant
import java.time.LocalDate

/**
 * A day's prayer instants for a location and [CalculationParameters]. Faithful
 * port of adhan-js `PrayerTimes.js` (v4.4.3): same solar math, same safe
 * high-latitude fallbacks, same minute rounding, so the UTC instants match the
 * desktop server, the iOS app and the Expo scaffold (verified by the parity
 * test against the shared golden fixtures).
 *
 * The polar-circle resolver is not ported (adhan-js defaults to "unresolved").
 * When the sun does not rise or set on the given day, [compute] returns null.
 */
class PrayerTimes private constructor(
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val maghrib: Instant,
    val isha: Instant,
    val sunset: Instant,
) {
    companion object {
        /** Returns the day's times, or null for polar day/night where they do not exist. */
        @Suppress("CyclomaticComplexMethod", "LongMethod")
        fun compute(
            coordinates: Coordinates,
            date: DateComponents,
            params: CalculationParameters,
        ): PrayerTimes? {
            val solarTime = SolarTime(date, coordinates)
            val y = date.year
            val m = date.month
            val d = date.day

            val dhuhrTime = timeComponentsMillis(solarTime.transit, y, m, d) ?: return null
            val sunriseTime = timeComponentsMillis(solarTime.sunrise, y, m, d) ?: return null
            val sunsetTime = timeComponentsMillis(solarTime.sunset, y, m, d) ?: return null

            val tomorrowDate = LocalDate.of(y, m, d).plusDays(1)
            val tomorrow = DateComponents(tomorrowDate.year, tomorrowDate.monthValue, tomorrowDate.dayOfMonth)
            val tomorrowSolarTime = SolarTime(tomorrow, coordinates)
            val tomorrowSunrise = timeComponentsMillis(
                tomorrowSolarTime.sunrise,
                tomorrow.year,
                tomorrow.month,
                tomorrow.day,
            ) ?: return null

            val asrTime = timeComponentsMillis(
                solarTime.afternoon(shadowLength(params.madhab)),
                y, m, d,
            ) ?: return null

            val night = (tomorrowSunrise - sunsetTime) / 1000.0
            val isMsc = params.method == "MoonsightingCommittee"
            val highLat = coordinates.latitude >= 55

            // Fajr.
            var fajrTime: Long? = timeComponentsMillis(solarTime.hourAngle(-1 * params.fajrAngle, false), y, m, d)
            if (isMsc && highLat) {
                fajrTime = dateByAddingSeconds(sunriseTime, -(night / 7))
            }
            val safeFajr: Long = if (isMsc) {
                Astronomical.seasonAdjustedMorningTwilight(coordinates.latitude, dayOfYear(y, m, d), y, sunriseTime)
            } else {
                dateByAddingSeconds(sunriseTime, -(params.nightPortions().fajr * night))
            }
            if (fajrTime == null || safeFajr > fajrTime) {
                fajrTime = safeFajr
            }

            // Isha.
            val ishaTime: Long
            if (params.ishaInterval > 0) {
                ishaTime = dateByAddingMinutes(sunsetTime, params.ishaInterval)
            } else {
                var ishaCandidate: Long? =
                    timeComponentsMillis(solarTime.hourAngle(-1 * params.ishaAngle, true), y, m, d)
                if (isMsc && highLat) {
                    ishaCandidate = dateByAddingSeconds(sunsetTime, night / 7)
                }
                val safeIsha: Long = if (isMsc) {
                    Astronomical.seasonAdjustedEveningTwilight(
                        coordinates.latitude, dayOfYear(y, m, d), y, sunsetTime, params.shafaq,
                    )
                } else {
                    dateByAddingSeconds(sunsetTime, params.nightPortions().isha * night)
                }
                ishaTime = if (ishaCandidate == null || safeIsha < ishaCandidate) safeIsha else ishaCandidate
            }

            // Maghrib (angle-based only for Tehran, which sets maghribAngle).
            var maghribTime = sunsetTime
            if (params.maghribAngle != 0.0) {
                val angleBased = timeComponentsMillis(
                    solarTime.hourAngle(-1 * params.maghribAngle, true), y, m, d,
                )
                if (angleBased != null && sunsetTime < angleBased && ishaTime > angleBased) {
                    maghribTime = angleBased
                }
            }

            val adj = params.adjustments
            val madj = params.methodAdjustments
            val rounding = params.rounding
            return PrayerTimes(
                fajr = instant(roundedMinute(dateByAddingMinutes(fajrTime, adj.fajr + madj.fajr), rounding)),
                sunrise = instant(roundedMinute(dateByAddingMinutes(sunriseTime, adj.sunrise + madj.sunrise), rounding)),
                dhuhr = instant(roundedMinute(dateByAddingMinutes(dhuhrTime, adj.dhuhr + madj.dhuhr), rounding)),
                asr = instant(roundedMinute(dateByAddingMinutes(asrTime, adj.asr + madj.asr), rounding)),
                maghrib = instant(roundedMinute(dateByAddingMinutes(maghribTime, adj.maghrib + madj.maghrib), rounding)),
                isha = instant(roundedMinute(dateByAddingMinutes(ishaTime, adj.isha + madj.isha), rounding)),
                sunset = instant(roundedMinute(sunsetTime, rounding)),
            )
        }

        private fun instant(millis: Long): Instant = Instant.ofEpochMilli(millis)
    }
}
