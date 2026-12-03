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
        return VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 6) {
                HStack(alignment: .firstTextBaseline, spacing: 0) {
                    Text(clock("HH:mm").string(from: vm.now))
                        .font(.system(size: 36, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.ink)
                    Text(":" + clock("ss").string(from: vm.now))
                        .font(.system(size: 18, weight: .medium, design: .monospaced))
                        .foregroundStyle(Theme.muted)
                }
                Text(dateFormatter.string(from: vm.now))
                    .font(.subheadline)
                    .foregroundStyle(Theme.muted)
            }

            Divider().overlay(Theme.border)

            VStack(alignment: .leading, spacing: 2) {
                Text("\(hijri.day) \(i18n.lang.isRTL ? hijri.monthAr : hijri.monthEn)")
                    .font(.system(size: 22, weight: .semibold))
                    .foregroundStyle(Theme.ink)
                HStack(spacing: 6) {
                    Text("\(String(hijri.year)) \(i18n.t("hijri.ah"))")
                    Text("·")
                    Text(i18n.lang.isRTL ? hijri.monthEn : hijri.monthAr)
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
