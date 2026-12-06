import SwiftUI

/// Solar phase → hero gradient + sundial colours, a direct port of the desktop
/// `client/src/lib/solarPhase.ts`. The hero tints its surface with `inner`/
/// `outer`, writes its text in `text`, and places the sun dot at `t` (0 = Fajr,
/// 1 = Isha) along the sundial arc, coloured `sun`.
struct SolarPhase: Equatable {
    let id: String
    let outer: Color
    let inner: Color
    let text: Color
    let sun: Color
    let t: Double

    // Brand legibility pair, shared by every phase (cream / warm-black).
    private static let textLight = Color(h: 40, s: 0.33, l: 0.94)
    private static let textDark  = Color(h: 40, s: 0.14, l: 0.10)

    /// Map `now` to a phase using the day's prayer instants. `fajr…isha` are
    /// the six markers; pass `nil` times before the schedule is ready.
    static func current(now: Date, times: PrayerSchedule) -> SolarPhase {
        func at(_ p: Prayer) -> Date? { times.times.first { $0.prayer == p }?.date }
        guard
            let fajr = at(.fajr), let sunrise = at(.sunrise), let dhuhr = at(.dhuhr),
            let asr = at(.asr), let maghrib = at(.maghrib), let isha = at(.isha)
        else {
            return SolarPhase(id: "midday",
                              outer: Color(h: 40, s: 0.18, l: 0.96),
                              inner: Color(h: 35, s: 0.35, l: 0.88),
                              text: textDark, sun: Color(h: 48, s: 0.95, l: 0.55), t: 0.5)
        }

        let span = max(1, isha.timeIntervalSince(fajr))
        let t = min(1, max(0, now.timeIntervalSince(fajr) / span))

        if now < fajr {
            return SolarPhase(id: "night",
                              outer: Color(h: 220, s: 0.25, l: 0.12),
                              inner: Color(h: 225, s: 0.35, l: 0.22),
                              text: textLight, sun: Color(h: 40, s: 0.25, l: 0.78), t: 0)
        }
        if now < sunrise {
            return SolarPhase(id: "predawn",
                              outer: Color(h: 245, s: 0.30, l: 0.28),
                              inner: Color(h: 20, s: 0.55, l: 0.70),
                              text: textLight, sun: Color(h: 15, s: 0.80, l: 0.62), t: t)
        }
        if now < dhuhr {
            return SolarPhase(id: "morning",
                              outer: Color(h: 35, s: 0.60, l: 0.88),
                              inner: Color(h: 45, s: 0.75, l: 0.78),
                              text: textDark, sun: Color(h: 28, s: 0.92, l: 0.55), t: t)
        }
        if now < asr {
            return SolarPhase(id: "midday",
                              outer: Color(h: 42, s: 0.50, l: 0.92),
                              inner: Color(h: 38, s: 0.70, l: 0.82),
                              text: textDark, sun: Color(h: 48, s: 0.95, l: 0.56), t: t)
        }
        if now < maghrib {
            return SolarPhase(id: "afternoon",
                              outer: Color(h: 30, s: 0.60, l: 0.78),
                              inner: Color(h: 20, s: 0.75, l: 0.68),
                              text: textDark, sun: Color(h: 35, s: 0.88, l: 0.55), t: t)
        }
        if now < isha {
            return SolarPhase(id: "dusk",
                              outer: Color(h: 15, s: 0.65, l: 0.45),
                              inner: Color(h: 280, s: 0.40, l: 0.35),
                              text: textLight, sun: Color(h: 12, s: 0.80, l: 0.52), t: t)
        }
        return SolarPhase(id: "evening",
                          outer: Color(h: 225, s: 0.30, l: 0.18),
                          inner: Color(h: 245, s: 0.35, l: 0.28),
                          text: textLight, sun: Color(h: 35, s: 0.55, l: 0.58), t: 1)
    }

    /// Phase label, e.g. "Morning" — matches the desktop's `phase.*` strings.
    var label: String { id.prefix(1).uppercased() + id.dropFirst() }
}
