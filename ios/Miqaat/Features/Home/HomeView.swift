import SwiftUI
import UIKit

/// The single home screen, composed to mirror the desktop's default layout in a
/// phone-friendly column: a location header, the ambient hero, the Hijri clock,
/// the prayer grid, the Qibla card and the verse of the day. Owns the shared
/// view model so every card ticks and re-locates together.
struct HomeView: View {
    @StateObject private var vm: PrayerTimesViewModel
    @EnvironmentObject private var i18n: I18n
    @Environment(\.openURL) private var openURL
    @Environment(\.scenePhase) private var scenePhase
    @State private var showSettings = false

    @MainActor
    init() {
        _vm = StateObject(wrappedValue: PrayerTimesViewModel())
    }

    /// Inject a view model (previews/tests).
    init(vm: PrayerTimesViewModel) {
        _vm = StateObject(wrappedValue: vm)
    }

    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header
                    NextPrayerHero(vm: vm)
                    HijriCardView(vm: vm)
                    PrayerGridView(vm: vm)
                    DailyTabsView(vm: vm)
                    SupportCardView()
                }
                .padding(20)
            }
        }
        .onChange(of: scenePhase) { phase in
            if phase == .active { Task { await vm.refreshNotificationStatus() } }
        }
        .sheet(isPresented: $showSettings) {
            SettingsView(vm: vm).preferredColorScheme(.dark)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 8) {
                Image(systemName: locationIcon)
                    .font(.system(size: 15))
                    .foregroundStyle(Theme.primary)
                Text(vm.location.name)
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(Theme.ink)
                Spacer(minLength: 0)
                notificationButton
                Button { showSettings = true } label: {
                    Image(systemName: "gearshape")
                        .font(.system(size: 17))
                        .foregroundStyle(Theme.muted)
                        .frame(width: 32, height: 32)
                }
                .accessibilityLabel(i18n.t("settings.title"))
            }
            if vm.locationState == .denied || (vm.notificationsEnabled && vm.notificationStatus == .denied) {
                HStack(spacing: 8) {
                    if vm.locationState == .denied {
                        statusChip(icon: "location.slash", text: i18n.t("home.loc_chip")) {
                            showSettings = true
                        }
                    }
                    if vm.notificationsEnabled && vm.notificationStatus == .denied {
                        statusChip(icon: "bell.slash", text: i18n.t("home.notif_chip")) {
                            openAppSettings()
                        }
                    }
                }
                .padding(.top, 2)
            }
        }
    }

    /// A compact, tappable status pill — replaces the old full-width hint
    /// sentences so a non-ideal state (location/notifications off) reads as one
    /// small affordance instead of a block of text.
    private func statusChip(icon: String, text: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5) {
                Image(systemName: icon).font(.system(size: 11, weight: .semibold))
                Text(text).font(.caption2.weight(.semibold)).lineLimit(1)
                Image(systemName: "chevron.forward").font(.system(size: 9, weight: .semibold)).opacity(0.55)
            }
            .foregroundStyle(Theme.muted)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(Capsule().fill(Theme.secondary))
            .overlay(Capsule().stroke(Theme.border, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    private var notificationButton: some View {
        Button {
            Task {
                if vm.notificationsEnabled {
                    await vm.setNotifications(false)
                } else {
                    await vm.setNotifications(true)
                    if vm.notificationStatus == .denied { openAppSettings() }
                }
            }
        } label: {
            Image(systemName: bellSymbol)
                .font(.system(size: 17))
                .foregroundStyle(bellColor)
                .frame(width: 32, height: 32)
        }
        .accessibilityLabel(vm.notificationsEnabled ? "Turn off prayer notifications" : "Turn on prayer notifications")
    }

    private var bellSymbol: String {
        guard vm.notificationsEnabled else { return "bell.slash" }
        return vm.notificationStatus == .denied ? "bell.badge" : "bell.fill"
    }

    private var bellColor: Color {
        guard vm.notificationsEnabled else { return Theme.muted }
        return vm.notificationStatus == .denied ? Theme.muted : Theme.primary
    }

    private var locationIcon: String {
        switch vm.locationState {
        case .resolved: return "location.fill"
        case .denied: return "location.slash"
        case .resolving: return "location"
        }
    }

    private func openAppSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
    }
}

#Preview {
    HomeView(vm: .preview)
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}
