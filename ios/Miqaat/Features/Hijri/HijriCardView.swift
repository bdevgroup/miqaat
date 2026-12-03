import SwiftUI

/// Wall clock + Gregorian date + Hijri date, mirroring the desktop `HijriCard`.
/// The Hijri date is computed offline (Umm al-Qura).
struct HijriCardView: View {
    @ObservedObject var vm: PrayerTimesViewModel

    private func formatter(_ pattern: String) -> DateFormatter {
        let f = DateFormatter()
        f.dateFormat = pattern
        f.timeZone = vm.schedule.timeZone
        f.locale = Locale(identifier: "en_US_POSIX")
        return f
    }

    var body: some View {
        let hijri = vm.hijri
        return VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 6) {
                HStack(alignment: .firstTextBaseline, spacing: 0) {
                    Text(formatter("HH:mm").string(from: vm.now))
                        .font(.system(size: 36, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.ink)
                    Text(":" + formatter("ss").string(from: vm.now))
                        .font(.system(size: 18, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.muted)
                }
                Text(formatter("EEEE, d MMMM yyyy").string(from: vm.now))
                    .font(.subheadline)
                    .foregroundStyle(Theme.muted)
            }

            Divider().overlay(Theme.border)

            VStack(alignment: .leading, spacing: 2) {
                Text("\(hijri.day) \(hijri.monthEn)")
                    .font(.system(size: 22, weight: .semibold))
                    .foregroundStyle(Theme.ink)
                HStack(spacing: 6) {
                    Text("\(String(hijri.year)) AH")
                    Text("·")
                    Text(hijri.monthAr)
                        .fontWeight(.medium)
                }
                .font(.subheadline)
                .foregroundStyle(Theme.muted)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(18)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(Theme.border, lineWidth: 1)
        )
    }
}
