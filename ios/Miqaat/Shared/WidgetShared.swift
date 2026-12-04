import Foundation
import WidgetKit

/// The compact state the home-screen widgets need: where to compute prayer
/// times, with which settings, and in which language. The app writes this into
/// the shared App Group whenever the location or calculation settings change;
/// the widget extension reads it and computes the day's schedule itself (reusing
/// the same `AdhanPrayerTimeService`), so the widget matches the app to the
/// minute without the app and the extension sharing any live state.
struct WidgetSnapshot: Codable, Equatable {
    var name: String
    var latitude: Double
    var longitude: Double
    var timeZoneIdentifier: String

    var method: Int
    var madhab: Int
    var customFajrAngle: Double?
    var customIshaAngle: Double?
    var customIshaInterval: Int?

    /// The app language (`AppLang.rawValue`): en / fr / ar / ur.
    var lang: String

    var location: Location {
        Location(name: name, latitude: latitude, longitude: longitude,
                 timeZoneIdentifier: timeZoneIdentifier)
    }

    var settings: CalculationSettings {
        CalculationSettings(method: method, madhab: madhab,
                            customFajrAngle: customFajrAngle,
                            customIshaAngle: customIshaAngle,
                            customIshaInterval: customIshaInterval)
    }

    init(location: Location, settings: CalculationSettings, lang: String) {
        self.name = location.name
        self.latitude = location.latitude
        self.longitude = location.longitude
        self.timeZoneIdentifier = location.timeZoneIdentifier
        self.method = settings.method
        self.madhab = settings.madhab
        self.customFajrAngle = settings.customFajrAngle
        self.customIshaAngle = settings.customIshaAngle
        self.customIshaInterval = settings.customIshaInterval
        self.lang = lang
    }

    /// The default shown before the app has ever published (Mecca, the app's
    /// own fallback) in the device language.
    static var fallback: WidgetSnapshot {
        WidgetSnapshot(location: .mecca, settings: .default, lang: WidgetBridge.deviceLanguage)
    }
}

/// Reads and writes the widget snapshot in the shared App Group, and nudges
/// WidgetKit to refresh. Used by the app (write) and the extension (read).
enum WidgetBridge {
    static let appGroup = "group.com.developbettersolutions.miqaat"
    private static let snapshotKey = "widget_snapshot"
    private static let languageKey = "language"

    private static var store: UserDefaults? { UserDefaults(suiteName: appGroup) }

    /// The device's language code, used before any explicit choice is saved.
    static var deviceLanguage: String {
        Locale.preferredLanguages.first
            .flatMap { Locale(identifier: $0).language.languageCode?.identifier } ?? "en"
    }

    /// App side: publish the current location + settings (language is read from
    /// the app's own saved choice) and reload the widgets.
    static func publish(location: Location, settings: CalculationSettings) {
        let lang = UserDefaults.standard.string(forKey: languageKey) ?? deviceLanguage
        let snapshot = WidgetSnapshot(location: location, settings: settings, lang: lang)
        write(snapshot)
    }

    /// App side: the language changed in Settings — update just that field on the
    /// stored snapshot (if any) and reload the widgets.
    static func updateLanguage(_ code: String) {
        guard var snapshot = load() else { WidgetCenter.shared.reloadAllTimelines(); return }
        snapshot.lang = code
        write(snapshot)
    }

    /// Extension side: the last published snapshot, or the fallback.
    static func load() -> WidgetSnapshot? {
        guard let data = store?.data(forKey: snapshotKey) else { return nil }
        return try? JSONDecoder().decode(WidgetSnapshot.self, from: data)
    }

    private static func write(_ snapshot: WidgetSnapshot) {
        if let data = try? JSONEncoder().encode(snapshot) {
            store?.set(data, forKey: snapshotKey)
        }
        WidgetCenter.shared.reloadAllTimelines()
    }
}
