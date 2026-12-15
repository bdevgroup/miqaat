package com.developbettersolutions.miqaat.prayer

import com.google.gson.JsonParser
import java.time.Instant
import kotlin.test.Test
import kotlin.test.fail

/**
 * Golden parity test: recompute the same city x method x date x madhab matrix
 * the desktop canonical (adhan-js) produced and assert the Kotlin port agrees to
 * the minute. The fixtures in `src/test/resources/parity-fixtures.json` are the
 * same golden data the iOS app tests against (ios/MiqaatTests/Fixtures), emitted
 * by `scripts/gen-ios-parity-fixtures.mjs`. This is a pure-JVM unit test: it
 * needs no Android SDK or device, so `./gradlew :core:test` verifies prayer-time
 * parity on its own.
 */
class PrayerParityTest {

    private data class Mismatch(
        val city: String,
        val date: String,
        val method: Int,
        val madhab: Int,
        val prayer: String,
        val expected: String,
        val actual: String,
    )

    @Test
    fun matchesDesktopCanonicalToTheMinute() {
        val stream = checkNotNull(javaClass.getResourceAsStream("/parity-fixtures.json")) {
            "parity-fixtures.json not found on the test classpath"
        }
        val json = stream.bufferedReader().use { it.readText() }
        val entries = JsonParser.parseString(json).asJsonArray

        val mismatches = mutableListOf<Mismatch>()
        var checked = 0

        for (element in entries) {
            val e = element.asJsonObject
            val city = e.get("city").asString
            val dateStr = e.get("date").asString // e.g. "2026-03-20"
            val method = e.get("method").asInt
            val madhab = e.get("madhab").asInt
            val (year, month, day) = dateStr.split("-").map { it.toInt() }

            val result = computePrayerTimes(
                ComputeOptions(
                    lat = e.get("lat").asDouble,
                    lng = e.get("lng").asDouble,
                    date = DateComponents(year, month, day),
                    method = method,
                    madhab = madhab,
                    customFajrAngle = e.get("customFajrAngle").takeIf { !it.isJsonNull }?.asDouble,
                    customIshaAngle = e.get("customIshaAngle").takeIf { !it.isJsonNull }?.asDouble,
                    customIshaInterval = e.get("customIshaInterval").takeIf { !it.isJsonNull }?.asInt,
                ),
            ) ?: fail("computePrayerTimes returned null for $city $dateStr method=$method madhab=$madhab")

            val times = e.get("times").asJsonObject
            for (name in PRAYER_ORDER) {
                val key = name.name.lowercase()
                val expected = Instant.parse(times.get(key).asString)
                val actual = result.at(name)
                checked++
                if (expected.toEpochMilli().floorDiv(60_000L) != actual.toEpochMilli().floorDiv(60_000L)) {
                    mismatches += Mismatch(
                        city, dateStr, method, madhab, key, expected.toString(), actual.toString(),
                    )
                }
            }
        }

        if (mismatches.isNotEmpty()) {
            val detail = mismatches.take(25).joinToString("\n") {
                "  ${it.city} ${it.date} method=${it.method} madhab=${it.madhab} " +
                    "${it.prayer}: expected ${it.expected} got ${it.actual}"
            }
            fail(
                "${mismatches.size} of $checked prayer instants disagree with the desktop " +
                    "canonical (showing up to 25):\n$detail",
            )
        }
    }
}
