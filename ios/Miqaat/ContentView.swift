import SwiftUI

/// Root screen. A two-tab shell over one shared view model: Home (the scrolling
/// composition that mirrors the desktop) and Qibla (a full-screen map with the
/// great-circle direction to the Kaaba). Both tabs tick, re-locate and share
/// the compass heading together because they hold the same view model.
struct ContentView: View {
    @StateObject private var vm = PrayerTimesViewModel()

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
        TabView {
            HomeView(vm: vm)
                .tabItem { Label("Home", systemImage: "house.fill") }
            QiblaMapView(vm: vm)
                .tabItem { Label("Qibla", systemImage: "safari.fill") }
        }
        .tint(Theme.primary)
    }
}

#Preview {
    ContentView()
        .preferredColorScheme(.dark)
}
