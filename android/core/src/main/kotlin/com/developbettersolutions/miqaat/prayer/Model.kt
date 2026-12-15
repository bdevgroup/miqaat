package com.developbettersolutions.miqaat.prayer

/**
 * Value types and enums for the adhan port, mirroring adhan-js (v4.4.3):
 * `Coordinates.js`, `Madhab.js`, `HighLatitudeRule.js`, `Rounding.js`,
 * `Shafaq.js`, `Prayer.js`.
 */

/** A geographic point in decimal degrees. */
data class Coordinates(val latitude: Double, val longitude: Double)

/** A Gregorian calendar day. [month] is 1-based (1 = January). */
data class DateComponents(val year: Int, val month: Int, val day: Int)

/** School of thought that determines how the Asr shadow length is computed. */
enum class Madhab { SHAFI, HANAFI }

/** Asr shadow multiplier. Port of adhan-js `shadowLength`. */
internal fun shadowLength(madhab: Madhab): Int = when (madhab) {
    Madhab.SHAFI -> 1
    Madhab.HANAFI -> 2
}

/**
 * Rule bounding Fajr/Isha at high latitudes where true twilight may not occur.
 * adhan-js defaults to [MIDDLE_OF_THE_NIGHT]; we keep that default so results
 * match the desktop, iOS and the Expo scaffold.
 */
enum class HighLatitudeRule { MIDDLE_OF_THE_NIGHT, SEVENTH_OF_THE_NIGHT, TWILIGHT_ANGLE }

/** How the final seconds are rounded to a whole minute. */
enum class Rounding { NEAREST, UP, NONE }

/** Twilight definition used only by the Moonsighting Committee method for Isha. */
enum class Shafaq { GENERAL, AHMER, ABYAD }

/** The six daily markers plus a `NONE` sentinel, matching adhan-js `Prayer`. */
enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA, NONE }

/** Per-prayer minute offsets. Port of the adhan-js `adjustments` object. */
data class PrayerAdjustments(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0,
)
