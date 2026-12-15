package com.developbettersolutions.miqaat.prayer

/**
 * The built-in calculation methods, a port of adhan-js `CalculationMethod.js`
 * (v4.4.3). Each factory returns fresh [CalculationParameters] with the method's
 * angles, interval and per-method minute adjustments, identical to adhan-js.
 */
internal object CalculationMethod {

    /** Muslim World League. */
    fun muslimWorldLeague(): CalculationParameters =
        CalculationParameters("MuslimWorldLeague", 18.0, 17.0).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 1)
        }

    /** Egyptian General Authority of Survey. */
    fun egyptian(): CalculationParameters =
        CalculationParameters("Egyptian", 19.5, 17.5).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 1)
        }

    /** University of Islamic Sciences, Karachi. */
    fun karachi(): CalculationParameters =
        CalculationParameters("Karachi", 18.0, 18.0).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 1)
        }

    /** Umm al-Qura University, Makkah. */
    fun ummAlQura(): CalculationParameters =
        CalculationParameters("UmmAlQura", 18.5, 0.0, ishaInterval = 90)

    /** Dubai. */
    fun dubai(): CalculationParameters =
        CalculationParameters("Dubai", 18.2, 18.2).apply {
            methodAdjustments = methodAdjustments.copy(sunrise = -3, dhuhr = 3, asr = 3, maghrib = 3)
        }

    /** Moonsighting Committee. */
    fun moonsightingCommittee(): CalculationParameters =
        CalculationParameters("MoonsightingCommittee", 18.0, 18.0).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 5, maghrib = 3)
        }

    /** ISNA (North America). */
    fun northAmerica(): CalculationParameters =
        CalculationParameters("NorthAmerica", 15.0, 15.0).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 1)
        }

    /** Kuwait. */
    fun kuwait(): CalculationParameters =
        CalculationParameters("Kuwait", 18.0, 17.5)

    /** Qatar. */
    fun qatar(): CalculationParameters =
        CalculationParameters("Qatar", 18.0, 0.0, ishaInterval = 90)

    /** Singapore. */
    fun singapore(): CalculationParameters =
        CalculationParameters("Singapore", 20.0, 18.0).apply {
            methodAdjustments = methodAdjustments.copy(dhuhr = 1)
            rounding = Rounding.UP
        }

    /** Institute of Geophysics, University of Tehran. */
    fun tehran(): CalculationParameters =
        CalculationParameters("Tehran", 17.7, 14.0, ishaInterval = 0, maghribAngle = 4.5)

    /** Diyanet (Turkey). */
    fun turkey(): CalculationParameters =
        CalculationParameters("Turkey", 18.0, 17.0).apply {
            methodAdjustments = methodAdjustments.copy(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)
        }

    /** Other (zero angles; used as the base for custom methods). */
    fun other(): CalculationParameters =
        CalculationParameters("Other", 0.0, 0.0)
}
