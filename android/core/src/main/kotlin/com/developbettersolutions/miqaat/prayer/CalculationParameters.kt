package com.developbettersolutions.miqaat.prayer

/** Night fractions used to bound Fajr/Isha at high latitude. */
internal data class NightPortions(val fajr: Double, val isha: Double)

/**
 * Calculation parameters, a port of adhan-js `CalculationParameters.js`
 * (v4.4.3). Mutable to mirror the way the method factories tweak adjustments.
 * Defaults match adhan-js exactly: madhab Shafi, high-latitude rule
 * middle-of-the-night, rounding nearest, shafaq general. The polar-circle
 * resolver is left unresolved (adhan-js default); it is not exercised by any
 * supported location and is intentionally omitted.
 */
class CalculationParameters(
    var method: String,
    var fajrAngle: Double = 0.0,
    var ishaAngle: Double = 0.0,
    var ishaInterval: Int = 0,
    var maghribAngle: Double = 0.0,
) {
    var madhab: Madhab = Madhab.SHAFI
    var highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
    var adjustments: PrayerAdjustments = PrayerAdjustments()
    var methodAdjustments: PrayerAdjustments = PrayerAdjustments()
    var rounding: Rounding = Rounding.NEAREST
    var shafaq: Shafaq = Shafaq.GENERAL

    internal fun nightPortions(): NightPortions = when (highLatitudeRule) {
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> NightPortions(1.0 / 2.0, 1.0 / 2.0)
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> NightPortions(1.0 / 7.0, 1.0 / 7.0)
        HighLatitudeRule.TWILIGHT_ANGLE -> NightPortions(fajrAngle / 60.0, ishaAngle / 60.0)
    }
}
