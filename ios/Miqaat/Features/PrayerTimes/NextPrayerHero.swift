import SwiftUI

/// The hero banner: a time-of-day tinted surface with the "next prayer in
/// HH:MM:SS at HH:mm" phrase and the ambient sundial, mirroring the desktop
/// `NextPrayerBanner` with `hero_ambient` on.
struct NextPrayerHero: View {
    @ObservedObject var vm: PrayerTimesViewModel

    private var timeFormatter: DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "HH:mm"
        f.timeZone = vm.schedule.timeZone
        return f
    }

    var body: some View {
        let phase = vm.phase
        return ZStack(alignment: .topTrailing) {
            // Sundial watermark.
            SunArcView(t: phase.t, stroke: phase.text, sun: phase.sun)
                .frame(width: 160, height: 96)
                .opacity(0.3)
                .padding(.trailing, 4)
                .padding(.top, 8)

            VStack(alignment: .leading, spacing: 14) {
                HStack(spacing: 10) {
                    Text("NEXT")
                        .font(.caption.weight(.semibold))
                        .tracking(3)
                        .foregroundStyle(phase.text.opacity(0.8))
                    if let next = vm.next {
                        Text(next.prayer.displayName)
                            .font(.caption.weight(.medium))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 3)
                            .background(phase.text.opacity(0.15), in: Capsule())
                            .foregroundStyle(phase.text)
                    }
                    Spacer(minLength: 0)
                    Text(phase.label.uppercased())
                        .font(.system(size: 10, weight: .medium))
                        .tracking(3)
                        .foregroundStyle(phase.text.opacity(0.65))
                        .padding(.trailing, 60)
                }

                VStack(alignment: .leading, spacing: 6) {
                    HStack(alignment: .firstTextBaseline, spacing: 8) {
                        Text("IN")
                            .font(.caption2.weight(.semibold))
                            .tracking(3)
                            .foregroundStyle(phase.text.opacity(0.65))
                        Text(vm.countdown)
                            .font(.system(size: 48, weight: .semibold, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(phase.text)
                            .lineLimit(1)
                            .minimumScaleFactor(0.6)
                    }
                    if let next = vm.next {
                        HStack(alignment: .firstTextBaseline, spacing: 8) {
                            Text("AT")
                                .font(.caption2.weight(.semibold))
                                .tracking(3)
                                .foregroundStyle(phase.text.opacity(0.65))
                            Text(timeFormatter.string(from: next.date))
                                .font(.system(size: 26, weight: .medium, design: .monospaced))
                                .foregroundStyle(phase.text.opacity(0.9))
                        }
                    }
                }
            }
            .padding(24)
        }
        .background(
            ZStack {
                Theme.card
                RadialGradient(
                    colors: [phase.inner, phase.outer],
                    center: UnitPoint(x: 0.78, y: 0.3),
                    startRadius: 0,
                    endRadius: 420
                )
            }
        )
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(Theme.border, lineWidth: 1)
        )
        .animation(.easeInOut(duration: 0.8), value: phase.id)
    }
}
