import SwiftUI
import MapKit

/// The Qibla map tab: a full-screen map with a "You" and a "Makkah" marker and
/// a great-circle (geodesic) line between them — the true direction to pray.
/// Mirrors the desktop `QiblaMap`, with the brand's amber line on a dark map.
/// The bearing and distance are the same figures as the home Qibla card.
struct QiblaMapView: View {
    @ObservedObject var vm: PrayerTimesViewModel

    var body: some View {
        let qibla = vm.qibla
        ZStack(alignment: .bottom) {
            QiblaMapKitView(
                user: CLLocationCoordinate2D(latitude: vm.location.latitude,
                                             longitude: vm.location.longitude)
            )
            .ignoresSafeArea()

            readout(qibla: qibla)
                .padding(16)
        }
        .overlay(alignment: .top) { header }
    }

    private var header: some View {
        HStack(spacing: 6) {
            Image(systemName: "safari.fill").font(.system(size: 13))
            Text("QIBLA").font(.caption.weight(.semibold)).tracking(3)
            Spacer()
            Text(vm.location.name).font(.subheadline.weight(.medium))
        }
        .foregroundStyle(Theme.ink)
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(.ultraThinMaterial)
        .overlay(Rectangle().frame(height: 1).foregroundStyle(Theme.border), alignment: .bottom)
    }

    private func readout(qibla: Qibla) -> some View {
        HStack(spacing: 16) {
            metric(String(format: "%.1f°", qibla.bearing), "FROM NORTH")
            Divider().frame(height: 34).overlay(Theme.border)
            metric("\(Int(qibla.distanceKm.rounded())) km", "TO MAKKAH")
            Spacer()
            VStack(alignment: .trailing, spacing: 2) {
                Text("Great-circle direction").font(.caption).foregroundStyle(Theme.ink)
                Text("to the Kaaba").font(.caption).foregroundStyle(Theme.muted)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity)
        .background(Theme.card.opacity(0.92), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Theme.border, lineWidth: 1))
    }

    private func metric(_ value: String, _ label: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value)
                .font(.system(size: 20, weight: .medium, design: .monospaced))
                .foregroundStyle(Theme.ink)
            Text(label).font(.system(size: 9, weight: .semibold)).tracking(1.5)
                .foregroundStyle(Theme.muted)
        }
    }
}

/// UIKit-backed map: SwiftUI's iOS 16 `Map` can't draw overlays, so wrap
/// `MKMapView` to render the geodesic Qibla line plus the two markers.
private struct QiblaMapKitView: UIViewRepresentable {
    let user: CLLocationCoordinate2D

    private static let makkah = CLLocationCoordinate2D(latitude: Qibla.makkahLat,
                                                       longitude: Qibla.makkahLng)
    /// Brand amber, matching `Theme.primary` (HSL 33, 51%, 62%).
    private static let line = UIColor(red: 0.831, green: 0.659, blue: 0.420, alpha: 1)

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView()
        map.delegate = context.coordinator
        map.overrideUserInterfaceStyle = .dark
        map.pointOfInterestFilter = .excludingAll
        map.showsCompass = false
        configure(map)
        return map
    }

    func updateUIView(_ map: MKMapView, context: Context) {
        let current = map.overlays.isEmpty ? nil : context.coordinator.lastUser
        if current == nil || current!.latitude != user.latitude || current!.longitude != user.longitude {
            configure(map)
        }
    }

    private func configure(_ map: MKMapView) {
        if let coord = map.delegate as? Coordinator { coord.lastUser = user }
        map.removeOverlays(map.overlays)
        map.removeAnnotations(map.annotations)

        let you = MKPointAnnotation()
        you.coordinate = user
        you.title = "You"
        let kaaba = MKPointAnnotation()
        kaaba.coordinate = Self.makkah
        kaaba.title = "Makkah"
        map.addAnnotations([you, kaaba])

        let line = MKGeodesicPolyline(coordinates: [user, Self.makkah], count: 2)
        map.addOverlay(line)
        map.setVisibleMapRect(
            line.boundingMapRect,
            edgePadding: UIEdgeInsets(top: 90, left: 48, bottom: 150, right: 48),
            animated: false
        )
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    final class Coordinator: NSObject, MKMapViewDelegate {
        var lastUser: CLLocationCoordinate2D?

        func mapView(_ mapView: MKMapView, rendererFor overlay: MKOverlay) -> MKOverlayRenderer {
            guard let polyline = overlay as? MKPolyline else { return MKOverlayRenderer(overlay: overlay) }
            let r = MKPolylineRenderer(polyline: polyline)
            r.strokeColor = QiblaMapKitView.line
            r.lineWidth = 3
            r.lineDashPattern = [6, 5]
            return r
        }

        func mapView(_ mapView: MKMapView, viewFor annotation: MKAnnotation) -> MKAnnotationView? {
            guard annotation is MKPointAnnotation else { return nil }
            let id = "pin"
            let view = (mapView.dequeueReusableAnnotationView(withIdentifier: id) as? MKMarkerAnnotationView)
                ?? MKMarkerAnnotationView(annotation: annotation, reuseIdentifier: id)
            view.annotation = annotation
            if annotation.title == "Makkah" {
                view.markerTintColor = QiblaMapKitView.line
                view.glyphImage = UIImage(systemName: "cube.fill")
            } else {
                view.markerTintColor = .systemTeal
                view.glyphImage = UIImage(systemName: "location.fill")
            }
            return view
        }
    }
}
