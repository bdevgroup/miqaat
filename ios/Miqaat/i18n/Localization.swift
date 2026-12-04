import SwiftUI

/// The four app languages, mirroring the desktop `LANGS`. Arabic and Urdu are
/// right-to-left.
enum AppLang: String, CaseIterable, Identifiable {
    case en, fr, ar, ur

    var id: String { rawValue }
    var native: String {
        switch self {
        case .en: return "English"
        case .fr: return "Français"
        case .ar: return "العربية"
        case .ur: return "اردو"
        }
    }
    var isRTL: Bool { self == .ar || self == .ur }
    var locale: Locale { Locale(identifier: rawValue) }
}

/// App-wide localisation, mirroring the desktop `useI18n`. Strings are copied
/// verbatim from the desktop `dict.ts` where a key exists; a value missing in
/// the current language falls back to English, exactly as the desktop's
/// `translate` does for incomplete Urdu coverage. The choice persists and
/// drives both the text and the layout direction.
@MainActor
final class I18n: ObservableObject {
    @Published private(set) var lang: AppLang

    private static let key = "language"

    init() { lang = Self.initialLanguage() }

    /// Localised string for a key; falls back to English, then the key itself.
    func t(_ key: String) -> String { Strings.t(key, lang) }

    func setLang(_ l: AppLang) {
        guard l != lang else { return }
        lang = l
        UserDefaults.standard.set(l.rawValue, forKey: Self.key)
        WidgetBridge.updateLanguage(l.rawValue)
    }

    var layoutDirection: LayoutDirection { lang.isRTL ? .rightToLeft : .leftToRight }
    var locale: Locale { lang.locale }

    private static func initialLanguage() -> AppLang {
        if let saved = UserDefaults.standard.string(forKey: key),
           let l = AppLang(rawValue: saved) { return l }
        let device = Locale.preferredLanguages.first
            .flatMap { Locale(identifier: $0).language.languageCode?.identifier } ?? "en"
        return AppLang(rawValue: device) ?? .en
    }
}

/// The curated string table. Keys and values match the desktop `dict.ts`
/// one-to-one where they exist; a handful of iOS-only strings add English (and
/// French/Arabic where unambiguous) and fall back to English otherwise.
enum Strings {
    /// Stateless lookup used by both `I18n` and the widget extension: the value
    /// for `lang`, falling back to English, then the key itself.
    static func t(_ key: String, _ lang: AppLang) -> String {
        let entry = table[key]
        return entry?[lang] ?? entry?[.en] ?? key
    }

