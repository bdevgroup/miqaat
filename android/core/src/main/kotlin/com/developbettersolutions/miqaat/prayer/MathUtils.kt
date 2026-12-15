package com.developbettersolutions.miqaat.prayer

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.truncate

/**
 * Degree/radian helpers and angle unwinding, a line-for-line port of adhan-js
 * `MathUtils.js` (v4.4.3). Kept dependency-free so the whole prayer-time port
 * compiles as pure Kotlin and runs identically on the JVM (parity test) and on
 * Android. See `AdhanCompute` for the public entry point.
 */

internal fun degreesToRadians(degrees: Double): Double = degrees * PI / 180.0

internal fun radiansToDegrees(radians: Double): Double = radians * 180.0 / PI

internal fun normalizeToScale(num: Double, max: Double): Double = num - max * floor(num / max)

internal fun unwindAngle(angle: Double): Double = normalizeToScale(angle, 360.0)

internal fun quadrantShiftAngle(angle: Double): Double {
    if (angle in -180.0..180.0) {
        return angle
    }
    // JS `Math.round` rounds half up toward +Infinity; java.lang.Math.round
    // matches that (floor(x + 0.5)), unlike kotlin.math.round (half-to-even).
    return angle - 360.0 * Math.round(angle / 360.0)
}

/** JS `Math.trunc`: round toward zero. */
internal fun jsTrunc(value: Double): Double = truncate(value)
