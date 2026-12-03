import SwiftUI

/// Settings sheet: pick the location (live GPS, a searched city, or a preset)
/// and the calculation method + madhab. Mirrors the desktop settings; changes
/// apply immediately and are persisted.
struct SettingsView: View {
    @ObservedObject var vm: PrayerTimesViewModel
    @Environment(\.dismiss) private var dismiss

    @State private var query = ""
    @State private var results: [Location] = []
    @State private var searching = false
    private let geocoder = GeocodingService()

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    locationSection
                    calculationSection
                    athanSection
                }
                .padding(20)
            }
            .background(Theme.background)
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }.foregroundStyle(Theme.primary)
                }
            }
            .toolbarColorScheme(.dark, for: .navigationBar)
        }
    }

    // MARK: Location

    private var locationSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader("Location")

            card {
                HStack(spacing: 10) {
                    Image(systemName: vm.isPinned ? "mappin.circle.fill" : "location.fill")
                        .foregroundStyle(Theme.primary)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(vm.location.name).foregroundStyle(Theme.ink).fontWeight(.medium)
                        Text(vm.isPinned ? "Pinned city" : "Using your location")
                            .font(.caption).foregroundStyle(Theme.muted)
                    }
                    Spacer()
                    if vm.isPinned {
                        Button("Use my location") { vm.useCurrentLocation() }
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
                        TextField("Search for a city", text: $query)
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
            Text("Quick pick").font(.caption).foregroundStyle(Theme.muted)
            FlowChips(items: Location.presets) { loc in
                vm.pin(loc); clearSearch()
            }
        }
    }

    // MARK: Calculation

    private var calculationSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader("Calculation")

            card {
                VStack(spacing: 0) {
                    menuRow(title: "Method", value: vm.methodName) {
                        ForEach(CalculationCatalog.methods) { m in
                            Button { vm.setMethod(m.id) } label: {
                                if m.id == vm.settings.method { Label(m.name, systemImage: "checkmark") }
                                else { Text(m.name) }
                            }
                        }
                    }
                    Divider().overlay(Theme.border)
                    menuRow(title: "Madhab", value: vm.madhabName) {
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
            sectionHeader("Athan")

            card {
                VStack(spacing: 0) {
                    menuRow(title: "Reciter", value: vm.reciterName) {
                        ForEach(ReciterCatalog.reciters) { r in
                            Button { vm.setReciter(r.id) } label: {
                                if r.id == vm.reciter { Label(reciterLabel(r), systemImage: "checkmark") }
                                else { Text(reciterLabel(r)) }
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
                                Text(vm.athan.isPlaying ? "Stop preview" : "Preview athan")
                                Spacer()
                            }
                            .foregroundStyle(Theme.primary)
                            .padding(.vertical, 10)
                        }
                    }
                }
            }

            Text(vm.reciter == ReciterCatalog.noneID
                 ? "No athan will play at prayer times."
                 : "The athan plays when a prayer time arrives while the app is open.")
                .font(.caption).foregroundStyle(Theme.muted)
        }
    }

    private func reciterLabel(_ r: Reciter) -> String {
        r.who.isEmpty ? r.name : "\(r.name) · \(r.who)"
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
    @State private var fajr: String = ""
    @State private var isha: String = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Custom angles").font(.caption).foregroundStyle(Theme.muted)
            HStack {
                Text("Fajr angle").foregroundStyle(Theme.ink)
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
                Text("Isha angle").foregroundStyle(Theme.ink)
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
        .preferredColorScheme(.dark)
}
