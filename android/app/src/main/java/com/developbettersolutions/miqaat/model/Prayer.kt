package com.developbettersolutions.miqaat.model

import com.developbettersolutions.miqaat.prayer.PrayerName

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
    ;

    companion object {
        /** Map a core [PrayerName] to the app's display enum. */
        fun from(name: PrayerName): Prayer = when (name) {
            PrayerName.FAJR -> FAJR
            PrayerName.SUNRISE -> SUNRISE
            PrayerName.DHUHR -> DHUHR
            PrayerName.ASR -> ASR
            PrayerName.MAGHRIB -> MAGHRIB
            PrayerName.ISHA -> ISHA
        }
    }
}
