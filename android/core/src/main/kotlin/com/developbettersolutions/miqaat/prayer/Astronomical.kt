package com.developbettersolutions.miqaat.prayer

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Solar astronomy, a faithful port of adhan-js `Astronomical.js` (v4.4.3). All
 * equations reference Jean Meeus, "Astronomical Algorithms". Angles are in
 * degrees unless noted. Kept internal; [PrayerTimes] is the only caller.
 */
internal object Astronomical {

    /** Geometric mean longitude of the sun, in degrees. */
    fun meanSolarLongitude(julianCentury: Double): Double {
        val t = julianCentury
        val l0 = 280.4664567 + 36000.76983 * t + 0.0003032 * t.pow(2)
        return unwindAngle(l0)
    }

    /** Geometric mean longitude of the moon, in degrees. */
    fun meanLunarLongitude(julianCentury: Double): Double {
        val t = julianCentury
        val lp = 218.3165 + 481267.8813 * t
        return unwindAngle(lp)
    }

    fun ascendingLunarNodeLongitude(julianCentury: Double): Double {
        val t = julianCentury
        val omega = 125.04452 - 1934.136261 * t + 0.0020708 * t.pow(2) + t.pow(3) / 450000
        return unwindAngle(omega)
    }

    /** Mean anomaly of the sun. */
    fun meanSolarAnomaly(julianCentury: Double): Double {
        val t = julianCentury
        val m = 357.52911 + 35999.05029 * t - 0.0001537 * t.pow(2)
        return unwindAngle(m)
    }

    /** The sun's equation of the center, in degrees. */
    fun solarEquationOfTheCenter(julianCentury: Double, meanAnomaly: Double): Double {
        val t = julianCentury
        val mRad = degreesToRadians(meanAnomaly)
        val term1 = (1.914602 - 0.004817 * t - 0.000014 * t.pow(2)) * sin(mRad)
        val term2 = (0.019993 - 0.000101 * t) * sin(2 * mRad)
        val term3 = 0.000289 * sin(3 * mRad)
        return term1 + term2 + term3
    }

    /** Apparent longitude of the sun, referred to the true equinox of the date. */
    fun apparentSolarLongitude(julianCentury: Double, meanLongitude: Double): Double {
        val t = julianCentury
        val longitude = meanLongitude + solarEquationOfTheCenter(t, meanSolarAnomaly(t))
        val omega = 125.04 - 1934.136 * t
        val lambda = longitude - 0.00569 - 0.00478 * sin(degreesToRadians(omega))
        return unwindAngle(lambda)
    }

    /** Mean obliquity of the ecliptic, in degrees. */
    fun meanObliquityOfTheEcliptic(julianCentury: Double): Double {
        val t = julianCentury
        return 23.439291 - 0.013004167 * t - 0.0000001639 * t.pow(2) + 0.0000005036 * t.pow(3)
    }

    /** Mean obliquity corrected for the apparent position of the sun, in degrees. */
    fun apparentObliquityOfTheEcliptic(julianCentury: Double, meanObliquity: Double): Double {
        val t = julianCentury
        val o = 125.04 - 1934.136 * t
        return meanObliquity + 0.00256 * cos(degreesToRadians(o))
    }

    /** Mean sidereal time, the hour angle of the vernal equinox, in degrees. */
    fun meanSiderealTime(julianCentury: Double): Double {
        val t = julianCentury
        val jd = t * 36525 + 2451545.0
        val theta = 280.46061837 +
            360.98564736629 * (jd - 2451545) +
            0.000387933 * t.pow(2) -
            t.pow(3) / 38710000
        return unwindAngle(theta)
    }

    fun nutationInLongitude(
        solarLongitude: Double,
        lunarLongitude: Double,
        ascendingNode: Double,
    ): Double {
        val term1 = -17.2 / 3600 * sin(degreesToRadians(ascendingNode))
        val term2 = 1.32 / 3600 * sin(2 * degreesToRadians(solarLongitude))
        val term3 = 0.23 / 3600 * sin(2 * degreesToRadians(lunarLongitude))
        val term4 = 0.21 / 3600 * sin(2 * degreesToRadians(ascendingNode))
        return term1 - term2 - term3 + term4
    }

