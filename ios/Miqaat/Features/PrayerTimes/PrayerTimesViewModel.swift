import Foundation
import CoreLocation
import Combine

/// How the current location was obtained, for the UI to reflect.
enum LocationState: Equatable {
    /// Waiting on authorization or the first fix; showing the fallback.
    case resolving
    /// A real device fix is in use.
    case resolved
    /// Location access was denied or restricted; showing the fallback.
    case denied
}

/// Drives `PrayerTimesView`: holds today's schedule for the current location and
/// publishes a ticking "next prayer" + countdown, mirroring the desktop
/// `useNextPrayer` hook (including the all-passed -> tomorrow's Fajr rollover).
///
/// Location comes from `LocationManager` (CoreLocation) when provided: it starts
/// from `fallback` (Mecca) and recomputes the schedule the moment a device fix
/// arrives. Pass `locationManager: nil` for deterministic previews/tests.
@MainActor
final class PrayerTimesViewModel: ObservableObject {
    @Published private(set) var location: Location
    @Published private(set) var schedule: PrayerSchedule
    @Published private(set) var next: PrayerTime?
    @Published private(set) var countdown: String = ""
    @Published private(set) var locationState: LocationState

    private let service: PrayerTimeComputing
    private let settings: CalculationSettings
    private let locationManager: LocationManager?
    private var timer: AnyCancellable?
    private var cancellables = Set<AnyCancellable>()

    init(
        service: PrayerTimeComputing = AdhanPrayerTimeService(),
        locationManager: LocationManager? = LocationManager(),
        fallback: Location = .mecca,
        settings: CalculationSettings = .default
    ) {
        self.service = service
        self.settings = settings
        self.locationManager = locationManager
        self.location = fallback
        self.schedule = service.schedule(for: Date(), at: fallback, settings: settings)
        self.locationState = locationManager == nil ? .resolved : .resolving
        refresh()

        timer = Timer.publish(every: 1, on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] _ in self?.refresh() }

        if let locationManager {
            locationManager.$location
                .compactMap { $0 }
                .receive(on: RunLoop.main)
                .sink { [weak self] loc in self?.apply(loc) }
                .store(in: &cancellables)

            locationManager.$status
                .receive(on: RunLoop.main)
                .sink { [weak self] status in self?.apply(status) }
                .store(in: &cancellables)

            locationManager.start()
        }
    }

    /// Adopt a resolved device location and recompute today's schedule.
    private func apply(_ newLocation: Location) {
        location = newLocation
        locationState = .resolved
        schedule = service.schedule(for: Date(), at: newLocation, settings: settings)
        refresh()
    }

    /// Reflect an authorization change: denial keeps the fallback schedule.
    private func apply(_ status: CLAuthorizationStatus) {
        switch status {
        case .denied, .restricted:
            if locationState != .resolved { locationState = .denied }
        case .notDetermined:
            locationState = .resolving
        default:
            break
        }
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

extension PrayerTimesViewModel {
    /// A deterministic view model (no CoreLocation) for previews and tests.
    static var preview: PrayerTimesViewModel {
        PrayerTimesViewModel(locationManager: nil, fallback: .mecca)
    }
}
