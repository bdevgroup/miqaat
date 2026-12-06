import Foundation

/// Fetches Qur'an ayat from QuranEnc, reproducing the `@miqaat/content`
/// attribution contract (the TypeScript package can't run here, so this app
/// calls the same public endpoint with URLSession and builds the same
/// citation). Qur'an text is immutable, so a fetched ayah is cached in
/// UserDefaults together with its attribution and reused indefinitely — the
/// verse of the day then renders offline after the first fetch.
///
/// Endpoint (verified live against quranenc.com):
///   GET /api/v1/translation/aya/{key}/{sura}/{aya} → { result: RawAya }
struct QuranEncClient {
    enum ContentError: Error { case malformed }

    private static let base = URL(string: "https://quranenc.com/api/v1")!
    private let session: URLSession

    init(session: URLSession = .shared) {
        self.session = session
    }

    /// An ayah with its attribution: cache first, then network, then any
    /// cached copy on a network failure (so offline still shows the verse).
    func ayah(key: String, sura: Int, aya: Int) async throws -> AttributedAyah {
        if let cached = Cache.load(key: key, sura: sura, aya: aya) { return cached }
        do {
            let fetched = try await fetch(key: key, sura: sura, aya: aya)
            Cache.save(fetched)
            return fetched
        } catch {
            if let cached = Cache.load(key: key, sura: sura, aya: aya) { return cached }
            throw error
        }
    }

    private func fetch(key: String, sura: Int, aya: Int) async throws -> AttributedAyah {
        let url = Self.base
            .appendingPathComponent("translation/aya/\(key)/\(sura)/\(aya)")
        var request = URLRequest(url: url, timeoutInterval: 10)
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw ContentError.malformed
        }
        let raw = try JSONDecoder().decode(RawAyaResponse.self, from: data)
        let ayah = try raw.result.toAyah()
        return AttributedAyah(ayah: ayah, attribution: Self.attribution(key: key, sura: sura))
    }

    /// Build the attribution from the bundled catalogue, matching the desktop's
    /// `buildAttribution` (platform, translator/publisher, version, language,
    /// canonical source URL).
    private static func attribution(key: String, sura: Int) -> Attribution {
        let meta = QuranEncCatalog.byLanguage.values.first { $0.key == key }
        return Attribution(
            platform: "QuranEnc.com",
            translationKey: key,
            version: meta?.version,
            translator: meta?.translator,
            publisher: meta?.publisher,
            language: meta?.language ?? String(key.split(separator: "_").first ?? "en"),
            sourceURL: URL(string: "https://quranenc.com/en/browse/\(key)/\(sura)")!
        )
    }

    // MARK: Wire shape (untrusted at the boundary)

    /// QuranEnc returns sura/aya as strings; narrow and validate here so a bad
    /// response is never cached or rendered as empty text.
    private struct RawAyaResponse: Decodable {
        let result: RawAya
    }

    private struct RawAya: Decodable {
        let sura: String
        let aya: String
        let arabic_text: String
        let translation: String
        let footnotes: String?

        func toAyah() throws -> Ayah {
            guard let s = Int(sura), let a = Int(aya), !arabic_text.isEmpty else {
                throw ContentError.malformed
            }
            return Ayah(sura: s, aya: a, arabic: arabic_text,
                        translation: translation, footnotes: footnotes ?? "")
        }
    }

    // MARK: Cache

    private enum Cache {
        static func key(_ key: String, _ sura: Int, _ aya: Int) -> String {
            "quranenc.\(key).\(sura).\(aya)"
        }

        static func load(key: String, sura: Int, aya: Int) -> AttributedAyah? {
            guard let data = UserDefaults.standard.data(forKey: self.key(key, sura, aya)) else { return nil }
            return try? JSONDecoder().decode(AttributedAyah.self, from: data)
        }

        static func save(_ value: AttributedAyah) {
            guard let data = try? JSONEncoder().encode(value) else { return }
            UserDefaults.standard.set(data, forKey: key(value.attribution.translationKey,
                                                        value.ayah.sura, value.ayah.aya))
        }
    }
}
