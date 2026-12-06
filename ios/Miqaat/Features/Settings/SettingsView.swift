import SwiftUI
import UniformTypeIdentifiers

/// Settings sheet: pick the location (live GPS, a searched city, or a preset)
/// and the calculation method + madhab. Mirrors the desktop settings; changes
/// apply immediately and are persisted.
struct SettingsView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n
    @Environment(\.dismiss) private var dismiss

    @State private var query = ""
    @State private var results: [Location] = []
    @State private var searching = false
    private let geocoder = GeocodingService()

    @ObservedObject private var customStore = CustomReciterStore.shared
    @State private var importingAudio = false
    @State private var converting = false
    @State private var importError: String?
    @State private var showPerPrayer = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    locationSection
                    calculationSection
                    athanSection
                    languageSection
                    aboutFooter
                }
                .padding(20)
            }
            .background(Theme.background)
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(i18n.t("settings.title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(i18n.t("settings.done")) { dismiss() }.foregroundStyle(Theme.primary)
                }
            }
            .toolbarColorScheme(.dark, for: .navigationBar)
        }
    }

    // MARK: Location

    private var locationSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader(i18n.t("section.location"))

            card {
                HStack(spacing: 10) {
                    Image(systemName: vm.isPinned ? "mappin.circle.fill" : "location.fill")
                        .foregroundStyle(Theme.primary)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(vm.location.name).foregroundStyle(Theme.ink).fontWeight(.medium)
                        Text(vm.isPinned ? i18n.t("loc.pinned") : i18n.t("loc.using_gps"))
                            .font(.caption).foregroundStyle(Theme.muted)
                    }
                    Spacer()
                    if vm.isPinned {
                        Button(i18n.t("loc.use_mine")) { vm.useCurrentLocation() }
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(Theme.primary)
                    }
                }
            }

            // Search
            card {
                VStack(alignment: .leading, spacing: 10) {
                    HStack(spacing: 8) {
                        Image(systemName: "magnifyingglass").foregroundStyle(Theme.muted)
                        TextField(i18n.t("loc.search"), text: $query)
                            .foregroundStyle(Theme.ink)
                            .submitLabel(.search)
                            .onSubmit { Task { await runSearch() } }
                        if searching { ProgressView().controlSize(.small) }
                    }
                    if !results.isEmpty {
                        Divider().overlay(Theme.border)
                        ForEach(Array(results.enumerated()), id: \.offset) { _, loc in
                            Button {
                                vm.pin(loc); clearSearch()
                            } label: {
                                HStack {
                                    Text(loc.name).foregroundStyle(Theme.ink)
                                    Spacer()
                                    Text(loc.timeZoneIdentifier)
                                        .font(.caption).foregroundStyle(Theme.muted)
                                }
                                .padding(.vertical, 6)
                            }
                        }
                    }
                }
            }

            // Presets
            Text(i18n.t("loc.quick_pick")).font(.caption).foregroundStyle(Theme.muted)
            FlowChips(items: Location.presets) { loc in
                vm.pin(loc); clearSearch()
            }
        }
    }

    // MARK: Calculation

    private var calculationSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader(i18n.t("section.calculation"))

            card {
                VStack(spacing: 0) {
                    menuRow(title: i18n.t("settings.method"), value: vm.methodName) {
                        ForEach(CalculationCatalog.methods) { m in
                            Button { vm.setMethod(m.id) } label: {
                                if m.id == vm.settings.method { Label(m.name, systemImage: "checkmark") }
                                else { Text(m.name) }
                            }
                        }
                    }
                    Divider().overlay(Theme.border)
                    menuRow(title: i18n.t("settings.madhab"), value: vm.madhabName) {
                        ForEach(CalculationCatalog.madhabs) { m in
                            Button { vm.setMadhab(m.id) } label: {
                                if m.id == vm.settings.madhab { Label("\(m.name) · \(m.note)", systemImage: "checkmark") }
                                else { Text("\(m.name) · \(m.note)") }
                            }
                        }
                    }
                }
            }

            if vm.settings.method == CalculationCatalog.customMethodID {
                CustomAnglesCard(vm: vm)
            }
        }
    }

    // MARK: Athan

    private var athanSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader(i18n.t("section.athan"))

            card {
                VStack(spacing: 0) {
                    menuRow(title: i18n.t("athan.reciter"), value: vm.reciterName) {
                        ForEach(reciterMenuItems, id: \.id) { item in
                            Button { vm.setReciter(item.id) } label: {
                                if item.id == vm.reciter { Label(item.label, systemImage: "checkmark") }
                                else { Text(item.label) }
                            }
                        }
                    }
                    if vm.reciter != ReciterCatalog.noneID {
                        Divider().overlay(Theme.border)
                        Button {
                            vm.previewReciter(vm.reciter)
                        } label: {
                            HStack {
                                Image(systemName: vm.athan.isPlaying ? "stop.fill" : "play.fill")
                                Text(vm.athan.isPlaying ? i18n.t("athan.stop_preview") : i18n.t("athan.preview"))
                                Spacer()
                            }
                            .foregroundStyle(Theme.primary)
                            .padding(.vertical, 10)
                        }
                    }
                }
            }

            Text(vm.reciter == ReciterCatalog.noneID
                 ? i18n.t("athan.hint.off")
                 : i18n.t("athan.hint.on"))
                .font(.caption).foregroundStyle(Theme.muted)

            perPrayerCard
            customAthanCard
        }
        .fileImporter(
            isPresented: $importingAudio,
            allowedContentTypes: [.audio],
            allowsMultipleSelection: false,
            onCompletion: handleImport
        )
    }

    // MARK: Custom athan

    /// Bundled reciters (minus "none"), then the user's custom athans (★), then
    /// "none" — the merged reciter picker.
    private var reciterMenuItems: [(id: String, label: String)] {
        var items = ReciterCatalog.reciters
            .filter { $0.id != ReciterCatalog.noneID }
            .map { (id: $0.id, label: reciterLabel($0)) }
        items += customStore.reciters.map { (id: $0.id, label: "★ \($0.name)") }
        items.append((id: ReciterCatalog.noneID, label: i18n.t("athan.none")))
        return items
    }

    /// Collapsed by default to keep Settings compact: each prayer can follow the
    /// default reciter or pick its own (bundled, custom, or none).
    private var perPrayerCard: some View {
        card {
            DisclosureGroup(isExpanded: $showPerPrayer) {
                VStack(spacing: 0) {
                    ForEach(Prayer.allCases.filter(\.isPrayer)) { p in
                        Divider().overlay(Theme.border)
                        menuRow(title: i18n.t("prayer.\(p.rawValue)"), value: perPrayerValue(p)) {
                            Button { vm.setReciter("", for: p) } label: {
                                perPrayerItemLabel(i18n.t("athan.per_prayer.default"),
                                                   selected: vm.reciterOverride(for: p).isEmpty)
                            }
                            ForEach(reciterMenuItems, id: \.id) { item in
                                Button { vm.setReciter(item.id, for: p) } label: {
                                    perPrayerItemLabel(item.label,
                                                       selected: vm.reciterOverride(for: p) == item.id)
                                }
                            }
                        }
                    }
                }
            } label: {
                Text(i18n.t("athan.per_prayer")).foregroundStyle(Theme.ink)
            }
            .tint(Theme.primary)
        }
    }

    @ViewBuilder
    private func perPrayerItemLabel(_ text: String, selected: Bool) -> some View {
        if selected { Label(text, systemImage: "checkmark") } else { Text(text) }
    }

    /// The label shown on a prayer's reciter row: "Default" or the chosen name.
    private func perPrayerValue(_ p: Prayer) -> String {
        let override = vm.reciterOverride(for: p)
        if override.isEmpty { return i18n.t("athan.per_prayer.default") }
        return reciterMenuItems.first { $0.id == override }?.label ?? override
    }

    private var customAthanCard: some View {
        card {
            VStack(alignment: .leading, spacing: 0) {
                ForEach(customStore.reciters) { r in
                    HStack {
                        Text("★ \(r.name)").foregroundStyle(Theme.ink).lineLimit(1)
                        Spacer()
                        Button(role: .destructive) {
                            vm.forgetReciter(r.id)
                            customStore.remove(r.id)
                        } label: {
                            Image(systemName: "trash").foregroundStyle(Theme.muted)
                        }
                        .accessibilityLabel(i18n.t("athan.custom.remove"))
                    }
                    .padding(.vertical, 8)
                    Divider().overlay(Theme.border)
                }

                if converting {
                    HStack(spacing: 8) {
                        ProgressView().controlSize(.small)
                        Text(i18n.t("athan.custom.adding")).foregroundStyle(Theme.muted)
                        Spacer()
                    }
                    .padding(.vertical, 10)
                } else {
                    Button {
                        importError = nil
                        importingAudio = true
                    } label: {
                        HStack(spacing: 8) {
                            Image(systemName: "plus.circle.fill")
                            Text(i18n.t("athan.custom.add"))
                            Spacer()
                        }
                        .foregroundStyle(Theme.primary)
                        .padding(.vertical, 10)
                    }
                }

                if let importError {
                    Text(importError).font(.caption).foregroundStyle(.red).padding(.top, 2)
                }

                Text(i18n.t("athan.custom.hint"))
                    .font(.caption).foregroundStyle(Theme.muted).padding(.top, 4)
            }
        }
    }

    private func handleImport(_ result: Result<[URL], Error>) {
        guard case .success(let urls) = result, let url = urls.first else { return }
        let scoped = url.startAccessingSecurityScopedResource()
        let name = url.deletingPathExtension().lastPathComponent
        converting = true
        importError = nil
        Task { @MainActor in
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }
            do {
                let id = try await customStore.add(name: name, from: url)
                vm.setReciter(id)
            } catch {
                importError = i18n.t("athan.custom.failed")
            }
            converting = false
        }
    }

    private func reciterLabel(_ r: Reciter) -> String {
        let name = r.id == ReciterCatalog.noneID ? i18n.t("athan.none") : r.name
        return r.who.isEmpty ? name : "\(name) · \(r.who)"
    }

    // MARK: Language

    private var languageSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader(i18n.t("section.language"))
            card {
                menuRow(title: i18n.t("section.language"), value: i18n.lang.native) {
                    ForEach(AppLang.allCases) { l in
                        Button {
                            i18n.setLang(l)
                            Task { await vm.onLanguageChanged() }
                        } label: {
                            if l == i18n.lang { Label(l.native, systemImage: "checkmark") }
                            else { Text(l.native) }
                        }
                    }
                }
            }
        }
    }

    // MARK: About

    private var aboutFooter: some View {
        VStack(spacing: 4) {
            Text("Miqāt")
                .font(.caption.weight(.semibold))
                .foregroundStyle(Theme.muted)
            Text("\(i18n.t("settings.version")) \(BuildInfo.summary)")
                .font(.caption2)
                .monospaced()
                .foregroundStyle(Theme.muted)
                .multilineTextAlignment(.center)
                .textSelection(.enabled)
        }
        .frame(maxWidth: .infinity)
        .environment(\.layoutDirection, .leftToRight)
        .padding(.top, 8)
    }

    // MARK: Pieces

    private func sectionHeader(_ text: String) -> some View {
        Text(text.uppercased())
            .font(.caption.weight(.semibold))
            .tracking(2)
            .foregroundStyle(Theme.muted)
    }

    private func card<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        content()
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Theme.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(Theme.border, lineWidth: 1))
    }

    private func menuRow<Items: View>(title: String, value: String, @ViewBuilder items: () -> Items) -> some View {
        HStack {
            Text(title).foregroundStyle(Theme.ink)
            Spacer()
            Menu {
                items()
            } label: {
                HStack(spacing: 4) {
                    Text(value).lineLimit(1).truncationMode(.tail)
                    Image(systemName: "chevron.up.chevron.down").font(.caption2)
                }
                .foregroundStyle(Theme.primary)
                .frame(maxWidth: 220, alignment: .trailing)
            }
        }
        .padding(.vertical, 10)
    }

    @MainActor private func runSearch() async {
        let q = query
        guard !q.isEmpty else { return }
        searching = true
        results = await geocoder.search(q)
        searching = false
    }

    private func clearSearch() {
        query = ""; results = []
    }
}

