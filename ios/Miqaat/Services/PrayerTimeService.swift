import Foundation

/// Computes a day's `PrayerSchedule` for a location.
///
/// TODO (parity): port the desktop server's Aladhan-method -> parameter mapping
/// (`server/src/prayer-times/adhan-compute.ts`) and the `adhan` astronomical
/// algorithm to Swift, and cover it with a parity test against the canonical
/// fixtures so iOS, Android, desktop, and the Expo scaffold agree to the minute.
protocol PrayerTimeComputing {
    func schedule(for date: Date, at location: Location) -> PrayerSchedule
}

/// Placeholder that returns fixed, plausible times so the UI renders during
/// scaffolding. NOT astronomically correct — replace with the real port.
struct StubPrayerTimeService: PrayerTimeComputing {
    func schedule(for date: Date, at location: Location) -> PrayerSchedule {
        let tz = location.timeZone
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = tz

        func at(_ hour: Int, _ minute: Int) -> Date {
            cal.date(bySettingHour: hour, minute: minute, second: 0, of: date) ?? date
        }

        // Fixed placeholder clock times (local to the location's time zone).
        let times: [PrayerTime] = [
            PrayerTime(prayer: .fajr, date: at(5, 12)),
            PrayerTime(prayer: .sunrise, date: at(6, 34)),
            PrayerTime(prayer: .dhuhr, date: at(12, 18)),
            PrayerTime(prayer: .asr, date: at(15, 41)),
            PrayerTime(prayer: .maghrib, date: at(18, 2)),
            PrayerTime(prayer: .isha, date: at(19, 24)),
        ]
        return PrayerSchedule(times: times, timeZone: tz)
    }
}
