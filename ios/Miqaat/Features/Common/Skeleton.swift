import SwiftUI

/// A moving sheen for loading placeholders. Falls back to a plain fill when the
/// user has Reduce Motion on.
private struct Shimmer: ViewModifier {
    @State private var phase: CGFloat = -1
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        if reduceMotion {
            content
        } else {
            content
                .overlay(
                    GeometryReader { geo in
                        LinearGradient(
                            colors: [.clear, Theme.ink.opacity(0.08), .clear],
                            startPoint: .leading, endPoint: .trailing
                        )
                        .frame(width: geo.size.width * 1.5)
                        .offset(x: phase * geo.size.width * 1.5)
                    }
                    .mask(content)
                )
                .onAppear {
                    withAnimation(.linear(duration: 1.25).repeatForever(autoreverses: false)) {
                        phase = 1
                    }
                }
        }
    }
}

/// A single rounded placeholder bar. A `nil` width fills the available space.
struct SkeletonBar: View {
    var width: CGFloat? = nil
    var height: CGFloat = 13

    var body: some View {
        RoundedRectangle(cornerRadius: 6, style: .continuous)
            .fill(Theme.secondary)
            .frame(width: width, height: height)
            .modifier(Shimmer())
    }
}

/// Placeholder for the daily content tabs (verse / surah / hadith) while they
/// fetch: an Arabic line (right-aligned), a couple of translation lines and the
/// source line — so the card keeps its shape instead of collapsing to a spinner.
struct DailyContentSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 11) {
            SkeletonBar(height: 18)
            HStack { Spacer(minLength: 0); SkeletonBar(width: 210, height: 18) }
            SkeletonBar(height: 13)
            SkeletonBar(height: 13)
            SkeletonBar(width: 170, height: 13)
            SkeletonBar(width: 120, height: 10).padding(.top, 3)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 2)
        .accessibilityElement()
        .accessibilityLabel(Text("Loading"))
    }
}

#Preview {
    ZStack { Theme.background.ignoresSafeArea(); DailyContentSkeleton().padding() }
        .preferredColorScheme(.dark)
}
