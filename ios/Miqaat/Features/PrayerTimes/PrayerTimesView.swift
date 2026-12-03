import SwiftUI

/// Today's prayer schedule with a live next-prayer highlight and countdown.
struct PrayerTimesView: View {
    @StateObject private var model: PrayerTimesViewModel

    @MainActor
    init() {
        _model = StateObject(wrappedValue: PrayerTimesViewModel())
    }

    /// Inject a view model (previews/tests).
    init(model: PrayerTimesViewModel) {
        _model = StateObject(wrappedValue: model)
    }

    private var timeFormatter: DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "HH:mm"
        f.timeZone = model.schedule.timeZone
        return f
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            header

            VStack(spacing: 0) {
                ForEach(model.schedule.times) { time in
                    row(for: time)
                    if time.id != model.schedule.times.last?.id {
                        Divider().overlay(Theme.line)
                    }
                }
            }
            .background(Theme.panel)
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(model.location.name)
                .font(.title2.weight(.semibold))
                .foregroundStyle(Theme.ink)
            if let next = model.next {
                Text("\(next.prayer.displayName) in \(model.countdown)")
                    .font(.subheadline)
                    .foregroundStyle(Theme.goldSoft)
                    .monospacedDigit()
            }
            if model.locationState == .denied {
                Text("Location off — showing Mecca. Enable it in Settings for local times.")
                    .font(.caption)
                    .foregroundStyle(Theme.muted)
            }
        }
    }

    private func row(for time: PrayerTime) -> some View {
        let isNext = time.id == model.next?.id
        return HStack {
            Text(time.prayer.displayName)
                .foregroundStyle(isNext ? Theme.gold : Theme.ink)
                .fontWeight(isNext ? .semibold : .regular)
            Spacer()
            Text(timeFormatter.string(from: time.date))
                .foregroundStyle(isNext ? Theme.gold : Theme.muted)
                .monospacedDigit()
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 14)
        .background(isNext ? Theme.gold.opacity(0.08) : .clear)
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); PrayerTimesView(model: .preview).padding() }
        .preferredColorScheme(.dark)
}
