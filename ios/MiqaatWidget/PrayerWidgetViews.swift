import WidgetKit
import SwiftUI

/// Shared formatting + localisation helpers for the widget views.
enum WidgetFmt {
    /// Clock time in the location's own time zone, 24h, western digits — matching
    /// the app's prayer grid regardless of language.
    static func clock(_ date: Date, _ tz: TimeZone) -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = tz
        f.dateFormat = "HH:mm"
        return f.string(from: date)
    }

    /// Localised marker name, relabelling Friday Dhuhr to Jumu'ah like the app.
    static func name(_ prayer: Prayer, _ lang: AppLang, tz: TimeZone, on date: Date) -> String {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = tz
        if prayer == .dhuhr && cal.component(.weekday, from: date) == 6 {
            return Strings.t("prayer.jumuah", lang)
        }
        return Strings.t("prayer.\(prayer.rawValue)", lang)
    }
}

/// The small widget: the next marker, its time, and a live countdown.
struct NextPrayerSmall: View {
    let entry: PrayerEntry

    var body: some View {
        let lang = entry.lang
        let tz = entry.location.timeZone
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 4) {
                Image(systemName: "location.fill").font(.system(size: 9))
                Text(entry.location.name).font(.system(size: 11, weight: .medium)).lineLimit(1)
            }
            .foregroundStyle(Theme.muted)

            Spacer(minLength: 2)

            Text(Strings.t("ui.next", lang).uppercased())
                .font(.system(size: 9, weight: .semibold)).tracking(2)
                .foregroundStyle(Theme.primary)
            HStack(spacing: 6) {
                Image(systemName: entry.next.prayer.symbolName).font(.system(size: 14))
                Text(WidgetFmt.name(entry.next.prayer, lang, tz: tz, on: entry.next.date))
                    .font(.system(size: 20, weight: .semibold))
                    .minimumScaleFactor(0.7).lineLimit(1)
            }
            .foregroundStyle(Theme.ink)

            Text(WidgetFmt.clock(entry.next.date, tz))
                .font(.system(size: 15, weight: .medium, design: .monospaced))
                .foregroundStyle(Theme.ink.opacity(0.9))

            Spacer(minLength: 2)

            Text(entry.next.date, style: .timer)
                .font(.system(size: 13, weight: .medium, design: .monospaced))
                .foregroundStyle(Theme.primary)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .environment(\.layoutDirection, lang.isRTL ? .rightToLeft : .leftToRight)
        .environment(\.locale, Locale(identifier: lang.rawValue))
        .widgetBackground(Theme.background)
    }
}

/// The medium widget: the next-prayer hero on the leading side, the day's six
/// markers on the trailing side with the next one highlighted.
struct NextPrayerMedium: View {
    let entry: PrayerEntry

    var body: some View {
        let lang = entry.lang
        let tz = entry.location.timeZone
        HStack(spacing: 14) {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 4) {
                    Image(systemName: "location.fill").font(.system(size: 9))
                    Text(entry.location.name).font(.system(size: 11, weight: .medium)).lineLimit(1)
                }
                .foregroundStyle(Theme.muted)

                Spacer(minLength: 0)

                Text(Strings.t("ui.next", lang).uppercased())
                    .font(.system(size: 9, weight: .semibold)).tracking(2)
                    .foregroundStyle(Theme.primary)
                HStack(spacing: 6) {
                    Image(systemName: entry.next.prayer.symbolName).font(.system(size: 15))
                    Text(WidgetFmt.name(entry.next.prayer, lang, tz: tz, on: entry.next.date))
                        .font(.system(size: 22, weight: .semibold))
                        .minimumScaleFactor(0.7).lineLimit(1)
                }
                .foregroundStyle(Theme.ink)
                Text(entry.next.date, style: .timer)
                    .font(.system(size: 14, weight: .medium, design: .monospaced))
                    .foregroundStyle(Theme.primary).lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            VStack(spacing: 5) {
                ForEach(entry.today) { t in
                    let isNext = t.id == entry.next.id
                    HStack {
                        Image(systemName: t.prayer.symbolName).font(.system(size: 10))
                            .frame(width: 14)
                        Text(WidgetFmt.name(t.prayer, lang, tz: tz, on: t.date))
                            .font(.system(size: 12, weight: isNext ? .semibold : .regular))
                            .lineLimit(1)
                        Spacer(minLength: 6)
                        Text(WidgetFmt.clock(t.date, tz))
                            .font(.system(size: 12, weight: .medium, design: .monospaced))
                    }
                    .foregroundStyle(isNext ? Theme.primary : Theme.ink.opacity(0.85))
                }
            }
            .frame(width: 150)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .environment(\.layoutDirection, lang.isRTL ? .rightToLeft : .leftToRight)
        .environment(\.locale, Locale(identifier: lang.rawValue))
        .widgetBackground(Theme.background)
    }
}

extension View {
    /// Fill the widget with the brand surface, using `containerBackground` on
    /// iOS 17+ (required there) and a plain background on iOS 16.
    @ViewBuilder
    func widgetBackground(_ color: Color) -> some View {
        if #available(iOS 17.0, *) {
            self.padding(14).containerBackground(color, for: .widget)
        } else {
            self.padding(14).background(color)
        }
    }
}