    fun nutationInObliquity(
        solarLongitude: Double,
        lunarLongitude: Double,
        ascendingNode: Double,
    ): Double {
        val term1 = 9.2 / 3600 * cos(degreesToRadians(ascendingNode))
        val term2 = 0.57 / 3600 * cos(2 * degreesToRadians(solarLongitude))
        val term3 = 0.1 / 3600 * cos(2 * degreesToRadians(lunarLongitude))
        val term4 = 0.09 / 3600 * cos(2 * degreesToRadians(ascendingNode))
        return term1 + term2 + term3 - term4
    }

    fun altitudeOfCelestialBody(
        observerLatitude: Double,
        declination: Double,
        localHourAngle: Double,
    ): Double {
        val term1 = sin(degreesToRadians(observerLatitude)) * sin(degreesToRadians(declination))
        val term2 = cos(degreesToRadians(observerLatitude)) *
            cos(degreesToRadians(declination)) *
            cos(degreesToRadians(localHourAngle))
        return radiansToDegrees(asin(term1 + term2))
    }

    fun approximateTransit(longitude: Double, siderealTime: Double, rightAscension: Double): Double {
        val lw = longitude * -1
        return normalizeToScale((rightAscension + lw - siderealTime) / 360, 1.0)
    }

    /** Time (in universal time, as fractional hours) at solar transit. */
    fun correctedTransit(
        approximateTransit: Double,
        longitude: Double,
        siderealTime: Double,
        rightAscension: Double,
        previousRightAscension: Double,
        nextRightAscension: Double,
    ): Double {
        val m0 = approximateTransit
        val lw = longitude * -1
        val theta = unwindAngle(siderealTime + 360.985647 * m0)
        val a = unwindAngle(interpolateAngles(rightAscension, previousRightAscension, nextRightAscension, m0))
        val h = quadrantShiftAngle(theta - lw - a)
        val dm = h / -360
        return (m0 + dm) * 24
    }

    @Suppress("LongParameterList")
    fun correctedHourAngle(
        approximateTransit: Double,
        angle: Double,
        coordinates: Coordinates,
        afterTransit: Boolean,
        siderealTime: Double,
        rightAscension: Double,
        previousRightAscension: Double,
        nextRightAscension: Double,
        declination: Double,
        previousDeclination: Double,
        nextDeclination: Double,
    ): Double {
        val m0 = approximateTransit
        val h0 = angle
        val lw = coordinates.longitude * -1
        val term1 = sin(degreesToRadians(h0)) -
            sin(degreesToRadians(coordinates.latitude)) * sin(degreesToRadians(declination))
        val term2 = cos(degreesToRadians(coordinates.latitude)) * cos(degreesToRadians(declination))
        val h0Angle = radiansToDegrees(acos(term1 / term2))
        val m = if (afterTransit) m0 + h0Angle / 360 else m0 - h0Angle / 360
        val theta = unwindAngle(siderealTime + 360.985647 * m)
        val a = unwindAngle(interpolateAngles(rightAscension, previousRightAscension, nextRightAscension, m))
        val delta = interpolate(declination, previousDeclination, nextDeclination, m)
        val h = theta - lw - a
        val altitude = altitudeOfCelestialBody(coordinates.latitude, delta, h)
        val term3 = altitude - h0
        val term4 = 360 * cos(degreesToRadians(delta)) *
            cos(degreesToRadians(coordinates.latitude)) *
            sin(degreesToRadians(h))
        val dm = term3 / term4
        return (m + dm) * 24
    }

    /** Interpolate a value from equidistant previous/next values. */
    fun interpolate(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = y2 - y1
        val b = y3 - y2
        val c = b - a
        return y2 + n / 2 * (a + b + n * c)
    }

    /** Interpolate three angles, accounting for unwinding. */
    fun interpolateAngles(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = unwindAngle(y2 - y1)
        val b = unwindAngle(y3 - y2)
        val c = b - a
        return y2 + n / 2 * (a + b + n * c)
    }

    /** Julian Day for the given Gregorian date components. */
    fun julianDay(year: Int, month: Int, day: Int, hours: Double = 0.0): Double {
        val y = jsTrunc((if (month > 2) year else year - 1).toDouble())
        val m = jsTrunc((if (month > 2) month else month + 12).toDouble())
        val d = day + hours / 24
        val a = jsTrunc(y / 100)
        val b = jsTrunc(2 - a + jsTrunc(a / 4))
        val i0 = jsTrunc(365.25 * (y + 4716))
        val i1 = jsTrunc(30.6001 * (m + 1))
        return i0 + i1 + d + b - 1524.5
    }

