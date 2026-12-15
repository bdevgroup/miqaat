package com.developbettersolutions.miqaat.prayer

import java.time.Instant

/**
 * Public prayer-time API for Miqāt Android. Mirrors the desktop canonical
 * `server/src/prayer-times/adhan-compute.ts` and the Expo scaffold
 * `mobile/src/prayer/compute.ts`: the same Aladhan-method -> parameter mapping,
 * the same custom-angle override rules, the same madhab handling, so every
 * platform agrees to the minute. Backed by the Kotlin adhan port in this
 * package (see [PrayerTimes]).
 */

/** The six markers Miqāt shows, in display/iteration order. */
enum class PrayerName { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** Inputs for a single day's computation. [date] is a UTC calendar day. */
data class ComputeOptions(
    val lat: Double,
    val lng: Double,
    val date: DateComponents,
    /** Aladhan calculation-method id. See https://aladhan.com/calculation-methods */
    val method: Int,
    /** 0 = Shafi/Maliki/Hanbali, 1 = Hanafi. */
    val madhab: Int,
    /** Custom twilight angles/interval, applied only when [method] == 0. */
    val customFajrAngle: Double? = null,
    val customIshaAngle: Double? = null,
    val customIshaInterval: Int? = null,
)

/** The computed UTC instants for a day. */
data class PrayerTimesResult(
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val maghrib: Instant,
    val isha: Instant,
) {
    fun at(name: PrayerName): Instant = when (name) {
        PrayerName.FAJR -> fajr
        PrayerName.SUNRISE -> sunrise
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }

    /** The markers in order, paired with their instants. */
    val ordered: List<Pair<PrayerName, Instant>>
        get() = PRAYER_ORDER.map { it to at(it) }
}

/** Fixed iteration order, matching the desktop/Expo `PRAYER_ORDER`. */
val PRAYER_ORDER: List<PrayerName> = listOf(
    PrayerName.FAJR,
    PrayerName.SUNRISE,
    PrayerName.DHUHR,
    PrayerName.ASR,
    PrayerName.MAGHRIB,
    PrayerName.ISHA,
)

/**
 * Aladhan method id -> adhan [CalculationParameters]. A line-for-line mirror of
 * the desktop canonical mapping so the clients never disagree. Method 7
 * (Shia Ithna-Ashari / Leva, Qum) and method 12 (Tehran) rely on the Maghrib
 * depression angle, which this Kotlin port supports (unlike the stock
 * com.batoulapps adhan2 library).
 */
internal fun paramsForAladhanMethod(methodId: Int): CalculationParameters = when (methodId) {
    0 -> CalculationMethod.other()
    1 -> CalculationMethod.karachi()
    2 -> CalculationMethod.northAmerica()
    3 -> CalculationMethod.muslimWorldLeague()
    4 -> CalculationMethod.ummAlQura()
    5 -> CalculationMethod.egyptian()
    7 -> CalculationMethod.other().apply {
        fajrAngle = 16.0
        ishaAngle = 14.0
        maghribAngle = 4.0
    }
    8 -> CalculationMethod.dubai()
    9 -> CalculationMethod.kuwait()
    10 -> CalculationMethod.qatar()
    11 -> CalculationMethod.singapore()
    12 -> CalculationMethod.tehran()
    13 -> CalculationMethod.turkey()
    15 -> CalculationMethod.moonsightingCommittee()
    else -> CalculationMethod.muslimWorldLeague()
}

/**
 * Compute a day's prayer times. Returns null only for polar day/night where the
 * sun does not rise or set (callers show an unavailable state). Matches the
 * desktop canonical `computePrayerTimes` exactly.
 */
fun computePrayerTimes(opts: ComputeOptions): PrayerTimesResult? {
    val coords = Coordinates(opts.lat, opts.lng)
    val params = paramsForAladhanMethod(opts.method)

    if (opts.method == 0) {
        opts.customFajrAngle?.takeIf { !it.isNaN() }?.let { params.fajrAngle = it }
        opts.customIshaAngle?.takeIf { !it.isNaN() }?.let { params.ishaAngle = it }
        opts.customIshaInterval?.takeIf { it > 0 }?.let { params.ishaInterval = it }
    }

    params.madhab = if (opts.madhab == 1) Madhab.HANAFI else Madhab.SHAFI

    val t = PrayerTimes.compute(coords, opts.date, params) ?: return null
    return PrayerTimesResult(
        fajr = t.fajr,
        sunrise = t.sunrise,
        dhuhr = t.dhuhr,
        asr = t.asr,
        maghrib = t.maghrib,
        isha = t.isha,
    )
}

/** The upcoming prayer relative to [now], plus the one currently in effect. */
data class NextPrayer(
    val name: PrayerName,
    val at: Instant,
    /** The most recently passed marker, or null before Fajr. */
    val currentName: PrayerName?,
)

/**
 * The next upcoming marker. Mirrors the desktop `useNextPrayer` rollover: once
 * every marker has passed, the next is tomorrow's Fajr (approximated as today's
 * Fajr plus one day, as the Expo scaffold does) and the current marker is Isha.
 */
fun nextPrayer(times: PrayerTimesResult, now: Instant): NextPrayer {
    for (i in PRAYER_ORDER.indices) {
        val name = PRAYER_ORDER[i]
        val at = times.at(name)
        if (at.isAfter(now)) {
            return NextPrayer(name, at, if (i > 0) PRAYER_ORDER[i - 1] else null)
        }
    }
    return NextPrayer(PrayerName.FAJR, times.fajr.plusSeconds(24 * 60 * 60), PrayerName.ISHA)
}
