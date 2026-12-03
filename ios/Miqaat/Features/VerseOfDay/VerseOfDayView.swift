import SwiftUI

/// Verse-of-the-day card.
///
/// TODO: fetch an Al-Kahf ayah from the content APIs (QuranEnc) with the
/// enforced attribution line, as the desktop and the Expo scaffold do. The
/// `@miqaat/content` TypeScript package cannot run here; this app calls the same
/// endpoints with `URLSession` and reproduces the attribution contract. For now
/// the card shows placeholder text.
struct VerseOfDayView: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Verse of the day")
                .font(.caption.weight(.semibold))
                .textCase(.uppercase)
                .foregroundStyle(Theme.faint)

            Text("The verse of the day will appear here once the content client is wired up.")
                .font(.body)
                .foregroundStyle(Theme.ink)

            Text("Surah Al-Kahf")
                .font(.footnote)
                .foregroundStyle(Theme.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(18)
        .background(Theme.panel)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); VerseOfDayView().padding() }
        .preferredColorScheme(.dark)
}
