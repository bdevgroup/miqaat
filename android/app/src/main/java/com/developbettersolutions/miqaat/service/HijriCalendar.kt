package com.developbettersolutions.miqaat.service

import java.time.Instant
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Hijri date, computed offline with `java.time` HijrahChronology (Umm al-Qura on
 * Android, minSdk 26+), mirroring the iOS `HijriCalendar` which uses the OS
 * Islamic Umm al-Qura calendar. No network, no manual formula.
 */
object HijriCalendar {
    data class HijriDate(
        val day: Int,
        val month: Int,
        val year: Int,
        val monthEn: String,
        val monthAr: String,
    )

    private val monthsEn = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal",
        "Jumada al-Thani", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah",
    )
    private val monthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun date(instant: Instant, zone: ZoneId): HijriDate {
        val local = instant.atZone(zone).toLocalDate()
        val h = HijrahDate.from(local)
        val year = h.get(ChronoField.YEAR)
        val month = h.get(ChronoField.MONTH_OF_YEAR)
        val day = h.get(ChronoField.DAY_OF_MONTH)
        return HijriDate(day, month, year, monthsEn[month - 1], monthsAr[month - 1])
    }
}
