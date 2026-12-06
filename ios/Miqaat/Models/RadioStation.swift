import Foundation

/// A live radio station — a long-running Qur'an stream. Mirrors the desktop
/// `RadioStation` (client `types/index.ts`). Passive listening only; the radio
/// never fires at prayer time (streams have no defined end and can't chain the
/// Dua), so this is entirely user-initiated.
///
/// Exactly one of `streamURL` / `externalURL` is set:
///  - `streamURL`: a direct HTTPS stream played in-app via AVPlayer.
///  - `externalURL`: opened in the system browser (HLS / WAF-protected streams
///    like SNRT Assadissa that AVPlayer can't play inline).
struct RadioStation: Identifiable, Equatable {
    let id: String
    let name: String
    let who: String
    let nameAr: String
    let whoAr: String
    let streamURL: URL?
    let externalURL: URL?

    var isExternal: Bool { externalURL != nil }

    /// Localised title; Arabic name when the UI is Arabic (matches the desktop
    /// `pickStationName`), the Latin name otherwise.
    func name(for lang: AppLang) -> String {
        lang == .ar && !nameAr.isEmpty ? nameAr : name
    }

    func who(for lang: AppLang) -> String {
        lang == .ar && !whoAr.isEmpty ? whoAr : who
    }
}

/// The curated station list, copied from the desktop `RADIO_STATIONS` — the
/// same qurango.net streams confirmed to work there, plus the external-only
/// Assadissa (Radio Mohammed VI, Morocco).
enum RadioCatalog {
    private static func stream(_ s: String) -> URL? { URL(string: s) }

    static let stations: [RadioStation] = [
        RadioStation(id: "tarateel", name: "Tarateel", who: "Recitation · multi-reciter",
                     nameAr: "ترتيل", whoAr: "تلاوة · متعدّد القرّاء",
                     streamURL: stream("https://qurango.net/radio/tarateel"), externalURL: nil),
        RadioStation(id: "mix", name: "Qurango Mix", who: "Mp3Quran · multi-reciter",
                     nameAr: "مزيج قرآنغو", whoAr: "Mp3Quran · متعدّد القرّاء",
                     streamURL: stream("https://qurango.net/radio/mix"), externalURL: nil),
        RadioStation(id: "tafseer", name: "Tafseer", who: "Qur’an commentary",
                     nameAr: "تفسير", whoAr: "تفسير القرآن الكريم",
                     streamURL: stream("https://qurango.net/radio/tafseer"), externalURL: nil),
        RadioStation(id: "maher", name: "Maher al-Muʿaiqly", who: "Madina · imam",
                     nameAr: "ماهر المعيقلي", whoAr: "المدينة · إمام",
                     streamURL: stream("https://qurango.net/radio/maher"), externalURL: nil),
        RadioStation(id: "shuraim", name: "Saud ash-Shuraim", who: "Makkah · imam",
                     nameAr: "سعود الشريم", whoAr: "مكة · إمام",
                     streamURL: stream("https://qurango.net/radio/saud_alshuraim"), externalURL: nil),
        RadioStation(id: "ghamdi", name: "Saʿd al-Ghāmidi", who: "Saudi Arabia · reciter",
                     nameAr: "سعد الغامدي", whoAr: "السعودية · قارئ",
                     streamURL: stream("https://qurango.net/radio/saad_alghamdi"), externalURL: nil),
        RadioStation(id: "ajmy", name: "Ahmad al-ʿAjmī", who: "Saudi Arabia · reciter",
                     nameAr: "أحمد العجمي", whoAr: "السعودية · قارئ",
                     streamURL: stream("https://qurango.net/radio/ahmad_alajmy"), externalURL: nil),
        RadioStation(id: "assadissa", name: "Assadissa", who: "Morocco · Radio Mohammed VI",
                     nameAr: "إذاعة السادسة", whoAr: "المغرب · إذاعة محمد السادس للقرآن",
                     streamURL: nil, externalURL: stream("https://snrtlive.ma/fr/idaat-mohammed-assadiss")),
    ]

    static let defaultID = "tarateel"

    static func station(_ id: String) -> RadioStation? {
        stations.first { $0.id == id }
    }
}
