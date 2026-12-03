import SwiftUI

/// The day's six markers as a grid of cards, mirroring the desktop `PrayerGrid`
/// / `PrayerCard`: an icon, a label and the time, with next / current / passed
/// visual states. Friday relabels Dhuhr to Jumu'ah.
struct PrayerGridView: View {
    @ObservedObject var vm: PrayerTimesViewModel

    private let columns = [GridItem(.flexible(), spacing: 10),
                           GridItem(.flexible(), spacing: 10),
                           GridItem(.flexible(), spacing: 10)]

    var body: some View {
        LazyVGrid(columns: columns, spacing: 10) {
            ForEach(vm.schedule.times) { time in
                PrayerCell(
                    time: time,
                    state: vm.state(for: time),
                    isJumuah: isJumuah(time),
                    timeZone: vm.schedule.timeZone
                )
            }
        }
    }

    private func isJumuah(_ time: PrayerTime) -> Bool {
        guard time.prayer == .dhuhr else { return false }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = vm.schedule.timeZone
        return cal.component(.weekday, from: time.date) == 6 // Friday
    }
}

private struct PrayerCell: View {
    @EnvironmentObject private var i18n: I18n
    let time: PrayerTime
    let state: MarkerState
    let isJumuah: Bool
    let timeZone: TimeZone

    private var timeFormatter: DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "HH:mm"
        f.timeZone = timeZone
        return f
    }

    private var isNext: Bool { state == .next }

    private var label: String {
        isJumuah ? i18n.t("prayer.jumuah") : i18n.t("prayer.\(time.prayer.rawValue)")
    }

    private var opacity: Double {
        switch state {
        case .passed: return 0.4
        case .current: return 0.65
        default: return 1
        }
    }

    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: time.prayer.symbolName)
                .font(.system(size: 20))
                .foregroundStyle(isNext ? Theme.primary : Theme.muted)
            Text(label.uppercased())
                .font(.caption2.weight(.medium))
                .tracking(1)
                .foregroundStyle(isJumuah ? Theme.primary : Theme.muted)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Text(timeFormatter.string(from: time.date))
                .font(.system(size: 19, weight: .medium, design: .monospaced))
                .foregroundStyle(isNext ? Theme.primary : Theme.ink)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 16)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .stroke(isNext ? Theme.primary.opacity(0.6) : Theme.border,
                        lineWidth: isNext ? 1.5 : 1)
        )
        .overlay(alignment: .top) { badge }
        .opacity(opacity)
    }

    @ViewBuilder private var badge: some View {
        if isNext {
            Text(i18n.t("ui.next").uppercased())
                .font(.system(size: 9, weight: .bold))
                .tracking(1)
                .foregroundStyle(Theme.background)
                .padding(.horizontal, 7)
                .padding(.vertical, 2)
                .background(Theme.primary, in: Capsule())
                .offset(y: -8)
        } else if state == .current {
            Text(i18n.t("ui.passed").uppercased())
                .font(.system(size: 8, weight: .medium))
                .tracking(1)
                .foregroundStyle(Theme.muted)
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .background(Theme.background, in: Capsule())
                .overlay(Capsule().stroke(Theme.border, lineWidth: 1))
                .offset(y: -7)
        }
    }
}

#Preview {
    ZStack {
        Theme.background.ignoresSafeArea()
        PrayerGridView(vm: .preview).padding()
    }
    .environmentObject(I18n())
    .preferredColorScheme(.dark)
}
