import Foundation
import CoreLocation
import Combine

/// CoreLocation-backed source of the device's current `Location`.
///
/// Publishes a resolved `Location` (coordinates + a civil time zone + a human
/// name) once a fix arrives. To stay useful offline, it publishes a
/// coordinate-only location immediately on the first fix (device time zone, a
/// generic name) and then refines the name and time zone via reverse geocoding
/// when that succeeds. Prayer-time maths needs only the coordinates; the time
/// zone only affects how the times are formatted.
final class LocationManager: NSObject, ObservableObject {
    /// The latest resolved location, or `nil` until the first fix.
    @Published private(set) var location: Location?
    /// The current CoreLocation authorization status.
    @Published private(set) var status: CLAuthorizationStatus
    /// Device compass heading in degrees from true north (0–360), or `nil` when
    /// heading is unavailable (e.g. the simulator). Drives the Qibla needle.
    @Published private(set) var heading: Double?

    private let manager = CLLocationManager()
    private let geocoder = CLGeocoder()

    override init() {
        status = manager.authorizationStatus
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyKilometer
    }

    /// Request authorization if needed, then ask for a one-shot fix and start
    /// compass updates for the Qibla needle.
    func start() {
        switch manager.authorizationStatus {
        case .notDetermined:
            manager.requestWhenInUseAuthorization()
        case .authorizedWhenInUse, .authorizedAlways:
            manager.requestLocation()
            startHeading()
        default:
            break
        }
    }

    private func startHeading() {
        guard CLLocationManager.headingAvailable() else { return }
        manager.headingFilter = 1
        manager.startUpdatingHeading()
    }

    private func publish(_ clLocation: CLLocation) {
        let coordinate = clLocation.coordinate

        // Immediate, offline-safe location so prayer times can compute right
        // away; refined below once reverse geocoding returns.
        let interim = Location(
            name: "Current location",
            latitude: coordinate.latitude,
            longitude: coordinate.longitude,
            timeZoneIdentifier: TimeZone.current.identifier
        )
        setLocation(interim)

        geocoder.reverseGeocodeLocation(clLocation) { [weak self] placemarks, _ in
            guard let self, let placemark = placemarks?.first else { return }
            let name = placemark.locality
                ?? placemark.name
                ?? placemark.administrativeArea
                ?? "Current location"
            let tzIdentifier = placemark.timeZone?.identifier ?? TimeZone.current.identifier
            self.setLocation(
                Location(
                    name: name,
                    latitude: coordinate.latitude,
                    longitude: coordinate.longitude,
                    timeZoneIdentifier: tzIdentifier
                )
            )
        }
    }

    private func setLocation(_ newValue: Location) {
        if Thread.isMainThread {
            location = newValue
        } else {
            DispatchQueue.main.async { self.location = newValue }
        }
    }

    private func setStatus(_ newValue: CLAuthorizationStatus) {
        if Thread.isMainThread {
            status = newValue
        } else {
            DispatchQueue.main.async { self.status = newValue }
        }
    }
}

extension LocationManager: CLLocationManagerDelegate {
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        setStatus(manager.authorizationStatus)
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            manager.requestLocation()
            startHeading()
        default:
            break
        }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let last = locations.last else { return }
        publish(last)
    }

    func locationManager(_ manager: CLLocationManager, didUpdateHeading newHeading: CLHeading) {
        guard newHeading.headingAccuracy >= 0 else { return }
        // Prefer the true-north heading (needs location); fall back to magnetic.
        let value = newHeading.trueHeading >= 0 ? newHeading.trueHeading : newHeading.magneticHeading
        if Thread.isMainThread {
            heading = value
        } else {
            DispatchQueue.main.async { self.heading = value }
        }
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        // Keep the current fallback; a transient failure should not clear a
        // location we already resolved.
    }
}
