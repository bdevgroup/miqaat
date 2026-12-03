import Adhan

/// Port of the desktop canonical `paramsForAladhanMethod` + override logic
/// (`server/src/prayer-times/adhan-compute.ts`). The desktop uses adhan-js; this
/// uses the sibling Adhan Swift library (same authors, same algorithm). Kept a
/// one-to-one translation so results match the desktop and the Expo scaffold;
/// covered by the parity tests in MiqaatTests.
enum AdhanMapping {
    /// Build Adhan `CalculationParameters` for the given settings.
    static func parameters(for settings: CalculationSettings) -> CalculationParameters {
        var params = base(for: settings.method)

        // Custom angles / interval apply only to the Custom method (0).
        if settings.method == 0 {
            if let fajr = settings.customFajrAngle { params.fajrAngle = fajr }
            if let isha = settings.customIshaAngle { params.ishaAngle = isha }
            if let interval = settings.customIshaInterval, interval > 0 {
                params.ishaInterval = interval
            }
        }

        params.madhab = settings.madhab == 1 ? .hanafi : .shafi

        // Match the desktop canonical exactly. adhan-js defaults
        // highLatitudeRule to MiddleOfTheNight; Adhan Swift leaves it nil and
        // falls back to `.recommended(for:)`, which picks seventhOfTheNight above
        // 48 deg latitude. Pinning MiddleOfTheNight keeps iOS Fajr/Isha identical
        // to the desktop and Expo for high-latitude cities (London, etc.).
        params.highLatitudeRule = .middleOfTheNight
        return params
    }

    private static func base(for method: Int) -> CalculationParameters {
        switch method {
        case 0: return CalculationMethod.other.params
        case 1: return CalculationMethod.karachi.params
        case 2: return CalculationMethod.northAmerica.params
        case 3: return CalculationMethod.muslimWorldLeague.params
        case 4: return CalculationMethod.ummAlQura.params
        case 5: return CalculationMethod.egyptian.params
        case 7:
            // Shia Ithna-Ashari / Leva Institute (Qum): fajr 16, isha 14, maghrib 4.
            var p = CalculationMethod.other.params
            p.fajrAngle = 16
            p.ishaAngle = 14
            p.maghribAngle = 4
            return p
        case 8: return CalculationMethod.dubai.params
        case 9: return CalculationMethod.kuwait.params
        case 10: return CalculationMethod.qatar.params
        case 11: return CalculationMethod.singapore.params
        case 12: return CalculationMethod.tehran.params
        case 13: return CalculationMethod.turkey.params
        case 15: return CalculationMethod.moonsightingCommittee.params
        default: return CalculationMethod.muslimWorldLeague.params
        }
    }
}
