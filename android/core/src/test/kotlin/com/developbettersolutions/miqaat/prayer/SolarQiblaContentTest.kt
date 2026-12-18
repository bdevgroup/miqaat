package com.developbettersolutions.miqaat.prayer

import java.time.Instant
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Golden-value tests for the pure ports shared with the iOS/desktop apps:
 * [Qibla] bearing/distance, [SolarPhase] phase selection, and [ContentRotation]
 * day rotation. These run on a plain JDK (no Android, no device).
 */
class SolarQiblaContentTest {

    // --- Qibla ---------------------------------------------------------------

    @Test
    fun qibla_due_north_of_kaaba_points_south() {
        // A point 10 degrees of latitude due north of the Kaaba (same longitude)
        // must have a bearing of 180 (south) and a non-trivial distance.
        val q = Qibla.from(Qibla.MAKKAH_LAT + 10, Qibla.MAKKAH_LNG)
        assertTrue(abs(q.bearing - 180.0) < 0.01, "bearing ${q.bearing} expected ~180")
        assertTrue(q.distanceKm in 1100.0..1120.0, "distance ${q.distanceKm}")
    }

    @Test
    fun qibla_due_south_of_kaaba_points_north() {
        val q = Qibla.from(Qibla.MAKKAH_LAT - 10, Qibla.MAKKAH_LNG)
        // Due north is 0 (== 360); accept either end.
        val norm = if (q.bearing > 180) 360.0 - q.bearing else q.bearing
        assertTrue(norm < 0.01, "bearing ${q.bearing} expected ~0/360")
    }

    @Test
    fun qibla_from_london_matches_known_values() {
        val q = Qibla.from(51.5074, -0.1278)
        assertTrue(abs(q.bearing - 118.99) < 0.5, "London bearing ${q.bearing} expected ~119")
        assertTrue(abs(q.distanceKm - 4789.0) < 25.0, "London distance ${q.distanceKm} expected ~4789")
    }

    // --- SolarPhase ----------------------------------------------------------

    private val fajr = Instant.ofEpochSecond(1_000_000)
    private val sunrise = Instant.ofEpochSecond(1_005_000)
    private val dhuhr = Instant.ofEpochSecond(1_025_000)
    private val asr = Instant.ofEpochSecond(1_038_000)
    private val maghrib = Instant.ofEpochSecond(1_047_000)
    private val isha = Instant.ofEpochSecond(1_051_000)

    private fun phaseAt(now: Instant) =
        SolarPhase.current(now, fajr, sunrise, dhuhr, asr, maghrib, isha)

    @Test
    fun solar_phase_boundaries() {
        assertEquals("night", phaseAt(fajr.minusSeconds(10)).id)
        assertEquals("predawn", phaseAt(fajr.plusSeconds(10)).id)
        assertEquals("morning", phaseAt(sunrise.plusSeconds(10)).id)
        assertEquals("midday", phaseAt(dhuhr.plusSeconds(10)).id)
        assertEquals("afternoon", phaseAt(asr.plusSeconds(10)).id)
        assertEquals("dusk", phaseAt(maghrib.plusSeconds(10)).id)
        assertEquals("evening", phaseAt(isha.plusSeconds(10)).id)
    }

    @Test
    fun solar_phase_t_runs_zero_to_one() {
        assertEquals(0.0, phaseAt(fajr.minusSeconds(10)).t, 1e-9)
        assertEquals(1.0, phaseAt(isha.plusSeconds(10)).t, 1e-9)
        val mid = phaseAt(Instant.ofEpochSecond((fajr.epochSecond + isha.epochSecond) / 2))
        assertTrue(mid.t in 0.49..0.51, "mid t ${mid.t}")
    }

    @Test
    fun solar_phase_midday_fallback_when_schedule_missing() {
        val p = SolarPhase.current(Instant.now(), null, null, null, null, null, null)
        assertEquals("midday", p.id)
        assertEquals(0.5, p.t, 1e-9)
    }

    // --- ContentRotation -----------------------------------------------------

    @Test
    fun content_rotation_day_index_and_pools() {
        assertEquals(0L, ContentRotation.dayIndex(0))
        assertEquals(1L, ContentRotation.dayIndex(86_400))
        assertEquals(ContentRotation.surahPool[0], ContentRotation.surahOfDay(0))
        assertEquals(ContentRotation.surahPool[1], ContentRotation.surahOfDay(86_400))
        assertEquals(ContentRotation.hadithPool[0], ContentRotation.hadithOfDay(0))
        assertEquals(1, ContentRotation.kahfAyaOfDay(0))
        assertEquals(2, ContentRotation.kahfAyaOfDay(86_400))
    }

    @Test
    fun content_rotation_wraps_and_stays_in_range() {
        for (day in 0 until 400) {
            val secs = day.toLong() * 86_400
            assertTrue(ContentRotation.surahOfDay(secs) in ContentRotation.surahPool)
            assertTrue(ContentRotation.hadithOfDay(secs) in ContentRotation.hadithPool)
            assertTrue(ContentRotation.kahfAyaOfDay(secs) in 1..ContentRotation.KAHF_AYA_COUNT)
        }
    }
}
