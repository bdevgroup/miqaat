package com.developbettersolutions.miqaat.prayer

/**
 * Daily content rotation, a port of the iOS `DailyContent`/`VerseOfDayStore`
 * logic. The day index is whole UTC days since the epoch, so every device shows
 * the same verse/surah/hadith on a given calendar day and it rolls at UTC
 * midnight. The surah and hadith pools are copied verbatim from the iOS
 * `DailyContentStores.swift`.
 */
object ContentRotation {
    /** Surahs rotated through for the "surah of the day" tab (20). */
    val surahPool: List<Int> = listOf(
        1, 36, 55, 56, 67, 18, 112, 113, 114, 109,
        108, 110, 103, 94, 93, 99, 97, 105, 106, 107,
    )

    /** HadeethEnc ids rotated through for the "hadith of the day" tab (49). */
    val hadithPool: List<Int> = listOf(
        2758, 2941, 3017, 3044, 3061, 3154, 3229, 3313, 3330, 3331,
        3336, 3339, 3342, 3347, 3350, 3359, 3384, 3390, 3402, 3410,
        3418, 3475, 3553, 3567, 3581, 3588, 3591, 3686, 3854, 4196,
        4309, 5330, 5335, 5907, 5913, 6208, 6274, 6275, 6276, 8402,
        10112, 10114, 10842, 10847, 65001, 65057, 66510, 66535, 66536,
    )

    /** Surah Al-Kahf has 110 ayat; the verse of the day rotates through them. */
    const val KAHF_AYA_COUNT = 110
    const val KAHF_SURAH = 18

    /** Whole UTC days since the epoch for [epochSeconds]. */
    fun dayIndex(epochSeconds: Long): Long = Math.floorDiv(epochSeconds, 86_400L)

    /** The surah number for the given day. */
    fun surahOfDay(epochSeconds: Long): Int =
        surahPool[(Math.floorMod(dayIndex(epochSeconds), surahPool.size.toLong())).toInt()]

    /** The HadeethEnc hadith id for the given day. */
    fun hadithOfDay(epochSeconds: Long): Int =
        hadithPool[(Math.floorMod(dayIndex(epochSeconds), hadithPool.size.toLong())).toInt()]

    /** The Al-Kahf ayah number (1-based) for the given day. */
    fun kahfAyaOfDay(epochSeconds: Long): Int =
        (Math.floorMod(dayIndex(epochSeconds), KAHF_AYA_COUNT.toLong())).toInt() + 1
}
