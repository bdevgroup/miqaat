import XCTest
import Adhan
@testable import Miqaat

/// Parity test: the Swift prayer-time port vs the desktop canonical (adhan-js).
///
/// `Fixtures/parity-fixtures.json` is generated from
/// `server/src/prayer-times/adhan-compute.ts` by
/// `scripts/gen-ios-parity-fixtures.mjs` (run with TZ=UTC). Each row is a
/// city x method x date x madhab case with the desktop's UTC instants. Here we
/// recompute the same case with `AdhanMapping` + Adhan Swift and assert every
/// prayer matches to within a minute.
final class PrayerParityTests: XCTestCase {

    private struct Fixture: Decodable {
        let city: String
        let lat: Double
        let lng: Double
        let date: String // "YYYY-MM-DD" (a UTC calendar day)
        let method: Int
        let madhab: Int
        let customFajrAngle: Double?
        let customIshaAngle: Double?
        let customIshaInterval: Int?
        let times: Times

        struct Times: Decodable {
            let fajr, sunrise, dhuhr, asr, maghrib, isha: String
        }
    }

    private func loadFixtures() throws -> [Fixture] {
        let url = try XCTUnwrap(
            Bundle(for: Self.self).url(forResource: "parity-fixtures", withExtension: "json"),
            "parity-fixtures.json not bundled in the test target"
        )
        return try JSONDecoder().decode([Fixture].self, from: try Data(contentsOf: url))
    }

    func testPortMatchesDesktopCanonical() throws {
        let fixtures = try loadFixtures()
        XCTAssertGreaterThan(fixtures.count, 100, "expected a full parity matrix")

        let iso = ISO8601DateFormatter()
        iso.formatOptions = [.withInternetDateTime, .withFractionalSeconds]

        // One minute: both libraries round to the nearest minute, so matches
        // should be exact; allow a minute for any rounding-boundary difference.
        let tolerance: TimeInterval = 60
        var maxDelta: TimeInterval = 0
        var checks = 0

        for f in fixtures {
            let settings = CalculationSettings(
                method: f.method,
                madhab: f.madhab,
                customFajrAngle: f.customFajrAngle,
                customIshaAngle: f.customIshaAngle,
                customIshaInterval: f.customIshaInterval
            )
            let params = AdhanMapping.parameters(for: settings)
            let coords = Coordinates(latitude: f.lat, longitude: f.lng)

            let ymd = f.date.split(separator: "-").compactMap { Int($0) }
            let comps = DateComponents(year: ymd[0], month: ymd[1], day: ymd[2])

            let label = "\(f.city) m\(f.method) s\(f.madhab) \(f.date)"
            let t = try XCTUnwrap(
                PrayerTimes(coordinates: coords, date: comps, calculationParameters: params),
                "PrayerTimes nil for \(label)"
            )

            func check(_ name: String, _ got: Date, _ expectedISO: String) {
                guard let expected = iso.date(from: expectedISO) else {
                    XCTFail("unparseable ISO \(expectedISO) for \(label)")
                    return
                }
                let delta = abs(got.timeIntervalSince(expected))
                maxDelta = max(maxDelta, delta)
                checks += 1
                XCTAssertLessThanOrEqual(
                    delta, tolerance,
                    "\(label) \(name): Δ \(Int(delta))s (swift \(got) vs desktop \(expected))"
                )
            }

            check("fajr", t.fajr, f.times.fajr)
            check("sunrise", t.sunrise, f.times.sunrise)
            check("dhuhr", t.dhuhr, f.times.dhuhr)
            check("asr", t.asr, f.times.asr)
            check("maghrib", t.maghrib, f.times.maghrib)
            check("isha", t.isha, f.times.isha)
        }

        print("Parity: \(checks) checks over \(fixtures.count) fixtures, max delta \(Int(maxDelta))s")
    }
}
