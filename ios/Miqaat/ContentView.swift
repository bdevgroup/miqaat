import SwiftUI

/// Root screen. A tab shell over one shared view model: Home (the scrolling
/// composition that mirrors the desktop), Qibla (a full-screen map with the
/// great-circle direction to the Kaaba) and Radio (live Qur'an streams). The
/// Home and Qibla tabs tick, re-locate and share the compass heading together
/// because they hold the same view model.
struct ContentView: View {
    @StateObject private var vm = PrayerTimesViewModel()
    @StateObject private var i18n = I18n()
    @StateObject private var onboarding = OnboardingModel()
    @State private var showOnboarding = !UserDefaults.standard.bool(forKey: "onboarding_complete")

    init() {
        let appearance = UITabBarAppearance()
        appearance.configureWithOpaqueBackground()
        appearance.backgroundColor = UIColor(Theme.background)
        appearance.shadowColor = UIColor(Theme.border)
        let items = appearance.stackedLayoutAppearance
        items.normal.iconColor = UIColor(Theme.muted)
        items.normal.titleTextAttributes = [.foregroundColor: UIColor(Theme.muted)]
        items.selected.iconColor = UIColor(Theme.primary)
        items.selected.titleTextAttributes = [.foregroundColor: UIColor(Theme.primary)]
        UITabBar.appearance().standardAppearance = appearance
        UITabBar.appearance().scrollEdgeAppearance = appearance
    }

    var body: some View {
        ZStack {
            TabView {
                HomeView(vm: vm)
                    .tabItem { Label(i18n.t("tab.home"), systemImage: "house.fill") }
                QiblaMapView(vm: vm)
                    .tabItem { Label(i18n.t("tab.qibla"), systemImage: "safari.fill") }
                RadioView()
                    .tabItem { Label(i18n.t("tab.radio"), systemImage: "dot.radiowaves.left.and.right") }
            }
            .tint(Theme.primary)
            .environmentObject(i18n)
            .environment(\.layoutDirection, i18n.layoutDirection)
            .environment(\.locale, i18n.locale)
            .id(i18n.lang)
        }
        // First-launch onboarding (language / madhab / location). Gated by the
        // `onboarding_complete` default and kept outside the language-driven
        // `.id` so switching language mid-flow doesn't dismiss it.
        .fullScreenCover(isPresented: $showOnboarding) {
            OnboardingView(vm: vm, model: onboarding) {
                UserDefaults.standard.set(true, forKey: "onboarding_complete")
                showOnboarding = false
            }
            .environmentObject(i18n)
            .environment(\.layoutDirection, i18n.layoutDirection)
            .environment(\.locale, i18n.locale)
            .preferredColorScheme(.dark)
        }
    }
}

#Preview {
    ContentView()
        .preferredColorScheme(.dark)
}