/// A simple wrapping row of tappable city chips.
private struct FlowChips: View {
    let items: [Location]
    let onTap: (Location) -> Void

    private let columns = [GridItem(.adaptive(minimum: 96), spacing: 8)]

    var body: some View {
        LazyVGrid(columns: columns, alignment: .leading, spacing: 8) {
            ForEach(Array(items.enumerated()), id: \.offset) { _, loc in
                Button { onTap(loc) } label: {
                    Text(loc.name)
                        .font(.footnote)
                        .foregroundStyle(Theme.ink)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .frame(maxWidth: .infinity)
                        .background(Theme.secondary, in: Capsule())
                }
            }
        }
    }
}

/// Custom twilight-angle inputs, shown only for the Custom method.
private struct CustomAnglesCard: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n
    @State private var fajr: String = ""
    @State private var isha: String = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(i18n.t("settings.custom_angles")).font(.caption).foregroundStyle(Theme.muted)
            HStack {
                Text(i18n.t("settings.custom_fajr_angle")).foregroundStyle(Theme.ink)
                Spacer()
                TextField("18", text: $fajr)
                    .keyboardType(.decimalPad)
                    .multilineTextAlignment(.trailing)
                    .frame(width: 70)
                    .foregroundStyle(Theme.primary)
                    .onChange(of: fajr) { _ in apply() }
                Text("°").foregroundStyle(Theme.muted)
            }
            Divider().overlay(Theme.border)
            HStack {
                Text(i18n.t("settings.custom_isha_angle")).foregroundStyle(Theme.ink)
                Spacer()
                TextField("17", text: $isha)
                    .keyboardType(.decimalPad)
                    .multilineTextAlignment(.trailing)
                    .frame(width: 70)
                    .foregroundStyle(Theme.primary)
                    .onChange(of: isha) { _ in apply() }
                Text("°").foregroundStyle(Theme.muted)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous)
            .stroke(Theme.border, style: StrokeStyle(lineWidth: 1, dash: [4, 3])))
        .onAppear {
            fajr = vm.settings.customFajrAngle.map { String($0) } ?? ""
            isha = vm.settings.customIshaAngle.map { String($0) } ?? ""
        }
    }

    private func apply() {
        vm.setCustomAngles(fajr: Double(fajr), isha: Double(isha), interval: vm.settings.customIshaInterval)
    }
}

#Preview {
    SettingsView(vm: .preview)
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}
