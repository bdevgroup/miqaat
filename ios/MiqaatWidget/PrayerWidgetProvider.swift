import WidgetKit
import SwiftUI

/// One timeline entry: the location, the day's six markers (for the grid), and
/// the next upcoming marker relative to this entry's instant.
struct PrayerEntry: TimelineEntry {
    let date: Date
    let location: Location
    let next: PrayerTime
    let today: [PrayerTime]
    let lang: AppLang
}

/// Builds the widget timeline from the App Group snapshot the app publishes,
/// computing prayer times with the same `AdhanPrayerTimeService` as the app so
/// the two always agree. The timeline has one entry per upcoming marker over the
/// next day, so "next prayer" advances on its own; WidgetKit refetches at the end.
enum PrayerWidgetEngine {
    private static let service = AdhanPrayerTimeService()

    static func entries(for snapshot: WidgetSnapshot, now: Date = Date()) -> [PrayerEntry] {
        let loc = snapshot.location
        let settings = snapshot.settings
        let lang = AppLang(rawValue: snapshot.lang) ?? .en

        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = loc.timeZone

        // All markers for today and the next two days, in order.
        var markers: [PrayerTime] = []
        for delta in 0...2 {
            if let day = cal.date(byAdding: .day, value: delta, to: now) {
                markers += service.schedule(for: day, at: loc, settings: settings).times
            }
        }
        markers.sort { $0.date < $1.date }

        // Near the poles a day can yield no times; keep the widget alive.
        guard let anyNext = markers.first(where: { $0.date > now }) ?? markers.last else {
            let fallback = PrayerTime(prayer: .fajr, date: now.addingTimeInterval(3600))
            return [PrayerEntry(date: now, location: loc, next: fallback, today: [], lang: lang)]
        }

        // One entry now, then one at each future marker over the next 24h.
        let horizon = now.addingTimeInterval(24 * 3600)
        var boundaries: [Date] = [now]
        boundaries += markers.map(\.date).filter { $0 > now && $0 <= horizon }

        return boundaries.map { b in
            let next = markers.first { $0.date > b } ?? anyNext
            let today = service.schedule(for: b, at: loc, settings: settings).times
            return PrayerEntry(date: b, location: loc, next: next, today: today, lang: lang)
        }
    }
}

struct PrayerProvider: TimelineProvider {
    func placeholder(in context: Context) -> PrayerEntry {
        PrayerWidgetEngine.entries(for: .fallback).first!
    }

    func getSnapshot(in context: Context, completion: @escaping (PrayerEntry) -> Void) {
        let snapshot = WidgetBridge.load() ?? .fallback
        completion(PrayerWidgetEngine.entries(for: snapshot).first!)
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PrayerEntry>) -> Void) {
        let snapshot = WidgetBridge.load() ?? .fallback
        let entries = PrayerWidgetEngine.entries(for: snapshot)
        completion(Timeline(entries: entries, policy: .atEnd))
    }
}
