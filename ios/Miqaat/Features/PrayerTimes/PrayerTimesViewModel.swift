import Foundation
import Combine

/// Drives `PrayerTimesView`: holds today's schedule for the current location and
/// publishes a ticking "next prayer" + countdown, mirroring the desktop
/// `useNextPrayer` hook (including the all-passed -> tomorrow's Fajr rollover).
@MainActor
final class PrayerTimesViewModel: ObservableObject {
    @Published private(set) var location: Location
    @Published private(set) var schedule: PrayerSchedule
    @Published private(set) var next: PrayerTime?
    @Published private(set) var countdown: String = ""

    private let service: PrayerTimeComputing
    private let settings: CalculationSettings
    private var timer: AnyCancellable?

    init(
        service: PrayerTimeComputing = AdhanPrayerTimeService(),
        locationProvider: LocationProviding = StubLocationProvider(),
        settings: CalculationSettings = .default
    ) {
        self.service = service
        self.settings = settings
        let loc = locationProvider.currentLocation()
        self.location = loc
        self.schedule = service.schedule(for: Date(), at: loc, settings: settings)
        refresh()

        timer = Timer.publish(every: 1, on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] _ in self?.refresh() }
    }

    /// Recompute the next marker and the countdown string.
    func refresh(now: Date = Date()) {
        if let upcoming = schedule.next(after: now) {
            next = upcoming
            countdown = Self.format(interval: upcoming.date.timeIntervalSince(now))
        } else {
            // All of today's markers have passed: roll over to tomorrow's Fajr.
            let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: now) ?? now
            let nextDay = service.schedule(for: tomorrow, at: location, settings: settings)
            if let fajr = nextDay.times.first(where: { $0.prayer == .fajr }) {
                next = fajr
                countdown = Self.format(interval: fajr.date.timeIntervalSince(now))
            }
        }
    }

    private static func format(interval: TimeInterval) -> String {
        let total = max(0, Int(interval))
        let h = total / 3600, m = (total % 3600) / 60, s = total % 60
        return String(format: "%02d:%02d:%02d", h, m, s)
    }
}
