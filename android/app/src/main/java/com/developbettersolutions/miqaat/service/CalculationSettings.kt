package com.developbettersolutions.miqaat.service

/**
 * Calculation preferences, mirroring the desktop/iOS settings. [method] is an
 * Aladhan calculation-method id (default 3 = Muslim World League); [madhab] is
 * 0 for Shafi/Maliki/Hanbali or 1 for Hanafi. Custom angles apply only when
 * [method] is 0. A settings screen to change these is a next step; the defaults
 * match the desktop app's defaults.
 */
data class CalculationSettings(
    val method: Int = 3,
    val madhab: Int = 0,
    val customFajrAngle: Double? = null,
    val customIshaAngle: Double? = null,
    val customIshaInterval: Int? = null,
) {
    companion object {
        val DEFAULT = CalculationSettings()
    }
}
