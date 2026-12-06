import SwiftUI

/// Live-radio tab: a list of long-running Qur'an streams. Tapping a stream
/// station plays it in-app (tap again to stop); the external-only station
/// (Assadissa) opens in the system browser. Mirrors the desktop `RadioPlayer`
/// card — passive listening, never fired at prayer time.
struct RadioView: View {
    @EnvironmentObject private var i18n: I18n
    @Environment(\.openURL) private var openURL
    @StateObject private var player = RadioPlayer()
    @AppStorage("radio_station") private var selectedID = RadioCatalog.defaultID

    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header
                    VStack(spacing: 10) {
                        ForEach(RadioCatalog.stations) { station in
                            stationRow(station)
                        }
                    }
                    note
                }
                .padding(20)
            }
        }
        .onDisappear { player.stop() }
    }

    private var header: some View {
        HStack(spacing: 8) {
            Image(systemName: "dot.radiowaves.left.and.right")
                .font(.system(size: 16))
                .foregroundStyle(Theme.primary)
            Text(i18n.t("radio.title"))
                .font(.title2.weight(.semibold))
                .foregroundStyle(Theme.ink)
            Spacer()
            if player.isPlaying {
                livePill
            }
        }
    }

    private func stationRow(_ station: RadioStation) -> some View {
        let active = player.isActive(station.id)
        let selected = selectedID == station.id
        return Button {
            selectedID = station.id
            if let url = station.externalURL {
                openURL(url)
            } else {
                player.toggle(station)
            }
        } label: {
            HStack(spacing: 14) {
                controlIcon(station: station, active: active)
                    .frame(width: 30)
                VStack(alignment: .leading, spacing: 2) {
                    Text(station.name(for: i18n.lang))
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(Theme.ink)
                    if !station.who(for: i18n.lang).isEmpty {
                        Text(station.who(for: i18n.lang))
                            .font(.caption)
                            .foregroundStyle(Theme.muted)
                    }
                }
                Spacer(minLength: 8)
                if station.isExternal {
                    Image(systemName: "arrow.up.forward.square")
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.muted)
                } else if active && player.isPlaying {
                    livePill
                }
            }
            .padding(14)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(active ? Theme.primary.opacity(0.12) : Theme.card)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(active || selected ? Theme.primary.opacity(0.5) : Theme.border, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private func controlIcon(station: RadioStation, active: Bool) -> some View {
        if station.isExternal {
            Image(systemName: "arrow.up.forward.app")
                .font(.system(size: 20))
                .foregroundStyle(Theme.primary)
        } else if active && player.isBuffering {
            ProgressView().controlSize(.small)
        } else if active && player.isPlaying {
            Image(systemName: "stop.circle.fill")
                .font(.system(size: 24))
                .foregroundStyle(Theme.primary)
        } else {
            Image(systemName: "play.circle.fill")
                .font(.system(size: 24))
                .foregroundStyle(Theme.primary)
        }
    }

    private var livePill: some View {
        HStack(spacing: 5) {
            Circle().fill(Theme.primary).frame(width: 6, height: 6)
            Text(i18n.t("radio.live").uppercased())
                .font(.system(size: 9, weight: .semibold, design: .monospaced))
                .tracking(1.5)
                .foregroundStyle(Theme.primary)
        }
    }

    private var note: some View {
        let external = RadioCatalog.station(selectedID)?.isExternal ?? false
        return Text(i18n.t(external ? "radio.note.external" : "radio.note"))
            .font(.caption)
            .foregroundStyle(Theme.muted)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.top, 4)
    }
}

#Preview {
    RadioView()
        .environmentObject(I18n())
        .preferredColorScheme(.dark)
}
