package com.developbettersolutions.miqaat.prayer

import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.tan

/**
 * Transit, sunrise and sunset (as fractional UTC hours) plus hour-angle helpers
 * for a day and location. Port of adhan-js `SolarTime.js` (v4.4.3).
 */
internal class SolarTime(date: DateComponents, coordinates: Coordinates) {

    private val observer = coordinates
    private val solar: SolarCoordinates
    private val approxTransit: Double

    val transit: Double
    val sunrise: Double
    val sunset: Double

    private val prevSolar: SolarCoordinates
    private val nextSolar: SolarCoordinates

    init {
        val julianDay = Astronomical.julianDay(date.year, date.month, date.day, 0.0)
        solar = SolarCoordinates(julianDay)
        prevSolar = SolarCoordinates(julianDay - 1)
        nextSolar = SolarCoordinates(julianDay + 1)

        val m0 = Astronomical.approximateTransit(
            coordinates.longitude,
            solar.apparentSiderealTime,
            solar.rightAscension,
        )
        val solarAltitude = -50.0 / 60.0
        approxTransit = m0
        transit = Astronomical.correctedTransit(
            m0,
            coordinates.longitude,
            solar.apparentSiderealTime,
            solar.rightAscension,
            prevSolar.rightAscension,
            nextSolar.rightAscension,
        )
        sunrise = Astronomical.correctedHourAngle(
            m0,
            solarAltitude,
            coordinates,
            false,
            solar.apparentSiderealTime,
            solar.rightAscension,
            prevSolar.rightAscension,
            nextSolar.rightAscension,
            solar.declination,
            prevSolar.declination,
            nextSolar.declination,
        )
        sunset = Astronomical.correctedHourAngle(
            m0,
            solarAltitude,
            coordinates,
            true,
            solar.apparentSiderealTime,
            solar.rightAscension,
            prevSolar.rightAscension,
            nextSolar.rightAscension,
            solar.declination,
            prevSolar.declination,
            nextSolar.declination,
        )
    }

    fun hourAngle(angle: Double, afterTransit: Boolean): Double =
        Astronomical.correctedHourAngle(
            approxTransit,
            angle,
            observer,
            afterTransit,
            solar.apparentSiderealTime,
            solar.rightAscension,
            prevSolar.rightAscension,
            nextSolar.rightAscension,
            solar.declination,
            prevSolar.declination,
            nextSolar.declination,
        )

    fun afternoon(shadowLength: Int): Double {
        val tangent = abs(observer.latitude - solar.declination)
        val inverse = shadowLength + tan(degreesToRadians(tangent))
        val angle = radiansToDegrees(atan(1.0 / inverse))
        return hourAngle(angle, true)
    }
}
