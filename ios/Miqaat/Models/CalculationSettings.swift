import Foundation

/// Calculation configuration, mirroring the desktop `ComputeOptions`
/// (`server/src/prayer-times/adhan-compute.ts`).
struct CalculationSettings: Equatable {
    /// Aladhan calculation-method id. See https://aladhan.com/calculation-methods
    var method: Int
    /// 0 = Shafi/Maliki/Hanbali, 1 = Hanafi.
    var madhab: Int
    /// Custom twilight angles, applied only when `method == 0`.
    var customFajrAngle: Double?
    var customIshaAngle: Double?
    /// If > 0, a fixed number of minutes after Maghrib for Isha (overrides angle).
    var customIshaInterval: Int?

    init(
        method: Int = 3,
        madhab: Int = 0,
        customFajrAngle: Double? = nil,
        customIshaAngle: Double? = nil,
        customIshaInterval: Int? = nil
    ) {
        self.method = method
        self.madhab = madhab
        self.customFajrAngle = customFajrAngle
        self.customIshaAngle = customIshaAngle
        self.customIshaInterval = customIshaInterval
    }

    /// Muslim World League, Shafi — the desktop default.
    static let `default` = CalculationSettings()
}
