import SwiftUI

/// Root screen. The home view composes the prayer schedule, Hijri date, Qibla
/// and verse into a single scrolling column, mirroring the desktop layout.
struct ContentView: View {
    var body: some View {
        HomeView()
    }
}

#Preview {
    ContentView()
        .preferredColorScheme(.dark)
}
