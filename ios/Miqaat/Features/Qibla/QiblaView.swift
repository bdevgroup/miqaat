import SwiftUI
import ARKit
import AVFoundation
import CoreLocation
import UIKit

/// The Qibla tab. An AR-first experience — point the phone and a 3D Kaaba marker
/// sits in the real direction of the Qibla, with a rotating guide arrow and a
/// haptic lock-in when you face it — with the flat map always reachable as a
/// fallback (and the only mode when the camera is denied or ARKit is absent, so
/// the tab is never dead).
struct QiblaView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n

    private enum Mode { case ar, map }
    @State private var mode: Mode = .ar
    @State private var camStatus = AVCaptureDevice.authorizationStatus(for: .video)

    /// AR is possible only where world tracking runs and a true heading exists
    /// (never in the Simulator).
    private var arSupported: Bool {
        ARWorldTrackingConfiguration.isSupported && CLLocationManager.headingAvailable()
    }
    private var cameraBlocked: Bool {
        camStatus == .denied || camStatus == .restricted
    }

    var body: some View {
        Group {
            if mode == .ar && arSupported && camStatus == .authorized {
                QiblaARScreen(vm: vm, onShowMap: { withAnimation { mode = .map } })
            } else if mode == .ar && arSupported && camStatus == .notDetermined {
                CameraPermissionView(onAllow: requestCamera,
                                     onUseMap: { withAnimation { mode = .map } })
            } else {
                mapFallback
            }
        }
        .onAppear { camStatus = AVCaptureDevice.authorizationStatus(for: .video) }
    }

    /// The map, with a floating control to switch to AR (or, when the camera is
    /// off, a short note explaining why AR is unavailable).
    private var mapFallback: some View {
        ZStack(alignment: .top) {
            QiblaMapView(vm: vm)

            if mode == .ar && cameraBlocked {
                deniedBanner
            } else if arSupported && !cameraBlocked {
                Button(action: enterAR) {
                    Label(i18n.t("qibla.show_ar"), systemImage: "camera.viewfinder")
                        .font(.footnote.weight(.semibold))
                        .padding(.horizontal, 14).padding(.vertical, 8)
                        .background(.ultraThinMaterial, in: Capsule())
                        .overlay(Capsule().stroke(Theme.border, lineWidth: 1))
                        .foregroundStyle(Theme.ink)
                }
                .buttonStyle(.plain)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .padding(.trailing, 16)
                .padding(.top, 60)
            }
        }
    }

    private var deniedBanner: some View {
        HStack(spacing: 10) {
            Image(systemName: "video.slash").font(.footnote)
            Text(i18n.t("qibla.ar.denied")).font(.caption)
            Spacer(minLength: 8)
            Button(i18n.t("qibla.ar.settings")) { openSettings() }
                .font(.caption.weight(.semibold))
                .foregroundStyle(Theme.primary)
        }
        .foregroundStyle(Theme.ink)
        .padding(.horizontal, 14).padding(.vertical, 10)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(Theme.border, lineWidth: 1))
        .padding(.horizontal, 16)
        .padding(.top, 56)
    }

    private func enterAR() {
        switch camStatus {
        case .authorized: withAnimation { mode = .ar }
        case .notDetermined: requestCamera()
        default: openSettings()
        }
    }

    private func requestCamera() {
        AVCaptureDevice.requestAccess(for: .video) { granted in
            DispatchQueue.main.async {
                camStatus = AVCaptureDevice.authorizationStatus(for: .video)
                withAnimation { mode = granted ? .ar : .map }
            }
        }
    }

    private func openSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }
}

// MARK: - Camera permission prompt

/// Shown the first time the AR tab is opened: explains why the camera is needed
/// before the system prompt, and offers the map as an alternative.
private struct CameraPermissionView: View {
    @EnvironmentObject private var i18n: I18n
    let onAllow: () -> Void
    let onUseMap: () -> Void

    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()
            VStack(spacing: 20) {
                ZStack {
                    Circle().fill(Theme.primary.opacity(0.14)).frame(width: 96, height: 96)
                    Image(systemName: "camera.viewfinder")
                        .font(.system(size: 40, weight: .light))
                        .foregroundStyle(Theme.primary)
                }
                Text(i18n.t("qibla.ar.camera_prompt"))
                    .font(.callout)
                    .multilineTextAlignment(.center)
                    .foregroundStyle(Theme.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.horizontal, 8)

                VStack(spacing: 10) {
                    Button(action: onAllow) {
                        Text(i18n.t("qibla.ar.allow_camera"))
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 13)
                            .background(Theme.primary, in: Capsule())
                            .foregroundStyle(Color.black.opacity(0.85))
                    }
                    Button(action: onUseMap) {
                        Text(i18n.t("qibla.ar.use_map"))
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(Theme.muted)
                    }
                }
            }
            .padding(28)
            .frame(maxWidth: 360)
        }
    }
}