    static let table: [String: [AppLang: String]] = [
        // Prayers (dict: prayer.*)
        "prayer.fajr":    [.en: "Fajr",    .fr: "Fajr",    .ar: "الفجر",  .ur: "فجر"],
        "prayer.sunrise": [.en: "Sunrise", .fr: "Lever",   .ar: "الشروق", .ur: "طلوعِ آفتاب"],
        "prayer.dhuhr":   [.en: "Dhuhr",   .fr: "Dhouhr",  .ar: "الظهر",  .ur: "ظہر"],
        "prayer.asr":     [.en: "Asr",     .fr: "Asr",     .ar: "العصر",  .ur: "عصر"],
        "prayer.maghrib": [.en: "Maghrib", .fr: "Maghrib", .ar: "المغرب", .ur: "مغرب"],
        "prayer.isha":    [.en: "Isha",    .fr: "Isha",    .ar: "العشاء", .ur: "عشاء"],
        "prayer.jumuah":  [.en: "Jumu’ah", .fr: "Joumou’a", .ar: "الجمعة", .ur: "جمعہ"],

        // Solar phases (dict: phase.*)
        "phase.night":     [.en: "Night",     .fr: "Nuit",       .ar: "الليل"],
        "phase.predawn":   [.en: "Predawn",   .fr: "Aube",       .ar: "قبل الفجر"],
        "phase.morning":   [.en: "Morning",   .fr: "Matin",      .ar: "الصباح"],
        "phase.midday":    [.en: "Midday",    .fr: "Mi-journée", .ar: "الظهيرة"],
        "phase.afternoon": [.en: "Afternoon", .fr: "Après-midi", .ar: "بعد الظهر"],
        "phase.dusk":      [.en: "Dusk",      .fr: "Crépuscule", .ar: "الغسق"],
        "phase.evening":   [.en: "Evening",   .fr: "Soir",       .ar: "المساء"],

        // Hero + grid (dict: ui.*)
        "ui.next":   [.en: "Next",   .fr: "Suivante", .ar: "التالية", .ur: "اگلی"],
        "ui.passed": [.en: "Passed", .fr: "Passée",   .ar: "مرت",     .ur: "گزر گئی"],
        "ui.in":     [.en: "in",     .fr: "dans",     .ar: "خلال",    .ur: "میں"],
        "ui.at":     [.en: "at",     .fr: "à",        .ar: "في",      .ur: "بوقت"],

        // Tabs
        "tab.home":  [.en: "Home",  .fr: "Accueil", .ar: "الرئيسية", .ur: "ہوم"],
        "tab.qibla": [.en: "Qibla", .fr: "Qibla",   .ar: "القبلة",   .ur: "قبلہ"],

        // Qibla (dict: qibla.*)
        "qibla.title":        [.en: "Qibla",     .fr: "Qibla",       .ar: "القبلة"],
        "qibla.to_makkah":    [.en: "to Makkah", .fr: "vers La Mecque", .ar: "إلى مكة"],
        "qibla.live":         [.en: "Live",      .fr: "En direct",   .ar: "مباشر"],
        "qibla.you":          [.en: "You",       .fr: "Vous",        .ar: "أنت"],
        "qibla.makkah":       [.en: "Makkah",    .fr: "La Mecque",   .ar: "مكة"],
        "qibla.from_north":   [.en: "from north", .fr: "depuis le nord", .ar: "من الشمال"],
        "qibla.great_circle": [.en: "Great-circle direction", .fr: "Direction orthodromique", .ar: "اتجاه الدائرة العظمى"],
        "qibla.to_kaaba":     [.en: "to the Kaaba", .fr: "vers la Kaaba", .ar: "إلى الكعبة"],

        // Settings (dict: ui.settings, settings.*)
        "settings.title":        [.en: "Settings", .fr: "Paramètres", .ar: "الإعدادات"],
        "settings.done":         [.en: "Done",     .fr: "Terminé",    .ar: "تم"],
        "section.location":      [.en: "Location",    .fr: "Localisation", .ar: "الموقع", .ur: "مقام"],
        "section.calculation":   [.en: "Calculation", .fr: "Calcul",       .ar: "الحساب"],
        "section.athan":         [.en: "Athan",       .fr: "Athan",        .ar: "الأذان"],
        "section.language":      [.en: "Language",    .fr: "Langue",       .ar: "اللغة"],
        "loc.pinned":            [.en: "Pinned city",       .fr: "Ville épinglée",  .ar: "مدينة مثبّتة"],
        "loc.using_gps":         [.en: "Using your location", .fr: "Position actuelle", .ar: "موقعك الحالي"],
        "loc.use_mine":          [.en: "Use my location",   .fr: "Utiliser ma position", .ar: "استخدم موقعي"],
        "loc.search":            [.en: "Search for a city", .fr: "Rechercher une ville", .ar: "ابحث عن مدينة"],
        "loc.quick_pick":        [.en: "Quick pick",        .fr: "Choix rapide",    .ar: "اختيار سريع"],
        "settings.method":       [.en: "Method", .fr: "Méthode", .ar: "الطريقة"],
        "settings.madhab":       [.en: "Madhab", .fr: "Madhab",  .ar: "المذهب"],
        "settings.custom_angles":     [.en: "Custom angles",  .fr: "Angles personnalisés", .ar: "زوايا مخصصة"],
        "settings.custom_fajr_angle": [.en: "Fajr angle",     .fr: "Angle du Fajr",  .ar: "زاوية الفجر"],
        "settings.custom_isha_angle": [.en: "Isha angle",     .fr: "Angle du Isha",  .ar: "زاوية العشاء"],
        "settings.version":           [.en: "Version", .fr: "Version", .ar: "الإصدار", .ur: "ورژن"],

        // Athan section
        "athan.reciter":      [.en: "Reciter",       .fr: "Récitateur", .ar: "المُقرئ"],
        "athan.preview":      [.en: "Preview athan", .fr: "Écouter l’athan", .ar: "معاينة الأذان"],
        "athan.stop_preview": [.en: "Stop preview",  .fr: "Arrêter",    .ar: "إيقاف"],
        "athan.none":         [.en: "No Athan",      .fr: "Sans athan", .ar: "بدون أذان"],
        "athan.hint.on":      [.en: "The athan plays when a prayer time arrives while the app is open."],
        "athan.hint.off":     [.en: "No athan will play at prayer times."],

        // Verse of the day (dict: content.*, jumuah.kahf.title)
        "verse.title":   [.en: "Verse of the day", .fr: "Verset du jour", .ar: "آية اليوم"],
        "verse.surah":   [.en: "Surah Al-Kahf", .fr: "Sourate Al-Kahf", .ar: "سورة الكهف"],
        "content.source":  [.en: "Source",   .fr: "Source",      .ar: "المصدر", .ur: "ماخذ"],
        "content.loading": [.en: "Loading today’s verse…", .fr: "Chargement du verset…", .ar: "جارٍ تحميل الآية…", .ur: "لوڈ ہو رہا ہے…"],
        "content.error": [
            .en: "Could not load this. Check your connection and try again.",
            .fr: "Impossible de charger. Vérifiez votre connexion et réessayez.",
            .ar: "تعذّر التحميل. تحقّق من اتصالك وحاول مرة أخرى.",
            .ur: "یہ لوڈ نہیں ہو سکا۔ اپنا کنکشن چیک کریں اور دوبارہ کوشش کریں۔",
        ],
        "content.retry": [.en: "Try again", .fr: "Réessayer", .ar: "إعادة المحاولة", .ur: "دوبارہ کوشش کریں"],

        // Hijri card
        "hijri.ah": [.en: "AH", .fr: "AH", .ar: "هـ", .ur: "ھ"],

        // Header hints
        "home.loc_off":   [.en: "Location off — showing Mecca. Enable it in Settings for local times."],
        "home.notif_off": [.en: "Notifications are off in Settings — tap the bell to open them."],
    ]
}
