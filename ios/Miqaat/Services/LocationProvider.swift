import Foundation

/// A geographic point with the civil time zone used to format its prayer times.
struct Location: Equatable {
    let name: String
    let latitude: Double
    let longitude: Double
    let timeZoneIdentifier: String

    var timeZone: TimeZone { TimeZone(identifier: timeZoneIdentifier) ?? .current }

    static let mecca = Location(
        name: "Mecca",
        latitude: 21.4225,
        longitude: 39.8262,
        timeZoneIdentifier: "Asia/Riyadh"
    )

    static let london = Location(
        name: "London",
        latitude: 51.5074,
        longitude: -0.1278,
        timeZoneIdentifier: "Europe/London"
    )
}

/// Supplies a static starting location.
///
/// The live device position now comes from `LocationManager` (CoreLocation),
/// which the view model observes. This protocol stays for the pre-fix fallback
/// and for deterministic previews/tests.
///
/// TODO: add a saved-location picker so the user can pin a city, matching the
/// roadmap.
protocol LocationProviding {
    func currentLocation() -> Location
}

/// Hardcoded location, same placeholder the Expo scaffold uses (Mecca default).
struct StubLocationProvider: LocationProviding {
    var location: Location = .mecca
    func currentLocation() -> Location { location }
}
