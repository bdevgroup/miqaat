import Foundation
import AVFoundation
import Combine

/// Plays a live radio stream in-app with AVPlayer. One station at a time;
/// strictly user-initiated (the radio never fires at prayer time). Configures
/// the audio session for `.playback` so it keeps going with the silent switch
/// on and, with the `audio` background mode, when the app is backgrounded.
///
/// External stations (Assadissa) aren't handled here — the view opens their
/// `externalURL` in the system browser, since AVPlayer can't play their
/// WAF/HLS-protected stream inline.
@MainActor
final class RadioPlayer: ObservableObject {
    /// The station currently loaded (playing or buffering), or nil when stopped.
    @Published private(set) var currentStationID: String?
    /// True while the stream is connecting/rebuffering (no audio yet).
    @Published private(set) var isBuffering = false
    /// True once audio is actually flowing.
    @Published private(set) var isPlaying = false

    private var player: AVPlayer?
    private var statusObservation: NSKeyValueObservation?

    func isActive(_ stationID: String) -> Bool { currentStationID == stationID }

    /// Start (or restart) a station's stream. No-op for a station without a
    /// direct stream URL.
    func play(_ station: RadioStation) {
        guard let url = station.streamURL else { return }
        stop()

        configureSession()

        let item = AVPlayerItem(url: url)
        let player = AVPlayer(playerItem: item)
        player.automaticallyWaitsToMinimizeStalling = true
        self.player = player
        currentStationID = station.id
        isBuffering = true
        isPlaying = false

        // Track real playback vs buffering from the player's time-control status.
        statusObservation = player.observe(\.timeControlStatus, options: [.new, .initial]) { [weak self] player, _ in
            Task { @MainActor in
                guard let self, self.player === player else { return }
                switch player.timeControlStatus {
                case .playing:
                    self.isBuffering = false
                    self.isPlaying = true
                case .waitingToPlayAtSpecifiedRate:
                    self.isBuffering = true
                    self.isPlaying = false
                case .paused:
                    self.isPlaying = false
                @unknown default:
                    break
                }
            }
        }

        player.play()
    }

    func stop() {
        statusObservation?.invalidate()
        statusObservation = nil
        player?.pause()
        player = nil
        currentStationID = nil
        isBuffering = false
        isPlaying = false
        deactivateSession()
    }

    func toggle(_ station: RadioStation) {
        if currentStationID == station.id { stop() } else { play(station) }
    }

    // MARK: Audio session

    private func configureSession() {
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .default)
        try? session.setActive(true)
    }

    private func deactivateSession() {
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }
}
