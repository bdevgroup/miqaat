import SwiftUI

/// Qibla direction card: a compass rose with a needle to the Kaaba, plus the
/// bearing and great-circle distance. Mirrors the desktop `QiblaCard` (arrow
/// tab). When a live compass heading is available the rose rotates so the
/// needle points the real-world way; otherwise it is shown north-up.
struct QiblaCardView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n

    var body: some View {
        let qibla = vm.qibla
        return VStack(spacing: 14) {
            HStack(spacing: 6) {
                Image(systemName: "safari")
                    .font(.system(size: 12))
                Text(i18n.t("qibla.title").uppercased())
                    .font(.caption2.weight(.medium))
                    .tracking(3)
                Spacer()
                if vm.heading != nil {
                    Text(i18n.t("qibla.live").uppercased())
                        .font(.system(size: 9, weight: .semibold))
                        .tracking(2)
                        .foregroundStyle(Theme.primary)
                }
            }
            .foregroundStyle(Theme.muted)

            CompassRose(bearing: qibla.bearing, heading: vm.heading)
                .frame(width: 180, height: 180)

            VStack(spacing: 2) {
                Text(String(format: "%.1f°", qibla.bearing))
                    .font(.system(size: 26, weight: .medium, design: .monospaced))
                    .foregroundStyle(Theme.ink)
                Text("\(Int(qibla.distanceKm.rounded())) km \(i18n.t("qibla.to_makkah"))")
                    .font(.caption)
                    .foregroundStyle(Theme.muted)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(18)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(Theme.border, lineWidth: 1)
        )
    }
}

/// A compass rose with cardinal ticks and an amber needle pointing at the
/// Qibla. The whole dial rotates by `-heading` so north tracks the device;
/// the needle sits at `bearing` within the dial. Reused by the home daily-tabs
/// Qibla tab.
struct CompassRose: View {
    let bearing: Double
    let heading: Double?

    var body: some View {
        ZStack {
            Circle().stroke(Theme.border, lineWidth: 1)
            Circle().stroke(Theme.border.opacity(0.6), lineWidth: 0.8).padding(10)

            // Cardinal ticks + letters, rotating with the dial.
            ZStack {
                ForEach(0..<72, id: \.self) { i in
                    let major = i % 9 == 0
                    Capsule()
                        .fill(Theme.muted.opacity(major ? 0.9 : 0.35))
                        .frame(width: major ? 2 : 1, height: major ? 10 : 5)
                        .offset(y: -82)
                        .rotationEffect(.degrees(Double(i) * 5))
                }
                ForEach(Array(["N", "E", "S", "W"].enumerated()), id: \.offset) { idx, letter in
                    Text(letter)
                        .font(.system(size: 12, weight: letter == "N" ? .bold : .regular))
                        .foregroundStyle(letter == "N" ? Theme.ink : Theme.muted)
                        .rotationEffect(.degrees(-Double(idx) * 90)) // keep glyph upright…
                        .offset(y: -64)
                        .rotationEffect(.degrees(Double(idx) * 90))  // …while placed on the ring
                }
            }
            .rotationEffect(.degrees(-(heading ?? 0)))

            // Needle to the Qibla (rotates with the dial via the bearing).
            Needle()
                .rotationEffect(.degrees(bearing - (heading ?? 0)))

            Circle().fill(Theme.primary).frame(width: 8, height: 8)
        }
        .animation(.easeOut(duration: 0.2), value: heading)
    }
}

private struct Needle: View {
    var body: some View {
        VStack(spacing: 0) {
            // Pointer toward the Qibla (amber).
            Triangle()
                .fill(Theme.primary)
                .frame(width: 16, height: 54)
            // Tail (muted).
            Triangle()
                .fill(Theme.muted.opacity(0.5))
                .frame(width: 16, height: 54)
                .rotationEffect(.degrees(180))
        }
    }
}

private struct Triangle: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.midX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}
