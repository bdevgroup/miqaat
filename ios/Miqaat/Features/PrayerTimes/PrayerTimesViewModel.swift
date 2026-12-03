import Foundation
import CoreLocation
import Combine
import UserNotifications

/// How the current location was obtained, for the UI to reflect.
enum LocationState: Equatable {
    /// Waiting on authorization or the first fix; showing the fallback.
    case resolving
    /// A real device fix is in use.
    case resolved
    /// Location access was denied or restricted; showing the fallback.
    case denied
}

/// Visual state of a single marker in the prayer grid.
enum MarkerState: Equatable {
    case next     // the upcoming marker the countdown points at
    case current  // most-recently-passed marker
    case passed   // elapsed earlier today
    case upcoming // later today, not next
}

/// Shared home view model: holds the current location and today's schedule, a
/// ticking "next prayer" + countdown (mirroring the desktop `useNextPrayer`
/// hook, rollover included), the live compass heading, and the derived solar
/// phase. Drives the hero, the prayer grid, the Hijri card and the Qibla card.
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
    @Published private(set) var now: Date = Date()
    @Published private(set) var heading: Double?
    @Published private(set) var locationState: LocationState
    @Published private(set) var notificationsEnabled: Bool
    @Published private(set) var notificationStatus: UNAuthorizationStatus = .notDetermined

    private let service: PrayerTimeComputing
    private let settings: CalculationSettings
    private let locationManager: LocationManager?
    private let scheduler = NotificationScheduler()
    private static let notificationsKey = "notifications_enabled"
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
        self.notificationsEnabled = UserDefaults.standard.object(forKey: Self.notificationsKey) as? Bool ?? true
        refresh()

        timer = Timer.publish(every: 1, on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] _ in
                guard let self else { return }
                self.now = Date()
                self.refresh(now: self.now)
            }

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

            locationManager.$heading
                .receive(on: RunLoop.main)
                .sink { [weak self] h in self?.heading = h }
                .store(in: &cancellables)

            locationManager.start()
            Task { await self.bootstrapNotifications() }
        }
    }

    // MARK: Notifications

    /// On launch: read the live authorization status, prompt once if the user
    /// has notifications on and hasn't been asked, then schedule.
    private func bootstrapNotifications() async {
        notificationStatus = await scheduler.authorizationStatus()
        guard notificationsEnabled else { return }
        if notificationStatus == .notDetermined {
            _ = await scheduler.requestAuthorization()
            notificationStatus = await scheduler.authorizationStatus()
        }
        await rescheduleNotifications()
    }

    /// Toggle prayer notifications from the UI.
    func setNotifications(_ on: Bool) async {
        notificationsEnabled = on
        UserDefaults.standard.set(on, forKey: Self.notificationsKey)
        if on {
            if notificationStatus == .notDetermined {
                _ = await scheduler.requestAuthorization()
            }
            notificationStatus = await scheduler.authorizationStatus()
            await rescheduleNotifications()
        } else {
            scheduler.cancelAll()
        }
    }

    /// Re-read the authorization status (e.g. when returning from Settings).
    func refreshNotificationStatus() async {
        notificationStatus = await scheduler.authorizationStatus()
    }

    private func rescheduleNotifications() async {
        guard notificationsEnabled else { return }
        await scheduler.reschedule(location: location, service: service, settings: settings)
    }

    // MARK: Derived

    /// Qibla bearing + distance for the current location.
    var qibla: Qibla {
        Qibla.from(latitude: location.latitude, longitude: location.longitude)
    }

    /// The current solar phase (tints the hero, positions the sun).
    var phase: SolarPhase {
        SolarPhase.current(now: now, times: schedule)
    }

    /// The Hijri date for the current location's civil day.
    var hijri: HijriDate {
        HijriCalendar.date(for: now, timeZone: schedule.timeZone)
    }

    private var currentMarkerID: PrayerTime.ID? {
        schedule.times.filter { $0.date <= now }.max { $0.date < $1.date }?.id
    }

    /// Classify a marker for the grid's visual state.
    func state(for time: PrayerTime) -> MarkerState {
        if time.id == next?.id { return .next }
        if time.date <= now { return time.id == currentMarkerID ? .current : .passed }
        return .upcoming
    }

    // MARK: Updates

    private func apply(_ newLocation: Location) {
        location = newLocation
        locationState = .resolved
        schedule = service.schedule(for: now, at: newLocation, settings: settings)
        refresh(now: now)
        Task { await self.rescheduleNotifications() }
    }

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
