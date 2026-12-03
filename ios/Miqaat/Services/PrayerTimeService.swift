import Foundation
import Adhan

/// Computes a day's `PrayerSchedule` for a location and calculation settings.
protocol PrayerTimeComputing {
    func schedule(for date: Date, at location: Location, settings: CalculationSettings) -> PrayerSchedule
}

/// Real service backed by the Adhan Swift library (the sibling of the desktop's
/// adhan-js). Parameters come from `AdhanMapping`, so the results match the
/// desktop canonical and the Expo scaffold (verified by MiqaatTests parity tests).
struct AdhanPrayerTimeService: PrayerTimeComputing {
    func schedule(
        for date: Date,
        at location: Location,
        settings: CalculationSettings = .default
    ) -> PrayerSchedule {
        let coords = Coordinates(latitude: location.latitude, longitude: location.longitude)
        let params = AdhanMapping.parameters(for: settings)

        // Use the civil day at the location to pick which date to compute.
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = location.timeZone
        let comps = cal.dateComponents([.year, .month, .day], from: date)

        guard let t = PrayerTimes(coordinates: coords, date: comps, calculationParameters: params) else {
            // Only happens near the poles under midnight-sun / polar-night.
            return PrayerSchedule(times: [], timeZone: location.timeZone)
        }

        return PrayerSchedule(
            times: [
                PrayerTime(prayer: .fajr, date: t.fajr),
                PrayerTime(prayer: .sunrise, date: t.sunrise),
                PrayerTime(prayer: .dhuhr, date: t.dhuhr),
                PrayerTime(prayer: .asr, date: t.asr),
                PrayerTime(prayer: .maghrib, date: t.maghrib),
                PrayerTime(prayer: .isha, date: t.isha),
            ],
            timeZone: location.timeZone
        )
    }
}
