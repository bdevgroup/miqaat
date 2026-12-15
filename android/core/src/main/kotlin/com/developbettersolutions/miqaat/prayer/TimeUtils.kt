package com.developbettersolutions.miqaat.prayer

import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.floor

/**
 * Epoch-millisecond helpers that reproduce the JavaScript `Date` arithmetic
 * adhan-js relies on (`DateUtils.js`, `TimeComponents.js`). Times flow through
 * the port as UTC epoch millis so the result matches adhan-js to the
 * millisecond, then rounds to the minute exactly as adhan-js does.
 *
 * JS `new Date(ms)` applies TimeClip, truncating a fractional millisecond toward
 * zero; `Long` truncation via `Double.toLong()` matches that for the positive
 * instants we deal with.
 */

/** JS `dateByAddingSeconds`: add (possibly fractional) seconds, truncating ms toward zero. */
internal fun dateByAddingSeconds(millis: Long, seconds: Double): Long =
    (millis.toDouble() + seconds * 1000.0).toLong()

/** JS `dateByAddingMinutes`. */
internal fun dateByAddingMinutes(millis: Long, minutes: Int): Long =
    dateByAddingSeconds(millis, minutes * 60.0)

/**
 * JS `TimeComponents(num).utcDate(year, month, day)`. [num] is a fractional UTC
 * hour; [month] is 1-based here (adhan-js passes a 0-based month to Date.UTC, so
 * callers must keep using 1-based months consistently). Returns null when [num]
 * is not finite, mirroring an Invalid Date (adhan-js then falls back to the safe
 * night-portion time). Hour values outside 0..23 roll the day over, matching
 * `Date.UTC`.
 */
internal fun timeComponentsMillis(num: Double, year: Int, month: Int, day: Int): Long? {
    if (!num.isFinite()) return null
    val hours = floor(num)
    val minutes = floor((num - hours) * 60)
    val seconds = floor((num - (hours + minutes / 60)) * 60 * 60)
    val baseMillis = LocalDate.of(year, month, day)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
    val offsetSeconds = hours * 3600 + minutes * 60 + seconds
    return baseMillis + (offsetSeconds * 1000.0).toLong()
}

/** JS `roundedMinute`: snap to the nearest/up/none whole minute by UTC seconds. */
internal fun roundedMinute(millis: Long, rounding: Rounding): Long {
    val secondsComponent = Math.floorMod(Math.floorDiv(millis, 1000L), 60L).toInt()
    val offset = when (rounding) {
        Rounding.UP -> 60 - secondsComponent
        Rounding.NONE -> 0
        Rounding.NEAREST -> if (secondsComponent >= 30) 60 - secondsComponent else -secondsComponent
    }
    return dateByAddingSeconds(millis, offset.toDouble())
}

/** JS `dayOfYear`: 1-based day index within the year. [month] is 1-based. */
internal fun dayOfYear(year: Int, month: Int, day: Int): Int {
    val feb = if (Astronomical.isLeapYear(year)) 29 else 28
    val months = intArrayOf(31, feb, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var total = 0
    for (i in 0 until (month - 1)) {
        total += months[i]
    }
    return total + day
}
