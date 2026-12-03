import SwiftUI

/// Root screen: today's prayer schedule plus the verse-of-the-day card.
///
/// Single screen for now (no navigation stack), matching the current scaffolds.
struct ContentView: View {
    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    PrayerTimesView()
                    VerseOfDayView()
                }
                .padding(20)
            }
        }
    }
}

#Preview {
    ContentView()
        .preferredColorScheme(.dark)
}
