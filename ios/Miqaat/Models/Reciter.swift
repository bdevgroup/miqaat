import Foundation

/// A selectable athan reciter, mirroring the desktop `RECITERS`
/// (`client/src/types/index.ts`). The id doubles as the bundled audio file's
/// stem: `athan-<id>.mp3`. `none` disables athan playback.
struct Reciter: Identifiable, Equatable {
    let id: String
    let name: String
    let who: String
}

enum ReciterCatalog {
    /// The id used to turn athan off.
    static let noneID = "none"
    /// The default reciter (matches the desktop default).
    static let defaultID = "makkah"

    static let reciters: [Reciter] = [
        .init(id: "makkah", name: "Makkah · Al-Haram", who: "Sheikh ʿAli Mulla"),
        .init(id: "madina", name: "Madina · An-Nabawi", who: "Sheikh Essam Bukhari"),
        .init(id: "alaqsa", name: "Al-Aqsa · Jerusalem", who: "Sheikh Abu Ikrima"),
        .init(id: "egypt", name: "Egypt · Cairo", who: "Sheikh Mahmoud Abd al-Hakam"),
        .init(id: noneID, name: "No Athan", who: ""),
    ]

    /// Display name for a reciter id.
    static func name(_ id: String) -> String {
        reciters.first { $0.id == id }?.name ?? "Makkah · Al-Haram"
    }

    /// The bundled audio file stem for a reciter id, or `nil` for `none`.
    static func audioFileStem(_ id: String) -> String? {
        guard id != noneID, reciters.contains(where: { $0.id == id }) else { return nil }
        return "athan-\(id)"
    }
}
