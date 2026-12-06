import Foundation

/// A user-uploaded athan recording — the iOS counterpart of the desktop's
/// custom reciters (`server/src/custom-reciters`). The original audio lives in
/// `Documents/custom-athans/` (played in-app by `AthanPlayer`), and — when it
/// could be converted — a ≤30s Linear-PCM CAF lives in `Library/Sounds/` for
/// the closed-app prayer alert (`UNNotificationSound` only plays short PCM
/// clips from the bundle or that folder). Only this metadata is persisted
/// (JSON in `UserDefaults`); the audio itself stays on disk.
struct CustomReciter: Identifiable, Codable, Equatable {
    /// `custom:<uuid>`; also the stem of the on-disk files. The `custom:`
    /// prefix keeps it from ever colliding with a bundled reciter id.
    let id: String
    var name: String
    /// Filename under `Documents/custom-athans/` (keeps the picked extension).
    let audioFile: String
    /// Filename under `Library/Sounds/`, or `nil` when the clip could not be
    /// made (the closed-app alert then falls back to the default sound).
    var notifSound: String?

    static let idPrefix = "custom:"
    static func isCustom(_ reciterID: String) -> Bool { reciterID.hasPrefix(idPrefix) }
}

/// Owns the user's custom athans: persistence, the on-disk files, and the
/// lookups the player and the notification scheduler need. A single shared
/// instance so `AthanPlayer` and the view model can resolve a custom id
/// without threading the store through every call.
@MainActor
final class CustomReciterStore: ObservableObject {
    static let shared = CustomReciterStore()

    @Published private(set) var reciters: [CustomReciter] = []

    private static let key = "custom_reciters"
    private let fm = FileManager.default

    init() { reciters = Self.load() }

    // MARK: Lookup

    func reciter(for id: String) -> CustomReciter? { reciters.first { $0.id == id } }

    /// The raw display name (no ★), or `nil` if the id isn't a known custom one.
    func displayName(for id: String) -> String? { reciter(for: id)?.name }

    /// The playable audio URL for a custom reciter id, if the file still exists.
    func audioURL(for id: String) -> URL? {
        guard let r = reciter(for: id) else { return nil }
        let url = Self.audioDir.appendingPathComponent(r.audioFile)
        return fm.fileExists(atPath: url.path) ? url : nil
    }

    /// The `Library/Sounds/` filename for the closed-app notification sound, if
    /// a converted clip exists. Passed to `UNNotificationSound(named:)`.
    func notifSoundName(for id: String) -> String? {
        guard let r = reciter(for: id), let sound = r.notifSound,
              fm.fileExists(atPath: Self.soundsDir.appendingPathComponent(sound).path)
        else { return nil }
        return sound
    }

    // MARK: Mutations

    /// Import a picked audio file: copy the original into Documents, best-effort
    /// make a notification-legal CAF, add the reciter, and return its new id.
    /// Throws only if the original can't be read/copied — a failed CAF just
    /// leaves `notifSound` nil (closed-app alert uses the default sound).
    func add(name rawName: String, from source: URL) async throws -> String {
        let uuid = UUID().uuidString
        let id = CustomReciter.idPrefix + uuid
        try Self.ensureDir(Self.audioDir)

        let ext = source.pathExtension.isEmpty ? "mp3" : source.pathExtension
        let audioFile = "\(uuid).\(ext)"
        let dest = Self.audioDir.appendingPathComponent(audioFile)
        try? fm.removeItem(at: dest)
        try fm.copyItem(at: source, to: dest)

        var notifSound: String?
        do {
            try Self.ensureDir(Self.soundsDir)
            let soundFile = "\(uuid)-notif.caf"
            try await AthanConverter.makeNotificationCAF(
                from: dest, to: Self.soundsDir.appendingPathComponent(soundFile)
            )
            notifSound = soundFile
        } catch {
            notifSound = nil
        }

        let trimmed = rawName.trimmingCharacters(in: .whitespacesAndNewlines)
        reciters.append(CustomReciter(
            id: id, name: trimmed.isEmpty ? "Athan" : trimmed,
            audioFile: audioFile, notifSound: notifSound
        ))
        save()
        return id
    }

    func remove(_ id: String) {
        guard let r = reciter(for: id) else { return }
        try? fm.removeItem(at: Self.audioDir.appendingPathComponent(r.audioFile))
        if let s = r.notifSound {
            try? fm.removeItem(at: Self.soundsDir.appendingPathComponent(s))
        }
        reciters.removeAll { $0.id == id }
        save()
    }

    // MARK: Persistence

    private func save() {
        guard let data = try? JSONEncoder().encode(reciters) else { return }
        UserDefaults.standard.set(data, forKey: Self.key)
    }

    private static func load() -> [CustomReciter] {
        guard let data = UserDefaults.standard.data(forKey: key),
              let list = try? JSONDecoder().decode([CustomReciter].self, from: data)
        else { return [] }
        return list
    }

    // MARK: Paths

    static var audioDir: URL {
        fileBase(.documentDirectory).appendingPathComponent("custom-athans", isDirectory: true)
    }

    static var soundsDir: URL {
        fileBase(.libraryDirectory).appendingPathComponent("Sounds", isDirectory: true)
    }

    private static func fileBase(_ dir: FileManager.SearchPathDirectory) -> URL {
        FileManager.default.urls(for: dir, in: .userDomainMask)[0]
    }

    private static func ensureDir(_ url: URL) throws {
        try FileManager.default.createDirectory(at: url, withIntermediateDirectories: true)
    }
}
