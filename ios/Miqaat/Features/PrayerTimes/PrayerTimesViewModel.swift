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
    @Published private(set) var settings: CalculationSettings
    /// A city the user pinned in Settings; when set it overrides the GPS fix.
    @Published private(set) var pinnedLocation: Location?
    /// The selected athan reciter id (`none` disables athan playback). This is
    /// the global default; a prayer may override it (see `perPrayerReciter`).
    @Published private(set) var reciter: String
    /// Per-prayer reciter overrides, keyed by `Prayer.rawValue`; a missing or
    /// empty value means "follow the global `reciter`". Mirrors the desktop
    /// `reciter_<prayer>` settings — e.g. a distinct Fajr athan.
    @Published private(set) var perPrayerReciter: [String: String]

    /// Plays the athan when a prayer time arrives (foreground only).
    let athan = AthanPlayer()

    private let service: PrayerTimeComputing
    private let locationManager: LocationManager?
    private let scheduler = NotificationScheduler()
    private let isLive: Bool
    private static let notificationsKey = "notifications_enabled"
    private static let reciterKey = "reciter"
    private var timer: AnyCancellable?
    private var cancellables = Set<AnyCancellable>()
    /// The upcoming instant we are counting toward; when `now` crosses it the
    /// athan fires once, then this re-arms to the next instant.
    private var armed: PrayerTime?

    init(
        service: PrayerTimeComputing = AdhanPrayerTimeService(),
        locationManager: LocationManager? = LocationManager(),
        fallback: Location = .mecca,
        settings: CalculationSettings = .default
    ) {
        let live = locationManager != nil
        let loadedSettings = live ? Self.loadSettings() : settings
        let loadedPinned = live ? Self.loadPinned() : nil
        let initial = loadedPinned ?? fallback

        self.service = service
        self.locationManager = locationManager
        self.isLive = live
        self.settings = loadedSettings
        self.pinnedLocation = loadedPinned
        self.reciter = live ? Self.loadReciter() : ReciterCatalog.defaultID
        self.perPrayerReciter = live ? Self.loadPerPrayerReciters() : [:]
        self.location = initial
        self.schedule = service.schedule(for: Date(), at: initial, settings: loadedSettings)
        self.locationState = loadedPinned != nil ? .resolved : (live ? .resolving : .resolved)
        self.notificationsEnabled = UserDefaults.standard.object(forKey: Self.notificationsKey) as? Bool ?? true
        refresh()
        publishWidgetSnapshot()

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

    /// Re-book notifications so their titles/bodies switch to the newly chosen
    /// language (pending requests keep their old wording until re-scheduled).
    func onLanguageChanged() async {
        await rescheduleNotifications()
    }

    private func rescheduleNotifications() async {
        guard notificationsEnabled else { return }
        await scheduler.reschedule(
            location: location, service: service, settings: settings,
            prayerSounds: prayerNotificationSounds()
        )
    }

    /// The closed-app alert sound for each prayer, honouring the per-prayer
    /// reciter (its custom clip → bundled clip → default). Built here, on the
    /// main actor, because it reads the custom-reciter store.
    private func prayerNotificationSounds() -> [String: UNNotificationSound] {
        var out: [String: UNNotificationSound] = [:]
        for p in Prayer.allCases where p.isPrayer {
            let rid = reciter(for: p)
            if let custom = CustomReciterStore.shared.notifSoundName(for: rid) {
                out[p.rawValue] = UNNotificationSound(named: UNNotificationSoundName(custom))
            } else if let bundled = ReciterCatalog.notificationSoundFile(rid) {
                out[p.rawValue] = UNNotificationSound(named: UNNotificationSoundName(bundled))
            }
        }
        return out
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

    // MARK: Settings & location updates

    /// Current calculation-method display name.
    var methodName: String { CalculationCatalog.methodName(settings.method) }
    /// Current madhab display name.
    var madhabName: String { CalculationCatalog.madhabName(settings.madhab) }
    /// Current reciter display name. Custom (user-uploaded) reciters show a ★.
    var reciterName: String {
        if CustomReciter.isCustom(reciter),
           let name = CustomReciterStore.shared.displayName(for: reciter) {
            return "★ \(name)"
        }
        return ReciterCatalog.name(reciter)
    }
    /// Whether the shown location is a pinned city (vs. the live GPS fix).
    var isPinned: Bool { pinnedLocation != nil }

    /// Choose the athan reciter. `none` turns athan playback off; selecting a
    /// reciter stops any current playback (the caller can preview separately).
    func setReciter(_ id: String) {
        guard reciter != id else { return }
        reciter = id
        UserDefaults.standard.set(id, forKey: Self.reciterKey)
        athan.stop()
        // The reciter also chooses the closed-app prayer-alert sound, so re-book.
        Task { await rescheduleNotifications() }
    }

    /// Play a short preview of the given reciter (athan only, no dua).
    func previewReciter(_ id: String) {
        if athan.isPlaying { athan.stop() } else { athan.preview(reciterID: id) }
    }

    // MARK: Per-prayer reciter

    /// The reciter that actually sounds for a prayer: its override, else global.
    func reciter(for prayer: Prayer) -> String {
        let override = perPrayerReciter[prayer.rawValue] ?? ""
        return override.isEmpty ? reciter : override
    }

    /// The stored per-prayer override ("" means "follow the global default").
    func reciterOverride(for prayer: Prayer) -> String {
        perPrayerReciter[prayer.rawValue] ?? ""
    }

    /// Set (or clear, with an empty id) a prayer's reciter override.
    func setReciter(_ id: String, for prayer: Prayer) {
        perPrayerReciter[prayer.rawValue] = id
        let key = "reciter_\(prayer.rawValue)"
        if id.isEmpty { UserDefaults.standard.removeObject(forKey: key) }
        else { UserDefaults.standard.set(id, forKey: key) }
        athan.stop()
        Task { await rescheduleNotifications() }
    }

    /// Drop a reciter everywhere it's selected (global + any prayer), e.g. when
    /// a custom upload is deleted, so nothing points at a missing file.
    func forgetReciter(_ id: String) {
        if reciter == id { setReciter(ReciterCatalog.defaultID) }
        for p in Prayer.allCases where p.isPrayer && reciterOverride(for: p) == id {
            setReciter("", for: p)
        }
    }

    func setMethod(_ id: Int) {
        guard settings.method != id else { return }
        settings.method = id
        saveSettings()
        recompute()
    }

    func setMadhab(_ id: Int) {
        guard settings.madhab != id else { return }
        settings.madhab = id
        saveSettings()
        recompute()
    }

    func setCustomAngles(fajr: Double?, isha: Double?, interval: Int?) {
        settings.customFajrAngle = fajr
        settings.customIshaAngle = isha
        settings.customIshaInterval = interval
        saveSettings()
        recompute()
    }

    /// Pin a specific city, overriding the GPS fix.
    func pin(_ city: Location) {
        pinnedLocation = city
        savePinned(city)
        adopt(city)
    }

    /// Clear the pin and return to the live GPS fix.
    func useCurrentLocation() {
        pinnedLocation = nil
        savePinned(nil)
        if let last = locationManager?.location {
            adopt(last)
        } else {
            locationState = isLive ? .resolving : .resolved
            locationManager?.start()
        }
    }

    /// Recompute today's schedule for the current location + settings.
    private func recompute() {
        schedule = service.schedule(for: now, at: location, settings: settings)
        refresh(now: now)
        publishWidgetSnapshot()
        Task { await self.rescheduleNotifications() }
    }

    /// Mirror the current location + settings into the shared App Group so the
    /// home-screen widgets compute the same schedule, and refresh them. Live runs
    /// only (previews/tests don't touch the App Group).
    private func publishWidgetSnapshot() {
        guard isLive else { return }
        WidgetBridge.publish(location: location, settings: settings)
    }

    private func adopt(_ newLocation: Location) {
        location = newLocation
        locationState = .resolved
        recompute()
    }

    private func apply(_ newLocation: Location) {
        guard pinnedLocation == nil else { return } // a pinned city overrides GPS
        adopt(newLocation)
    }

    private func apply(_ status: CLAuthorizationStatus) {
        guard pinnedLocation == nil else { return } // pinned city needs no GPS
        switch status {
        case .denied, .restricted:
            if locationState != .resolved { locationState = .denied }
        case .notDetermined:
            locationState = .resolving
        default:
            break
        }
    }

    /// Recompute the next marker and the countdown string, and fire the athan
    /// when the instant we were counting toward has just arrived.
    func refresh(now: Date = Date()) {
        fireAthanIfDue(now: now)

        if let upcoming = schedule.next(after: now) {
            next = upcoming
            countdown = Self.format(interval: upcoming.date.timeIntervalSince(now))
            armed = upcoming
        } else {
            // All of today's markers have passed: roll over to tomorrow's Fajr.
            let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: now) ?? now
            let nextDay = service.schedule(for: tomorrow, at: location, settings: settings)
            if let fajr = nextDay.times.first(where: { $0.prayer == .fajr }) {
                next = fajr
                countdown = Self.format(interval: fajr.date.timeIntervalSince(now))
                armed = fajr
            }
        }
    }

    /// If the armed instant has just elapsed (a real prayer, within the last
    /// minute so a long background gap doesn't trigger a late athan), play it.
    /// Foreground-only: the per-second tick that calls this is paused while the
    /// app is backgrounded.
    private func fireAthanIfDue(now: Date) {
        guard let due = armed, now >= due.date else { return }
        armed = nil
        guard due.prayer.isPrayer, now.timeIntervalSince(due.date) < 60 else { return }
        let rid = reciter(for: due.prayer)
        guard rid != ReciterCatalog.noneID else { return }
        athan.play(reciterID: rid)
    }

    private static func format(interval: TimeInterval) -> String {
        let total = max(0, Int(interval))
        let h = total / 3600, m = (total % 3600) / 60, s = total % 60
        return String(format: "%02d:%02d:%02d", h, m, s)
    }

    // MARK: Persistence

    private func saveSettings() {
        let d = UserDefaults.standard
        d.set(settings.method, forKey: "calc_method")
        d.set(settings.madhab, forKey: "madhab")
        setOptional(settings.customFajrAngle, "custom_fajr_angle")
        setOptional(settings.customIshaAngle, "custom_isha_angle")
        setOptional(settings.customIshaInterval.map(Double.init), "custom_isha_interval")
    }

    private func setOptional(_ value: Double?, _ key: String) {
        if let value { UserDefaults.standard.set(value, forKey: key) }
        else { UserDefaults.standard.removeObject(forKey: key) }
    }

    private static func loadSettings() -> CalculationSettings {
        let d = UserDefaults.standard
        guard d.object(forKey: "calc_method") != nil else { return .default }
        func dbl(_ k: String) -> Double? { d.object(forKey: k) == nil ? nil : d.double(forKey: k) }
        let interval = d.object(forKey: "custom_isha_interval") == nil ? nil : Int(d.double(forKey: "custom_isha_interval"))
        return CalculationSettings(
            method: d.integer(forKey: "calc_method"),
            madhab: d.integer(forKey: "madhab"),
            customFajrAngle: dbl("custom_fajr_angle"),
            customIshaAngle: dbl("custom_isha_angle"),
            customIshaInterval: interval
        )
    }

    private func savePinned(_ loc: Location?) {
        let d = UserDefaults.standard
        if let loc {
            d.set(loc.name, forKey: "pinned_name")
            d.set(loc.latitude, forKey: "pinned_lat")
            d.set(loc.longitude, forKey: "pinned_lng")
            d.set(loc.timeZoneIdentifier, forKey: "pinned_tz")
        } else {
            ["pinned_name", "pinned_lat", "pinned_lng", "pinned_tz"].forEach(d.removeObject(forKey:))
        }
    }

    private static func loadReciter() -> String {
        UserDefaults.standard.string(forKey: reciterKey) ?? ReciterCatalog.defaultID
    }

    private static func loadPerPrayerReciters() -> [String: String] {
        var out: [String: String] = [:]
        for p in Prayer.allCases where p.isPrayer {
            if let v = UserDefaults.standard.string(forKey: "reciter_\(p.rawValue)"), !v.isEmpty {
                out[p.rawValue] = v
            }
        }
        return out
    }

    private static func loadPinned() -> Location? {
        let d = UserDefaults.standard
        guard let name = d.string(forKey: "pinned_name"),
              let tz = d.string(forKey: "pinned_tz"),
              d.object(forKey: "pinned_lat") != nil else { return nil }
        return Location(
            name: name,
            latitude: d.double(forKey: "pinned_lat"),
            longitude: d.double(forKey: "pinned_lng"),
            timeZoneIdentifier: tz
        )
    }
}

extension PrayerTimesViewModel {
    /// A deterministic view model (no CoreLocation) for previews and tests.
    static var preview: PrayerTimesViewModel {
        PrayerTimesViewModel(locationManager: nil, fallback: .mecca)
    }
}
