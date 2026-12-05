import Foundation

/// A single hadith as served by HadeethEnc, narrowed from the wire shape and
/// paired with its mandatory attribution — mirroring the desktop
/// `@miqaat/content` `hadeethenc.ts` contract (the TypeScript package can't run
/// here, so this app calls the same public endpoint with URLSession and builds
/// the same citation). Hadith text is immutable, so a fetched hadith is cached
/// in UserDefaults and reused indefinitely — the hadith of the day then renders
/// offline after the first fetch.
struct Hadith: Equatable, Codable {
    let id: Int
    let title: String
    let arabic: String        // hadeeth_ar — the Arabic text (may be empty)
    let translation: String   // hadeeth — the text in the requested language
    let explanation: String
    let grade: String
    let attribution: HadithAttribution
}

/// Credit line for a hadith, matching the desktop's `buildAttribution`.
struct HadithAttribution: Equatable, Codable {
    let platform: String      // always "HadeethEnc.com"
    let language: String
    let sourceURL: URL
}

/// Fetches one hadith from HadeethEnc, reproducing the `@miqaat/content`
/// attribution contract.
///
/// Endpoint (verified against the desktop's `hadeethenc.ts`):
///   GET /api/v1/hadeeths/one/?language={lang}&id={id} → RawHadith
struct HadeethEncClient {
    enum ContentError: Error { case malformed }

    private static let base = URL(string: "https://hadeethenc.com/api/v1")!
    private let session: URLSession

    init(session: URLSession = .shared) {
        self.session = session
    }

    /// A hadith with its attribution: cache first, then network, then any
    /// cached copy on a network failure (so offline still shows the hadith).
    func hadith(id: Int, language: String) async throws -> Hadith {
        if let cached = Cache.load(id: id, language: language) { return cached }
        do {
            let fetched = try await fetch(id: id, language: language)
            Cache.save(fetched)
            return fetched
        } catch {
            if let cached = Cache.load(id: id, language: language) { return cached }
            throw error
        }
    }

    private func fetch(id: Int, language: String) async throws -> Hadith {
        var comps = URLComponents(
            url: Self.base.appendingPathComponent("hadeeths/one/"),
            resolvingAgainstBaseURL: false
        )!
        comps.queryItems = [
            URLQueryItem(name: "language", value: language),
            URLQueryItem(name: "id", value: String(id)),
        ]
        var request = URLRequest(url: comps.url!, timeoutInterval: 10)
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw ContentError.malformed
        }
        let raw = try JSONDecoder().decode(RawHadith.self, from: data)
        return try raw.toHadith(id: id, language: language)
    }

    // MARK: Wire shape (untrusted at the boundary)

    /// HadeethEnc's one-hadith response. Fields are narrowed and validated here
    /// so a bad response is never cached or rendered empty.
    private struct RawHadith: Decodable {
        let title: String?
        let hadeeth: String?
        let hadeeth_ar: String?
        let explanation: String?
        let grade: String?

        func toHadith(id: Int, language: String) throws -> Hadith {
            let arabic = (hadeeth_ar ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            let translation = (hadeeth ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            // Need at least one body of text to be worth showing.
            guard !arabic.isEmpty || !translation.isEmpty else { throw ContentError.malformed }
            return Hadith(
                id: id,
                title: (title ?? "").trimmingCharacters(in: .whitespacesAndNewlines),
                arabic: arabic,
                translation: translation,
                explanation: (explanation ?? "").trimmingCharacters(in: .whitespacesAndNewlines),
                grade: (grade ?? "").trimmingCharacters(in: .whitespacesAndNewlines),
                attribution: HadithAttribution(
                    platform: "HadeethEnc.com",
                    language: language,
                    sourceURL: URL(string: "https://hadeethenc.com/\(language)/browse/hadith/\(id)")!
                )
            )
        }
    }

    // MARK: Cache

    private enum Cache {
        static func key(_ id: Int, _ language: String) -> String { "hadeethenc.\(language).\(id)" }

        static func load(id: Int, language: String) -> Hadith? {
            guard let data = UserDefaults.standard.data(forKey: key(id, language)) else { return nil }
            return try? JSONDecoder().decode(Hadith.self, from: data)
        }

        static func save(_ value: Hadith) {
            guard let data = try? JSONEncoder().encode(value) else { return }
            UserDefaults.standard.set(data, forKey: key(value.id, value.attribution.language))
        }
    }
}
