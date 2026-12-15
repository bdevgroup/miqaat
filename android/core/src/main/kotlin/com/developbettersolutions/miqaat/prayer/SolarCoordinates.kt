package com.developbettersolutions.miqaat.prayer

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The sun's declination, right ascension and apparent sidereal time for a
 * Julian Day. Port of adhan-js `SolarCoordinates.js` (v4.4.3).
 */
internal class SolarCoordinates(julianDay: Double) {

    /** Declination of the sun, in degrees. */
    val declination: Double

    /** Right ascension of the sun, in degrees. */
    val rightAscension: Double

    /** Apparent sidereal time, in degrees. */
    val apparentSiderealTime: Double

    init {
        val t = Astronomical.julianCentury(julianDay)
        val l0 = Astronomical.meanSolarLongitude(t)
        val lp = Astronomical.meanLunarLongitude(t)
        val omega = Astronomical.ascendingLunarNodeLongitude(t)
        val lambda = degreesToRadians(Astronomical.apparentSolarLongitude(t, l0))
        val theta0 = Astronomical.meanSiderealTime(t)
        val dPsi = Astronomical.nutationInLongitude(l0, lp, omega)
        val dEpsilon = Astronomical.nutationInObliquity(l0, lp, omega)
        val epsilon0 = Astronomical.meanObliquityOfTheEcliptic(t)
        val epsilonApparent = degreesToRadians(Astronomical.apparentObliquityOfTheEcliptic(t, epsilon0))

        declination = radiansToDegrees(asin(sin(epsilonApparent) * sin(lambda)))
        rightAscension = unwindAngle(
            radiansToDegrees(atan2(cos(epsilonApparent) * sin(lambda), cos(lambda))),
        )
        apparentSiderealTime =
            theta0 + dPsi * 3600 * cos(degreesToRadians(epsilon0 + dEpsilon)) / 3600
    }
}
