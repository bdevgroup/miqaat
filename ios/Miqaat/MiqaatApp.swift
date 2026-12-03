import SwiftUI

/// Entry point for the Miqāt iOS app.
///
/// This is a native Swift/SwiftUI skeleton. The prayer-time math and content
/// fetching are stubbed (see `Services/`); the UX mirrors the Expo scaffold and
/// the desktop app so the behaviour to port is unambiguous.
@main
struct MiqaatApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .preferredColorScheme(.dark)
        }
    }
}
