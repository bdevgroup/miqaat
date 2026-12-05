import Foundation
import UserNotifications

/// Schedules local notifications for prayer times so they fire even when the app
/// is closed (unlike the desktop's in-process observer). It books a rolling
/// window of the five daily prayers plus the Thursday Al-Kahf reminder and the
/// two Friday Jumu'ah reminders, with the same wording as the desktop
/// (`useNotifications` / `useJumuahNotifications`).
struct NotificationScheduler {
    private let center = UNUserNotificationCenter.current()

    /// How many days ahead to pre-schedule. iOS keeps at most 64 pending
    /// requests; five days of markers stays well under that.
    private let days = 5

    func authorizationStatus() async -> UNAuthorizationStatus {
        await center.notificationSettings().authorizationStatus
    }

    /// Ask for permission. Returns whether alerts are now allowed.
    @discardableResult
    func requestAuthorization() async -> Bool {
        (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
    }

    func cancelAll() {
        center.removeAllPendingNotificationRequests()
    }

    /// Clear and re-book the rolling window for a location. No-op unless alerts
    /// are authorized. `reciter` picks the athan call played for prayer alerts
    /// when the app is closed; `none` (or a missing clip) uses the default sound.
    func reschedule(
        location: Location,
        service: PrayerTimeComputing,
        settings: CalculationSettings,
        reciter: String = ReciterCatalog.noneID,
        customNotifSound: String? = nil
    ) async {
        let status = await authorizationStatus()
        guard status == .authorized || status == .provisional else { return }

        center.removeAllPendingNotificationRequests()

        // Localise titles/bodies in the user's chosen language. Resolved now, at
        // scheduling time, so notifications that fire with the app closed match
        // the language the app was last set to (re-booked on a language change).
        let lang = AppLang.current

        // The custom athan sound for prayer alerts (the reminders keep .default).
        // `customNotifSound` is a Library/Sounds filename for a user-uploaded
        // reciter (resolved by the caller); otherwise fall back to the bundled
        // clip for the selected reciter, then the default sound.
        let athanSound: UNNotificationSound
        if let customNotifSound {
            athanSound = UNNotificationSound(named: UNNotificationSoundName(customNotifSound))
        } else {
            athanSound = ReciterCatalog.notificationSoundFile(reciter)
                .map { UNNotificationSound(named: UNNotificationSoundName($0)) } ?? .default
        }

        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = location.timeZone
        let now = Date()

        // (fireDate, request) so we can keep the soonest within the 64 cap.
        var pending: [(Date, UNNotificationRequest)] = []

        for offset in 0..<days {
            guard let day = cal.date(byAdding: .day, value: offset, to: now) else { continue }
            let schedule = service.schedule(for: day, at: location, settings: settings)
            let dayKey = Self.dayKey(day, cal: cal)

            for t in schedule.times where t.prayer.isPrayer {
                guard t.date > now else { continue }
                let name = Strings.t("prayer.\(t.prayer.rawValue)", lang)
                pending.append(request(
                    id: "prayer-\(dayKey)-\(t.prayer.rawValue)",
                    title: String(format: Strings.t("notif.prayer.title", lang), name),
                    body: String(format: Strings.t("notif.prayer.body", lang), name),
                    date: t.date, tz: location.timeZone, sound: athanSound
                ))
            }

            pending.append(contentsOf: jumuahRequests(
                day: day, schedule: schedule, dayKey: dayKey, cal: cal, now: now, tz: location.timeZone, lang: lang
            ))
        }

        for (_, req) in pending.sorted(by: { $0.0 < $1.0 }).prefix(60) {
            try? await center.add(req)
        }
    }

    // MARK: Friday / Thursday reminders

    private func jumuahRequests(
        day: Date, schedule: PrayerSchedule, dayKey: String,
        cal: Calendar, now: Date, tz: TimeZone, lang: AppLang
    ) -> [(Date, UNNotificationRequest)] {
        var out: [(Date, UNNotificationRequest)] = []
        let weekday = cal.component(.weekday, from: day) // Sun=1 … Sat=7

        // Thursday eve (19:00 local) — Surah Al-Kahf reminder.
        if weekday == 5,
           let kahf = cal.date(bySettingHour: 19, minute: 0, second: 0, of: day),
           kahf > now {
            out.append(request(
                id: "kahf-\(dayKey)",
                title: Strings.t("notif.kahf.title", lang),
                body: Strings.t("notif.kahf.body", lang),
                date: kahf, tz: tz
            ))
        }

        // Friday reminders, one hour before Dhuhr and before Maghrib.
        if weekday == 6 {
            func time(_ p: Prayer) -> Date? { schedule.times.first { $0.prayer == p }?.date }
            if let dhuhr = time(.dhuhr) {
                let fire = dhuhr.addingTimeInterval(-3600)
                if fire > now {
                    out.append(request(
                        id: "jumuah-pre-\(dayKey)",
                        title: Strings.t("notif.jumuah.pre.title", lang),
                        body: Strings.t("notif.jumuah.pre.body", lang),
                        date: fire, tz: tz
                    ))
                }
            }
            if let maghrib = time(.maghrib) {
                let fire = maghrib.addingTimeInterval(-3600)
                if fire > now {
                    out.append(request(
                        id: "jumuah-acc-\(dayKey)",
                        title: Strings.t("notif.jumuah.acc.title", lang),
                        body: Strings.t("notif.jumuah.acc.body", lang),
                        date: fire, tz: tz
                    ))
                }
            }
        }
        return out
    }

    // MARK: Helpers

    private func request(
        id: String, title: String, body: String, date: Date, tz: TimeZone,
        sound: UNNotificationSound = .default
    ) -> (Date, UNNotificationRequest) {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = tz
        var comps = cal.dateComponents([.year, .month, .day, .hour, .minute, .second], from: date)
        comps.timeZone = tz

        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = sound

        let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
        return (date, UNNotificationRequest(identifier: id, content: content, trigger: trigger))
    }

    private static func dayKey(_ day: Date, cal: Calendar) -> String {
        let c = cal.dateComponents([.year, .month, .day], from: day)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }
}
