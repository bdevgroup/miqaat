import SwiftUI
import UIKit

/// The home "daily" card: a single card with a segmented tab bar that swaps
/// between the Qibla compass, the verse of the day, the surah of the day and
/// the hadith of the day — mirroring the desktop `QiblaDailyTabs`. Replacing
/// the old stacked Qibla + verse cards keeps the home column short so the
/// compass stays reachable without a long scroll.
struct DailyTabsView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n

    enum Tab: String, CaseIterable, Identifiable {
        case qibla, verse, surah, hadith
        var id: String { rawValue }
        var titleKey: String {
            switch self {
            case .qibla:  return "qibla.title"
            case .verse:  return "verse.title"
            case .surah:  return "surahday.title"
            case .hadith: return "hadith.ofday.title"
            }
        }
        var icon: String {
            switch self {
            case .qibla:  return "safari"
            case .verse:  return "book.closed"
            case .surah:  return "book"
            case .hadith: return "text.book.closed"
            }
        }
    }

    @State private var tab: Tab = .qibla
    @State private var requested: Set<String> = []

    @StateObject private var verse = VerseOfDayStore()
    @StateObject private var surah = SurahOfDayStore()
    @StateObject private var hadith = HadithOfDayStore()

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            tabBar
            Divider().overlay(Theme.border)
            content
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(18)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Theme.border, lineWidth: 1))
        .onChange(of: tab) { _ in loadIfNeeded() }
        .onChange(of: i18n.lang) { _ in loadIfNeeded() }
        .onAppear { loadIfNeeded() }
    }

    // MARK: Tab bar

    private var tabBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Tab.allCases) { t in
                    let active = t == tab
                    Button { withAnimation(.easeOut(duration: 0.15)) { tab = t } } label: {
                        HStack(spacing: 5) {
                            Image(systemName: t.icon).font(.system(size: 11, weight: .semibold))
                            Text(i18n.t(t.titleKey)).font(.caption.weight(.semibold)).lineLimit(1)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .foregroundStyle(active ? Theme.ink : Theme.muted)
                        .background(
                            Capsule().fill(active ? Theme.primary.opacity(0.18) : Color.clear)
                        )
                        .overlay(
                            Capsule().stroke(active ? Theme.primary.opacity(0.5) : Theme.border, lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    // MARK: Content

    @ViewBuilder
    private var content: some View {
        switch tab {
        case .qibla:  qiblaContent
        case .verse:  verseContent
        case .surah:  surahContent
        case .hadith: hadithContent
        }
    }

    private var qiblaContent: some View {
        let qibla = vm.qibla
        return VStack(spacing: 12) {
            if vm.heading != nil {
                HStack {
                    Spacer()
                    Text(i18n.t("qibla.live").uppercased())
                        .font(.system(size: 9, weight: .semibold)).tracking(2)
                        .foregroundStyle(Theme.primary)
                }
            }
            CompassRose(bearing: qibla.bearing, heading: vm.heading)
                .frame(width: 170, height: 170)
            VStack(spacing: 2) {
                Text(String(format: "%.1f°", qibla.bearing))
                    .font(.system(size: 26, weight: .medium, design: .monospaced))
                    .foregroundStyle(Theme.ink)
                Text("\(Int(qibla.distanceKm.rounded())) km \(i18n.t("qibla.to_makkah"))")
                    .font(.caption).foregroundStyle(Theme.muted)
            }
        }
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    private var verseContent: some View {
        switch verse.state {
        case .loading: loadingRow
        case .failed:  failedRow { reload(.verse) }
        case .loaded(let v):
            ayahBody(v, ref: "\(i18n.t("verse.surah")) · 18:\(v.ayah.aya)")
        }
    }

    @ViewBuilder
    private var surahContent: some View {
        switch surah.state {
        case .loading: loadingRow
        case .failed:  failedRow { reload(.surah) }
        case .loaded(let v, let sura):
            VStack(alignment: .leading, spacing: 10) {
                Text("\(i18n.t("surahday.surah")) \(sura)")
                    .font(.caption.weight(.semibold)).foregroundStyle(Theme.primary)
                ayahBody(v, ref: "\(sura):1")
            }
        }
    }

    @ViewBuilder
    private var hadithContent: some View {
        switch hadith.state {
        case .loading: loadingRow
        case .failed:  failedRow { reload(.hadith) }
        case .loaded(let h): hadithBody(h)
        }
    }

    // MARK: Shared content pieces

    /// An ayah (Arabic + translation + reference + the mandatory source line),
    /// shared by the verse and surah tabs.
    private func ayahBody(_ verse: AttributedAyah, ref: String) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(verse.ayah.arabic)
                .font(.system(size: 20))
                .lineSpacing(9)
                .foregroundStyle(Theme.ink)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .environment(\.layoutDirection, .rightToLeft)
            if !verse.ayah.translation.isEmpty {
                Text(verse.ayah.translation)
                    .font(.callout)
                    .foregroundStyle(Theme.ink.opacity(0.92))
                    .fixedSize(horizontal: false, vertical: true)
            }
            Text(ref)
                .font(.caption.weight(.medium)).foregroundStyle(Theme.primary)
            sourceLine(platform: verse.attribution.platform,
                       suffix: verse.attribution.creditSuffix,
                       url: verse.attribution.sourceURL)
        }
    }

    private func hadithBody(_ h: Hadith) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            if !h.title.isEmpty {
                Text(h.title)
                    .font(.subheadline.weight(.semibold)).foregroundStyle(Theme.ink)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if !h.arabic.isEmpty {
                Text(h.arabic)
                    .font(.system(size: 19))
                    .lineSpacing(8)
                    .foregroundStyle(Theme.ink)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .environment(\.layoutDirection, .rightToLeft)
            }
            if !h.translation.isEmpty && i18n.lang != .ar {
                Text(h.translation)
                    .font(.callout)
                    .foregroundStyle(Theme.ink.opacity(0.92))
                    .fixedSize(horizontal: false, vertical: true)
            }
            if !h.grade.isEmpty {
                Text("\(i18n.t("hadith.grade")): \(h.grade)")
                    .font(.caption).foregroundStyle(Theme.muted)
            }
            sourceLine(platform: h.attribution.platform, suffix: "", url: h.attribution.sourceURL)
        }
    }

    /// The enforced attribution line: linked platform name + optional credit.
    private func sourceLine(platform: String, suffix: String, url: URL) -> some View {
        (
            Text("\(i18n.t("content.source")): ").foregroundColor(Theme.muted)
            + Text(platform).foregroundColor(Theme.primary).underline()
            + Text(suffix.isEmpty ? "" : " · \(suffix)").foregroundColor(Theme.muted)
        )
        .font(.system(size: 11))
        .fixedSize(horizontal: false, vertical: true)
        .onTapGesture { UIApplication.shared.open(url) }
        .accessibilityLabel("Source: \(platform) \(suffix)")
    }

    private var loadingRow: some View {
        HStack {
            ProgressView().controlSize(.small)
            Text(i18n.t("content.loading")).font(.footnote).foregroundStyle(Theme.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 6)
    }

    private func failedRow(_ retry: @escaping () -> Void) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(i18n.t("content.error")).font(.body).foregroundStyle(Theme.ink)
            Button(i18n.t("content.retry"), action: retry)
                .font(.footnote.weight(.semibold)).foregroundStyle(Theme.primary)
        }
    }

    // MARK: Loading

    /// Load the active tab's content once per (tab, language); cache-first, so
    /// switching back to a tab doesn't refetch or flash a spinner.
    private func loadIfNeeded() {
        let lang = i18n.lang.rawValue
        let key = "\(tab.rawValue)-\(lang)"
        guard !requested.contains(key) else { return }
        requested.insert(key)
        switch tab {
        case .qibla: break
        case .verse:  Task { await verse.load(lang: lang) }
        case .surah:  Task { await surah.load(lang: lang) }
        case .hadith: Task { await hadith.load(lang: lang) }
        }
    }

    private func reload(_ t: Tab) {
        let lang = i18n.lang.rawValue
        switch t {
        case .qibla: break
        case .verse:  Task { await verse.load(lang: lang) }
        case .surah:  Task { await surah.load(lang: lang) }
        case .hadith: Task { await hadith.load(lang: lang) }
        }
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); DailyTabsView(vm: .preview).padding() }
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}
