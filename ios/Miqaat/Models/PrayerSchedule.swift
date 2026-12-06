import Foundation

/// A single marker and its clock time on a given day.
struct PrayerTime: Identifiable {
    let prayer: Prayer
    let date: Date
    var id: String { prayer.id }
}

/// One day's ordered prayer times for a location.
struct PrayerSchedule {
    let times: [PrayerTime]
    let timeZone: TimeZone

    /// The next upcoming marker relative to `now`, or `nil` if all have passed
    /// today (callers roll over to tomorrow's Fajr — see the desktop
    /// `useNextPrayer` logic this mirrors).
    func next(after now: Date = Date()) -> PrayerTime? {
        times.first { $0.date > now }
    }
}
