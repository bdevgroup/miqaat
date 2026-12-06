import Foundation

/// Day index shared by the of-the-day pickers, matching the desktop
/// `content.service.ts`: whole days elapsed since the Unix epoch in UTC, so the
/// pick rolls over at UTC midnight and every device agrees on "today".
enum DailyContent {
    static func dayIndex(now: Date = Date()) -> Int {
        Int(now.timeIntervalSince1970 / 86_400)
    }

    /// Surahs picked for the "Surah of the day" rotation (desktop
    /// `SURAH_OF_DAY_POOL`): short, well-known or Friday surahs.
    static let surahPool: [Int] = [
        1, 36, 55, 56, 67, 18, 112, 113, 114, 109,
        108, 110, 103, 94, 93, 99, 97, 105, 106, 107,
    ]

    /// HadeethEnc ids picked for the "Hadith of the day" rotation (desktop
    /// `HADITH_OF_DAY_POOL`); each resolves in EN/FR/AR/UR.
    static let hadithPool: [Int] = [
        2758, 2941, 3017, 3044, 3061, 3154, 3229, 3313, 3330, 3331,
        3336, 3339, 3342, 3347, 3350, 3359, 3384, 3390, 3402, 3410,
        3418, 3475, 3553, 3567, 3581, 3588, 3591, 3686, 3854, 4196,
        4309, 5330, 5335, 5907, 5913, 6208, 6274, 6275, 6276, 8402,
        10112, 10114, 10842, 10847, 65001, 65057, 66510, 66535, 66536,
    ]
}

/// Loads the surah of the day: the first ayah of today's surah (a teaser) in
/// the device language, via `QuranEncClient` (cache-first). The surah is picked
/// from the pool by the shared day index, so it changes daily and matches the
/// desktop.
@MainActor
final class SurahOfDayStore: ObservableObject {
    enum LoadState: Equatable {
        case loading
        case loaded(verse: AttributedAyah, sura: Int)
        case failed
    }

    @Published private(set) var state: LoadState = .loading

    private let client = QuranEncClient()

    func load(lang: String, now: Date = Date()) async {
        state = .loading
        let translation = QuranEncCatalog.translation(for: lang)
        let sura = DailyContent.surahPool[DailyContent.dayIndex(now: now) % DailyContent.surahPool.count]
        do {
            // Ayah 1 as a teaser; the full reader is a later step.
            let verse = try await client.ayah(key: translation.key, sura: sura, aya: 1)
            state = .loaded(verse: verse, sura: sura)
        } catch {
            state = .failed
        }
    }
}

/// Loads the hadith of the day in the device language, via `HadeethEncClient`
/// (cache-first). The id is picked from the pool by the shared day index.
@MainActor
final class HadithOfDayStore: ObservableObject {
    enum LoadState: Equatable {
        case loading
        case loaded(Hadith)
        case failed
    }

    @Published private(set) var state: LoadState = .loading

    private let client = HadeethEncClient()

    func load(lang: String, now: Date = Date()) async {
        state = .loading
        let id = DailyContent.hadithPool[DailyContent.dayIndex(now: now) % DailyContent.hadithPool.count]
        do {
            let hadith = try await client.hadith(id: id, language: lang)
            state = .loaded(hadith)
        } catch {
            state = .failed
        }
    }
}
