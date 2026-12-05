import Foundation
import AVFoundation

/// Plays the athan (and the short dua afterwards) through the bundled MP3s,
/// mirroring the desktop's in-process athan player. Uses the `.playback`
/// audio-session category so the call to prayer is heard even when the ringer
/// is on silent, and resumes other audio when it finishes.
///
/// Playback is foreground-only: it is triggered from the view model's
/// per-second tick, which iOS pauses while the app is backgrounded. Reminders
/// for the closed-app case are handled separately by `NotificationScheduler`.
@MainActor
final class AthanPlayer: NSObject, ObservableObject {
    /// Whether an athan (or its following dua) is currently playing.
    @Published private(set) var isPlaying = false
    /// The reciter id currently sounding, for the UI to reflect.
    @Published private(set) var nowPlayingReciter: String?

    private var player: AVAudioPlayer?
    /// Queued sources to play after the current one (the dua after the athan).
    private var queue: [URL] = []
    private var activatedSession = false

    /// Play the athan for the given reciter, then the dua, unless `withDua`
    /// is false (used for the Settings preview). A `none` reciter is ignored.
    /// A custom (user-uploaded) reciter plays its own recording with no dua —
    /// the user's file is their complete athan.
    func play(reciterID: String, withDua: Bool = true) {
        let athanURL: URL?
        let appendDua: Bool
        if let custom = CustomReciterStore.shared.audioURL(for: reciterID) {
            athanURL = custom
            appendDua = false
        } else if let stem = ReciterCatalog.audioFileStem(reciterID) {
            athanURL = Self.bundledURL(stem)
            appendDua = withDua
        } else {
            return
        }
        guard let athan = athanURL else { return }
        var sources = [athan]
        if appendDua, let dua = Self.bundledURL("dua-after-athan") { sources.append(dua) }
        nowPlayingReciter = reciterID
        start(sources)
    }

    /// A short preview from Settings: the athan only, no dua.
    func preview(reciterID: String) {
        play(reciterID: reciterID, withDua: false)
    }

    /// Stop immediately and clear the queue.
    func stop() {
        queue = []
        player?.stop()
        player = nil
        isPlaying = false
        nowPlayingReciter = nil
        deactivateSession()
    }

    // MARK: Internals

    private func start(_ sources: [URL]) {
        guard let first = sources.first else { return }
        queue = Array(sources.dropFirst())
        activateSession()
        playURL(first)
    }

    private func playURL(_ url: URL) {
        do {
            let p = try AVAudioPlayer(contentsOf: url)
            p.delegate = self
            p.prepareToPlay()
            p.play()
            player = p
            isPlaying = true
        } catch {
            // A missing or unreadable file should not crash playback; just stop.
            stop()
        }
    }

    private func activateSession() {
        guard !activatedSession else { return }
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .default, options: [])
        try? session.setActive(true)
        activatedSession = true
    }

    private func deactivateSession() {
        guard activatedSession else { return }
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        activatedSession = false
    }

    /// A bundled audio file URL, if present (the MP3s are gitignored and may be
    /// absent on a fresh clone until `ios/scripts/copy-audio.sh` runs).
    private static func bundledURL(_ stem: String) -> URL? {
        Bundle.main.url(forResource: stem, withExtension: "mp3")
    }
}

extension AthanPlayer: AVAudioPlayerDelegate {
    nonisolated func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        Task { @MainActor in
            guard !queue.isEmpty else { stop(); return }
            let next = queue.removeFirst()
            playURL(next)
        }
    }
}
