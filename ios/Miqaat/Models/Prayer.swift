import Foundation

/// The six daily markers Miqāt shows. `sunrise` is displayed but is not a
/// prayer; it ends Fajr's window. Order is the natural order through the day.
enum Prayer: String, CaseIterable, Identifiable {
    case fajr
    case sunrise
    case dhuhr
    case asr
    case maghrib
    case isha

    var id: String { rawValue }

    /// English display name. Localised strings (EN/FR/AR/UR) come later,
    /// mirroring the desktop i18n dictionary.
    var displayName: String {
        switch self {
        case .fajr: return "Fajr"
        case .sunrise: return "Sunrise"
        case .dhuhr: return "Dhuhr"
        case .asr: return "Asr"
        case .maghrib: return "Maghrib"
        case .isha: return "Isha"
        }
    }

    /// Whether this marker is an actual prayer (sunrise is not).
    var isPrayer: Bool { self != .sunrise }

    /// SF Symbol for the marker, mirroring the desktop's lucide icons
    /// (CloudMoon / Sunrise / Sun / CloudSun / Sunset / Moon).
    var symbolName: String {
        switch self {
        case .fajr: return "cloud.moon"
        case .sunrise: return "sunrise"
        case .dhuhr: return "sun.max"
        case .asr: return "cloud.sun"
        case .maghrib: return "sunset"
        case .isha: return "moon"
        }
    }
}
