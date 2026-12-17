package com.developbettersolutions.miqaat.prayer

import java.time.Instant

/** An HSL colour (h in degrees 0..360, s/l in 0..1), matching CSS `hsl()`. */
data class Hsl(val h: Double, val s: Double, val l: Double)

/**
 * Solar phase -> hero gradient + sundial colours, a direct port of the iOS
 * `SolarPhase.swift` (itself a port of the desktop `client/src/lib/solarPhase.ts`).
 * The hero tints its surface with [inner]/[outer], writes its text in the
 * light/dark pair chosen by [textIsLight], and places the sun dot at [t]
 * (0 = Fajr, 1 = Isha) along the sundial arc, coloured [sun].
 *
 * Pure logic, no Android/SwiftUI dependency, so the colour tuples are [Hsl]; the
 * Compose layer converts them to its own `Color` once.
 */
data class SolarPhase(
    val id: String,
    val outer: Hsl,
    val inner: Hsl,
    /** true -> use the cream text colour; false -> use the warm-black one. */
    val textIsLight: Boolean,
    val sun: Hsl,
    val t: Double,
) {
    /** Phase label, e.g. "Morning" (the hero localises via `phase.<id>`). */
    val label: String get() = id.replaceFirstChar { it.uppercase() }

    companion object {
        /** Brand legibility pair, shared by every phase (cream / warm-black). */
        val textLight = Hsl(40.0, 0.33, 0.94)
        val textDark = Hsl(40.0, 0.14, 0.10)

        /**
         * Map [now] to a phase using the day's prayer instants. Pass the six
         * markers; any being null (schedule not ready) yields the midday
         * fallback, exactly as iOS does.
         */
        fun current(
            now: Instant,
            fajr: Instant?,
            sunrise: Instant?,
            dhuhr: Instant?,
            asr: Instant?,
            maghrib: Instant?,
            isha: Instant?,
        ): SolarPhase {
            if (fajr == null || sunrise == null || dhuhr == null ||
                asr == null || maghrib == null || isha == null
            ) {
                return SolarPhase(
                    id = "midday",
                    outer = Hsl(40.0, 0.18, 0.96),
                    inner = Hsl(35.0, 0.35, 0.88),
                    textIsLight = false,
                    sun = Hsl(48.0, 0.95, 0.55),
                    t = 0.5,
                )
            }

            val span = maxOf(1.0, (isha.toEpochMilli() - fajr.toEpochMilli()) / 1000.0)
            val elapsed = (now.toEpochMilli() - fajr.toEpochMilli()) / 1000.0
            val t = minOf(1.0, maxOf(0.0, elapsed / span))

            return when {
                now < fajr -> SolarPhase(
                    "night", Hsl(220.0, 0.25, 0.12), Hsl(225.0, 0.35, 0.22),
                    textIsLight = true, sun = Hsl(40.0, 0.25, 0.78), t = 0.0,
                )
                now < sunrise -> SolarPhase(
                    "predawn", Hsl(245.0, 0.30, 0.28), Hsl(20.0, 0.55, 0.70),
                    textIsLight = true, sun = Hsl(15.0, 0.80, 0.62), t = t,
                )
                now < dhuhr -> SolarPhase(
                    "morning", Hsl(35.0, 0.60, 0.88), Hsl(45.0, 0.75, 0.78),
                    textIsLight = false, sun = Hsl(28.0, 0.92, 0.55), t = t,
                )
                now < asr -> SolarPhase(
                    "midday", Hsl(42.0, 0.50, 0.92), Hsl(38.0, 0.70, 0.82),
                    textIsLight = false, sun = Hsl(48.0, 0.95, 0.56), t = t,
                )
                now < maghrib -> SolarPhase(
                    "afternoon", Hsl(30.0, 0.60, 0.78), Hsl(20.0, 0.75, 0.68),
                    textIsLight = false, sun = Hsl(35.0, 0.88, 0.55), t = t,
                )
                now < isha -> SolarPhase(
                    "dusk", Hsl(15.0, 0.65, 0.45), Hsl(280.0, 0.40, 0.35),
                    textIsLight = true, sun = Hsl(12.0, 0.80, 0.52), t = t,
                )
                else -> SolarPhase(
                    "evening", Hsl(225.0, 0.30, 0.18), Hsl(245.0, 0.35, 0.28),
                    textIsLight = true, sun = Hsl(35.0, 0.55, 0.58), t = 1.0,
                )
            }
        }
    }
}
