import SwiftUI

/// Verse-of-the-day card: a rotating ayah from Surah Al-Kahf (the Friday
/// surah), fetched from QuranEnc over URLSession and shown with its mandatory,
/// non-dismissable attribution line — reproducing the desktop's content
/// contract. Cached after the first fetch, so it renders offline.
struct VerseOfDayView: View {
    @EnvironmentObject private var i18n: I18n
    @StateObject private var store = VerseOfDayStore()

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            header
            content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(18)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Theme.border, lineWidth: 1))
        .task { await store.load(lang: i18n.lang.rawValue) }
    }

    private var header: some View {
        HStack(spacing: 6) {
            Image(systemName: "book.closed").font(.system(size: 12))
            Text(i18n.t("verse.title").uppercased()).font(.caption2.weight(.medium)).tracking(2)
            Spacer()
            Text(i18n.t("verse.surah")).font(.caption2).tracking(1)
        }
        .foregroundStyle(Theme.muted)
    }

    @ViewBuilder
    private var content: some View {
        switch store.state {
        case .loading:
            HStack { ProgressView().controlSize(.small); Text(i18n.t("content.loading"))
                .font(.footnote).foregroundStyle(Theme.muted) }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 6)
        case .failed:
            VStack(alignment: .leading, spacing: 8) {
                Text(i18n.t("content.error")).font(.body).foregroundStyle(Theme.ink)
                Button(i18n.t("content.retry")) { Task { await store.load(lang: i18n.lang.rawValue) } }
                    .font(.footnote.weight(.semibold)).foregroundStyle(Theme.primary)
            }
        case .loaded(let verse):
            loaded(verse)
        }
    }

    private func loaded(_ verse: AttributedAyah) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(verse.ayah.arabic)
                .font(.system(size: 22, weight: .regular))
                .lineSpacing(10)
                .foregroundStyle(Theme.ink)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .environment(\.layoutDirection, .rightToLeft)

            if !verse.ayah.translation.isEmpty {
                Text(verse.ayah.translation)
                    .font(.callout)
                    .foregroundStyle(Theme.ink.opacity(0.92))
                    .fixedSize(horizontal: false, vertical: true)
            }

            Text("Al-Kahf · 18:\(verse.ayah.aya)")
                .font(.caption.weight(.medium))
                .foregroundStyle(Theme.primary)

            sourceLine(verse.attribution)
        }
    }

    /// The enforced attribution line, always shown with the text. The platform
    /// name links back to QuranEnc; the translator/publisher and version follow.
    private func sourceLine(_ a: Attribution) -> some View {
        (
            Text("\(i18n.t("content.source")): ").foregroundColor(Theme.muted)
            + Text(a.platform).foregroundColor(Theme.primary).underline()
            + Text(a.creditSuffix.isEmpty ? "" : " · \(a.creditSuffix)").foregroundColor(Theme.muted)
        )
        .font(.system(size: 11))
        .fixedSize(horizontal: false, vertical: true)
        .onTapGesture { UIApplication.shared.open(a.sourceURL) }
        .accessibilityLabel("Source: \(a.platform) \(a.creditSuffix)")
    }
}

/// Loads the verse of the day: today's Al-Kahf ayah in the device language,
/// via `QuranEncClient` (cache-first). Al-Kahf has 110 ayat; the day index
/// rotates through them so the verse changes daily.
@MainActor
final class VerseOfDayStore: ObservableObject {
    enum LoadState: Equatable {
        case loading
        case loaded(AttributedAyah)
        case failed
    }

    @Published private(set) var state: LoadState = .loading

    private let client = QuranEncClient()
    private static let kahfSura = 18
    private static let kahfAyatCount = 110

    func load(lang: String = VerseOfDayStore.deviceLanguage, now: Date = Date()) async {
        state = .loading
        let translation = QuranEncCatalog.translation(for: lang)
        let aya = Self.ayaOfDay(now: now)
        do {
            let verse = try await client.ayah(key: translation.key, sura: Self.kahfSura, aya: aya)
            state = .loaded(verse)
        } catch {
            state = .failed
        }
    }

    /// A deterministic Al-Kahf ayah for the day (1...110).
    static func ayaOfDay(now: Date) -> Int {
        let day = Int(now.timeIntervalSince1970 / 86_400)
        return (day % kahfAyatCount) + 1
    }

    nonisolated static var deviceLanguage: String {
        guard let pref = Locale.preferredLanguages.first else { return "en" }
        return Locale(identifier: pref).language.languageCode?.identifier ?? "en"
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); VerseOfDayView().padding() }
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}
