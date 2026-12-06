import Foundation

/// Qibla bearing (degrees from true north, 0–360) and great-circle distance to
/// the Kaaba in kilometres. A direct port of the desktop canonical
/// (`server/src/qibla/qibla.controller.ts`) so the number matches to the digit.
struct Qibla: Equatable {
    let bearing: Double
    let distanceKm: Double

    static let makkahLat = 21.4225
    static let makkahLng = 39.8262

    static func from(latitude lat: Double, longitude lng: Double) -> Qibla {
        Qibla(
            bearing: bearing(lat, lng, makkahLat, makkahLng),
            distanceKm: haversine(lat, lng, makkahLat, makkahLng)
        )
    }

    private static func toRad(_ d: Double) -> Double { d * .pi / 180 }
    private static func toDeg(_ r: Double) -> Double { r * 180 / .pi }

    private static func bearing(_ lat1: Double, _ lng1: Double, _ lat2: Double, _ lng2: Double) -> Double {
        let phi1 = toRad(lat1)
        let phi2 = toRad(lat2)
        let dLng = toRad(lng2 - lng1)
        let y = sin(dLng) * cos(phi2)
        let x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLng)
        let br = toDeg(atan2(y, x))
        return (br + 360).truncatingRemainder(dividingBy: 360)
    }

    private static func haversine(_ lat1: Double, _ lng1: Double, _ lat2: Double, _ lng2: Double) -> Double {
        let r = 6371.0
        let dLat = toRad(lat2 - lat1)
        let dLng = toRad(lng2 - lng1)
        let a = pow(sin(dLat / 2), 2) + cos(toRad(lat1)) * cos(toRad(lat2)) * pow(sin(dLng / 2), 2)
        return 2 * r * asin(sqrt(a))
    }
}
