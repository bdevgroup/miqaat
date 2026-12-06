import Foundation
import CoreLocation

/// Forward geocoding for the saved-location picker: turn a typed place name into
/// a `Location` (coordinates + civil time zone). Needs network; the presets
/// below work offline.
struct GeocodingService {
    private let geocoder = CLGeocoder()

    /// Resolve a search string to up to a few candidate locations.
    func search(_ query: String) async -> [Location] {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else { return [] }
        guard let placemarks = try? await geocoder.geocodeAddressString(trimmed) else { return [] }
        return placemarks.compactMap { Self.location(from: $0) }
    }

    private static func location(from placemark: CLPlacemark) -> Location? {
        guard let coordinate = placemark.location?.coordinate else { return nil }
        let name = placemark.locality
            ?? placemark.name
            ?? placemark.administrativeArea
            ?? placemark.country
            ?? "Location"
        let tz = placemark.timeZone?.identifier ?? TimeZone.current.identifier
        return Location(
            name: name,
            latitude: coordinate.latitude,
            longitude: coordinate.longitude,
            timeZoneIdentifier: tz
        )
    }
}

extension Location {
    /// A few well-known cities for quick, offline pinning.
    static let presets: [Location] = [
        .mecca,
        Location(name: "Madinah", latitude: 24.4672, longitude: 39.6111, timeZoneIdentifier: "Asia/Riyadh"),
        Location(name: "Istanbul", latitude: 41.0082, longitude: 28.9784, timeZoneIdentifier: "Europe/Istanbul"),
        Location(name: "Cairo", latitude: 30.0444, longitude: 31.2357, timeZoneIdentifier: "Africa/Cairo"),
        .london,
        Location(name: "New York", latitude: 40.7128, longitude: -74.0060, timeZoneIdentifier: "America/New_York"),
        Location(name: "Jakarta", latitude: -6.2088, longitude: 106.8456, timeZoneIdentifier: "Asia/Jakarta"),
    ]
}
