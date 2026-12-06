import WidgetKit
import SwiftUI

/// The Miqāt home-screen widgets. One widget with a small and a medium size,
/// showing the next prayer (with a live countdown) and the day's prayer times,
/// computed on device from the location + settings the app shares via the App
/// Group, localised and laid out for the app's language.
@main
struct MiqaatWidgetBundle: WidgetBundle {
    var body: some Widget {
        NextPrayerWidget()
    }
}

struct NextPrayerWidget: Widget {
    private let kind = "MiqaatNextPrayer"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: PrayerProvider()) { entry in
            NextPrayerWidgetView(entry: entry)
        }
        .configurationDisplayName("Next prayer")
        .description("The next prayer, a live countdown, and today's prayer times.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

/// Routes each widget family to its view.
struct NextPrayerWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: PrayerEntry

    var body: some View {
        switch family {
        case .systemSmall: NextPrayerSmall(entry: entry)
        default:           NextPrayerMedium(entry: entry)
        }
    }
}