// MARK: - AR screen (camera + 3D marker + HUD)

/// The live AR view: the camera scene plus a heads-up guide (rotating arrow,
/// degrees to turn, and a lock-in state) and a compact bearing/distance readout.
private struct QiblaARScreen: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n
    let onShowMap: () -> Void

    @StateObject private var controller = QiblaARController()

    var body: some View {
        let qibla = vm.qibla
        ZStack {
            ARSceneContainer(controller: controller)
                .ignoresSafeArea()

            // Dim gradient top & bottom so the HUD text stays legible on any scene.
            VStack {
                LinearGradient(colors: [.black.opacity(0.45), .clear], startPoint: .top, endPoint: .bottom)
                    .frame(height: 160)
                Spacer()
                LinearGradient(colors: [.clear, .black.opacity(0.5)], startPoint: .top, endPoint: .bottom)
                    .frame(height: 220)
            }
            .ignoresSafeArea()
            .allowsHitTesting(false)

            VStack(spacing: 0) {
                header
                Spacer()
                guide
                Spacer()
                readout(qibla: qibla)
                    .padding(16)
            }
        }
        .onAppear { controller.bearing = qibla.bearing; controller.resume() }
        .onDisappear { controller.pause() }
        .onChange(of: qibla.bearing) { controller.bearing = $0 }
    }

    private var header: some View {
        HStack(spacing: 6) {
            Image(systemName: "safari.fill").font(.system(size: 13))
            Text(i18n.t("qibla.title").uppercased()).font(.caption.weight(.semibold)).tracking(3)
            Spacer()
            Text(vm.location.name).font(.subheadline.weight(.medium))
            Button(action: onShowMap) {
                Label(i18n.t("qibla.show_map"), systemImage: "map")
                    .labelStyle(.iconOnly)
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(Theme.ink)
                    .padding(.leading, 10)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(i18n.t("qibla.show_map"))
        }
        .foregroundStyle(.white)
        .padding(.horizontal, 16)
        .padding(.top, 8)
        .padding(.bottom, 10)
    }

    /// The center guide: a reticle with a rotating arrow pointing toward the
    /// Qibla, the signed degrees to turn, and the lock-in / calibrating state.
    @ViewBuilder private var guide: some View {
        let aligned = controller.isAligned
        let offset = controller.offsetDegrees
        let magnitude = Int(abs(offset).rounded())

        VStack(spacing: 16) {
            ZStack {
                Circle()
                    .stroke(aligned ? Theme.primary : Color.white.opacity(0.65),
                            style: StrokeStyle(lineWidth: 2, dash: aligned ? [] : [5, 6]))
                    .frame(width: 128, height: 128)

                if aligned {
                    Image(systemName: "checkmark")
                        .font(.system(size: 44, weight: .bold))
                        .foregroundStyle(Theme.primary)
                } else {
                    // Up-arrow rotated to where the user should turn; layout-direction
                    // independent (positive offset = Qibla to the right = clockwise).
                    Image(systemName: "location.north.fill")
                        .font(.system(size: 46, weight: .semibold))
                        .foregroundStyle(.white)
                        .rotationEffect(.degrees(offset))
                        .animation(.easeOut(duration: 0.15), value: offset)
                }
            }
            .background(Circle().fill(.black.opacity(0.18)).frame(width: 150, height: 150))

            Text(statusText(aligned: aligned, magnitude: magnitude))
                .font(.headline.weight(.semibold))
                .foregroundStyle(aligned ? Theme.primary : .white)
                .padding(.horizontal, 16).padding(.vertical, 8)
                .background(.black.opacity(0.28), in: Capsule())
        }
    }

    private func statusText(aligned: Bool, magnitude: Int) -> String {
        if !controller.isReady { return i18n.t("qibla.ar.calibrating") }
        if aligned { return i18n.t("qibla.ar.aligned") }
        let dir = controller.offsetDegrees >= 0 ? i18n.t("qibla.ar.turn_right") : i18n.t("qibla.ar.turn_left")
        return "\(dir) \(magnitude)°"
    }

    private func readout(qibla: Qibla) -> some View {
        HStack(spacing: 16) {
            metric(String(format: "%.1f°", qibla.bearing), i18n.t("qibla.from_north").uppercased())
            Divider().frame(height: 34).overlay(Theme.border)
            metric("\(Int(qibla.distanceKm.rounded())) km", i18n.t("qibla.to_makkah").uppercased())
            Spacer()
            VStack(alignment: .trailing, spacing: 2) {
                Text(i18n.t("qibla.great_circle")).font(.caption).foregroundStyle(Theme.ink)
                Text(i18n.t("qibla.to_kaaba")).font(.caption).foregroundStyle(Theme.muted)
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
