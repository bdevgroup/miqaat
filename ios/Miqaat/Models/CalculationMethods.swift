import Foundation

/// A selectable calculation method, mirroring the desktop `CALCULATION_METHODS`
/// (`client/src/types/index.ts`). Ids are Aladhan method ids; the computation
/// for each is handled by `AdhanMapping` (parity-tested against the desktop).
struct CalculationMethodOption: Identifiable, Equatable {
    let id: Int
    let name: String
}

enum CalculationCatalog {
    static let customMethodID = 0

    static let methods: [CalculationMethodOption] = [
        .init(id: 3, name: "Muslim World League"),
        .init(id: 2, name: "Islamic Society of North America (ISNA)"),
        .init(id: 5, name: "Egyptian General Authority"),
        .init(id: 4, name: "Umm Al-Qura University, Makkah"),
        .init(id: 1, name: "University of Islamic Sciences, Karachi"),
        .init(id: 7, name: "Institute of Geophysics, Tehran"),
        .init(id: 8, name: "Gulf Region"),
        .init(id: 9, name: "Kuwait"),
        .init(id: 10, name: "Qatar"),
        .init(id: 11, name: "Majlis Ugama Islam Singapura"),
        .init(id: 12, name: "Union Organization Islamic de France"),
        .init(id: 13, name: "Diyanet İşleri Başkanlığı (Turkey)"),
        .init(id: 15, name: "Moonsighting Committee"),
        .init(id: customMethodID, name: "Custom — user-defined angles"),
    ]

    /// Display name for a method id.
    static func methodName(_ id: Int) -> String {
        methods.first { $0.id == id }?.name ?? "Muslim World League"
    }

    /// Madhab options. The Asr rule has only two outcomes (standard = 1x shadow,
    /// Hanafi = 2x), so Maliki/Hanbali fold into the standard option.
    struct MadhabOption: Identifiable, Equatable {
        let id: Int
        let name: String
        let note: String
    }

    static let madhabs: [MadhabOption] = [
        .init(id: 0, name: "Shafi, Maliki, Hanbali", note: "Shadow length 1x object"),
        .init(id: 1, name: "Hanafi", note: "Shadow length 2x object"),
    ]

    static func madhabName(_ id: Int) -> String {
        madhabs.first { $0.id == id }?.name ?? "Shafi, Maliki, Hanbali"
    }
}
