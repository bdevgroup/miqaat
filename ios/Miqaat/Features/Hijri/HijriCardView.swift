import SwiftUI

/// Wall clock + Gregorian date + Hijri date, mirroring the desktop `HijriCard`.
/// The Hijri date is computed offline (Umm al-Qura).
struct HijriCardView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n

    /// Clock digits: fixed POSIX formatting so HH:mm:ss stays stable.
    private func clock(_ pattern: String) -> DateFormatter {
        let f = DateFormatter()
        f.dateFormat = pattern
        f.timeZone = vm.schedule.timeZone
        f.locale = Locale(identifier: "en_US_POSIX")
        return f
    }

    /// Gregorian date: localised weekday + month names for the chosen language.
    private var dateFormatter: DateFormatter {
        let f = DateFormatter()
        f.timeZone = vm.schedule.timeZone
        f.locale = i18n.locale
        f.setLocalizedDateFormatFromTemplate("EEEEdMMMMyyyy")
        return f
    }

    var body: some View {
        let hijri = vm.hijri
        // One compact row: clock + Gregorian date on the lead, the Hijri date
        // trailing — half the height of the old stacked card so the Qibla tab
        // below stays in view without a long scroll.
        return HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                HStack(alignment: .firstTextBaseline, spacing: 0) {
                    Text(clock("HH:mm").string(from: vm.now))
                        .font(.system(size: 28, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.ink)
                    Text(":" + clock("ss").string(from: vm.now))
                        .font(.system(size: 14, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.muted)
                }
                Text(dateFormatter.string(from: vm.now))
                    .font(.caption)
                    .foregroundStyle(Theme.muted)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }

            Spacer(minLength: 8)

            VStack(alignment: .trailing, spacing: 1) {
                Text("\(hijri.day) \(i18n.lang.isRTL ? hijri.monthAr : hijri.monthEn)")
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(Theme.ink)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                Text("\(String(hijri.year)) \(i18n.t("hijri.ah"))")
                    .font(.caption)
                    .foregroundStyle(Theme.muted)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 18)
        .padding(.vertical, 14)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(Theme.border, lineWidth: 1)
        )
    }
}