    fun julianCentury(julianDay: Double): Double = (julianDay - 2451545.0) / 36525

    fun isLeapYear(year: Int): Boolean {
        if (year % 4 != 0) return false
        if (year % 100 == 0 && year % 400 != 0) return false
        return true
    }

    /** Season-adjusted morning twilight (Moonsighting Committee), in epoch millis. */
    fun seasonAdjustedMorningTwilight(
        latitude: Double,
        dayOfYear: Int,
        year: Int,
        sunrise: Long,
    ): Long {
        val a = 75 + 28.65 / 55.0 * abs(latitude)
        val b = 75 + 19.44 / 55.0 * abs(latitude)
        val c = 75 + 32.74 / 55.0 * abs(latitude)
        val d = 75 + 48.1 / 55.0 * abs(latitude)

        val dyy = daysSinceSolstice(dayOfYear, year, latitude)
        val adjustment = when {
            dyy < 91 -> a + (b - a) / 91.0 * dyy
            dyy < 137 -> b + (c - b) / 46.0 * (dyy - 91)
            dyy < 183 -> c + (d - c) / 46.0 * (dyy - 137)
            dyy < 229 -> d + (c - d) / 46.0 * (dyy - 183)
            dyy < 275 -> c + (b - c) / 46.0 * (dyy - 229)
            else -> b + (a - b) / 91.0 * (dyy - 275)
        }
        return dateByAddingSeconds(sunrise, Math.round(adjustment * -60.0).toDouble())
    }

    /** Season-adjusted evening twilight (Moonsighting Committee), in epoch millis. */
    fun seasonAdjustedEveningTwilight(
        latitude: Double,
        dayOfYear: Int,
        year: Int,
        sunset: Long,
        shafaq: Shafaq,
    ): Long {
        val a: Double
        val b: Double
        val c: Double
        val d: Double
        when (shafaq) {
            Shafaq.AHMER -> {
                a = 62 + 17.4 / 55.0 * abs(latitude)
                b = 62 - 7.16 / 55.0 * abs(latitude)
                c = 62 + 5.12 / 55.0 * abs(latitude)
                d = 62 + 19.44 / 55.0 * abs(latitude)
            }
            Shafaq.ABYAD -> {
                a = 75 + 25.6 / 55.0 * abs(latitude)
                b = 75 + 7.16 / 55.0 * abs(latitude)
                c = 75 + 36.84 / 55.0 * abs(latitude)
                d = 75 + 81.84 / 55.0 * abs(latitude)
            }
            Shafaq.GENERAL -> {
                a = 75 + 25.6 / 55.0 * abs(latitude)
                b = 75 + 2.05 / 55.0 * abs(latitude)
                c = 75 - 9.21 / 55.0 * abs(latitude)
                d = 75 + 6.14 / 55.0 * abs(latitude)
            }
        }

        val dyy = daysSinceSolstice(dayOfYear, year, latitude)
        val adjustment = when {
            dyy < 91 -> a + (b - a) / 91.0 * dyy
            dyy < 137 -> b + (c - b) / 46.0 * (dyy - 91)
            dyy < 183 -> c + (d - c) / 46.0 * (dyy - 137)
            dyy < 229 -> d + (c - d) / 46.0 * (dyy - 183)
            dyy < 275 -> c + (b - c) / 46.0 * (dyy - 229)
            else -> b + (a - b) / 91.0 * (dyy - 275)
        }
        return dateByAddingSeconds(sunset, Math.round(adjustment * 60.0).toDouble())
    }

    fun daysSinceSolstice(dayOfYear: Int, year: Int, latitude: Double): Int {
        var daysSinceSolstice: Int
        val northernOffset = 10
        val southernOffset = if (isLeapYear(year)) 173 else 172
        val daysInYear = if (isLeapYear(year)) 366 else 365

        if (latitude >= 0) {
            daysSinceSolstice = dayOfYear + northernOffset
            if (daysSinceSolstice >= daysInYear) {
                daysSinceSolstice -= daysInYear
            }
        } else {
            daysSinceSolstice = dayOfYear - southernOffset
            if (daysSinceSolstice < 0) {
                daysSinceSolstice += daysInYear
            }
        }
        return daysSinceSolstice
    }
}
