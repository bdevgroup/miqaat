package com.developbettersolutions.miqaat.model

/**
 * The six daily markers Miqāt shows. `SUNRISE` is displayed but is not a prayer;
 * it ends Fajr's window. Localised names (EN/FR/AR/UR) come later, mirroring the
 * desktop i18n dictionary.
 */
enum class Prayer(val displayName: String, val isPrayer: Boolean) {
    FAJR("Fajr", true),
    SUNRISE("Sunrise", false),
    DHUHR("Dhuhr", true),
    ASR("Asr", true),
    MAGHRIB("Maghrib", true),
    ISHA("Isha", true),
}
