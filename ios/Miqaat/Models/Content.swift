import Foundation

/// A single Qur'an ayah as served by QuranEnc, narrowed from the wire shape.
/// The source text (Arabic + translation + footnotes) is kept verbatim.
struct Ayah: Equatable, Codable {
    let sura: Int
    let aya: Int
    let arabic: String
    let translation: String
    let footnotes: String
}

/// The citation that must accompany any rendered content, mirroring
/// `@miqaat/content`'s `Attribution`. IslamHouse's credit-only terms require
/// the platform, the translator/author/publisher and the version to travel
/// with the text — including offline — so this is stored alongside the cached
/// ayah and the UI cannot show text without it.
struct Attribution: Equatable, Codable {
    let platform: String          // always "QuranEnc.com" here
    let translationKey: String
    let version: String?
    let translator: String?
    let publisher: String?
    let language: String
    let sourceURL: URL

    /// The one-line credit, matching the desktop `ContentSourceLine`:
    /// "<who> · v<version>" after the linked platform name.
    var creditSuffix: String {
        let who = translator ?? publisher
        let v = version.map { "v\($0)" }
        return [who, v].compactMap { $0 }.joined(separator: " · ")
    }
}

/// Content bundled with its mandatory attribution.
struct AttributedAyah: Equatable, Codable {
    let ayah: Ayah
    let attribution: Attribution
}

/// Bundled QuranEnc translation metadata per app language, mirroring the
/// desktop's `TRANSLATION_META` / `DEFAULT_TRANSLATION_KEYS` (versions captured
/// live on 2026-11-28). Bundling it means attribution renders correctly even
/// before the first network hit and while offline. English Saheeh is the hard
/// fallback: complete, widely trusted, and always present.
enum QuranEncCatalog {
    struct Translation {
        let key: String
        let language: String
        let version: String
        let translator: String?
        let publisher: String?
    }

    static let fallback = Translation(
        key: "english_saheeh", language: "en", version: "1.1.2",
        translator: "Saheeh International", publisher: nil
    )

    static let byLanguage: [String: Translation] = [
        "en": fallback,
        "fr": .init(key: "french_rashid", language: "fr", version: "1.0.3",
                    translator: "Rachid Maach", publisher: nil),
        "ar": .init(key: "arabic_moyassar", language: "ar", version: "1",
                    translator: nil, publisher: "King Fahd Complex for the Printing of the Holy Quran"),
        "ur": .init(key: "urdu_junagarhi", language: "ur", version: "1.1.3",
                    translator: "Muhammad Junagarhi", publisher: nil),
    ]

    /// Resolve the device's preferred language to a translation, falling back
    /// to English Saheeh for anything unmapped.
    static func translation(for languageCode: String) -> Translation {
        byLanguage[languageCode.lowercased()] ?? fallback
    }
}
