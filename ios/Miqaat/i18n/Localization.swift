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

    /// The persisted language choice (the "language" default), falling back to
    /// the device language, then English. Shared by the app, the widget bridge
    /// and the notification scheduler so they all speak the same language —
    /// including notifications booked while the app is closed.
    static var current: AppLang {
        if let saved = UserDefaults.standard.string(forKey: "language"),
           let l = AppLang(rawValue: saved) { return l }
        let device = Locale.preferredLanguages.first
            .flatMap { Locale(identifier: $0).language.languageCode?.identifier } ?? "en"
        return AppLang(rawValue: device) ?? .en
    }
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

    private static func initialLanguage() -> AppLang { AppLang.current }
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
        "tab.radio": [.en: "Radio", .fr: "Radio",   .ar: "الراديو",  .ur: "ریڈیو"],

        // Live radio (dict: radio.*, ui.play/ui.stop)
        "radio.title":         [.en: "Live radio",      .fr: "Radio en direct",          .ar: "الراديو المباشر", .ur: "لائیو ریڈیو"],
        "radio.live":          [.en: "Live",            .fr: "Direct",                   .ar: "مباشر",           .ur: "لائیو"],
        "radio.open_external": [.en: "Open in browser", .fr: "Ouvrir dans le navigateur", .ar: "افتح في المتصفّح", .ur: "براؤزر میں کھولیں"],
        "ui.play":             [.en: "Play",            .fr: "Lire",                     .ar: "تشغيل",           .ur: "چلائیں"],
        "ui.stop":             [.en: "Stop",            .fr: "Arrêter",                  .ar: "إيقاف",           .ur: "روکیں"],
        "radio.note": [
            .en: "Live radio is for passive listening. At prayer time, the local Athan reciter is played instead. Streams have no defined end and can't be chained with Dua.",
            .fr: "La radio en direct est pour l’écoute passive. À l’heure de la prière, le récitateur local est joué à la place. Les flux n’ont pas de fin définie.",
            .ar: "راديو مباشر للاستماع في الخلفية؛ يتم الانتقال إلى المقرئ المحلي تلقائياً عند حلول وقت الصلاة. علماً بأن البث المباشر مستمر دون نهاية محددة.",
            .ur: "لائیو ریڈیو غیر فعال سماعت کے لیے ہے۔ نماز کے وقت اس کی جگہ مقامی اذان چلتی ہے، اسٹریم کا کوئی مقررہ اختتام نہیں اور اسے دعا کے ساتھ نہیں جوڑا جا سکتا۔",
        ],
        "radio.note.external": [
            .en: "This station plays in your system browser because its stream is protected (HLS + WAF). Miqāt keeps running in the background.",
            .fr: "Cette station s’ouvre dans votre navigateur car son flux est protégé (HLS + WAF). Miqāt continue de fonctionner en arrière-plan.",
            .ar: "هذه المحطة تفتح في متصفّحك لأن بثّها محميّ (HLS + جدار حماية). يستمر ميقات في العمل في الخلفية.",
            .ur: "یہ اسٹیشن آپ کے براؤزر میں چلتا ہے کیونکہ اس کی اسٹریم محفوظ ہے (HLS + WAF)۔ مِیقات پس منظر میں چلتا رہتا ہے۔",
        ],

        // Qibla (dict: qibla.*)
        "qibla.title":        [.en: "Qibla",     .fr: "Qibla",       .ar: "القبلة"],
        "qibla.to_makkah":    [.en: "to Makkah", .fr: "vers La Mecque", .ar: "إلى مكة"],
        "qibla.live":         [.en: "Live",      .fr: "En direct",   .ar: "مباشر"],
        "qibla.you":          [.en: "You",       .fr: "Vous",        .ar: "أنت"],
        "qibla.makkah":       [.en: "Makkah",    .fr: "La Mecque",   .ar: "مكة"],
        "qibla.from_north":   [.en: "from north", .fr: "depuis le nord", .ar: "من الشمال"],
        "qibla.great_circle": [.en: "Great-circle direction", .fr: "Direction orthodromique", .ar: "اتجاه الدائرة العظمى"],
        "qibla.to_kaaba":     [.en: "to the Kaaba", .fr: "vers la Kaaba", .ar: "إلى الكعبة"],
        // AR Qibla
        "qibla.kaaba_label":  [.en: "Kaaba", .fr: "Kaaba", .ar: "الكعبة", .ur: "کعبہ"],
        "qibla.show_map":     [.en: "Map", .fr: "Carte", .ar: "الخريطة", .ur: "نقشہ"],
        "qibla.show_ar":      [.en: "AR", .fr: "AR", .ar: "الواقع", .ur: "اے آر"],
        "qibla.ar.aligned":   [.en: "Facing the Qibla", .fr: "Face à la Qibla", .ar: "في اتجاه القبلة", .ur: "قبلہ کی سمت"],
        "qibla.ar.turn_left": [.en: "Turn left", .fr: "Tournez à gauche", .ar: "استدر يسارًا", .ur: "بائیں مڑیں"],
        "qibla.ar.turn_right": [.en: "Turn right", .fr: "Tournez à droite", .ar: "استدر يمينًا", .ur: "دائیں مڑیں"],
        "qibla.ar.search":    [.en: "Move your phone around to find the Qibla",
                               .fr: "Balayez avec votre téléphone pour trouver la Qibla",
                               .ar: "حرّك هاتفك للعثور على القبلة",
                               .ur: "قبلہ تلاش کرنے کے لیے فون گھمائیں"],
        "qibla.ar.calibrating": [.en: "Move your phone slowly to start",
                               .fr: "Déplacez lentement votre téléphone pour commencer",
                               .ar: "حرّك هاتفك ببطء للبدء",
                               .ur: "آغاز کے لیے فون آہستہ حرکت دیں"],
        "qibla.ar.camera_prompt": [.en: "Allow camera access to point you to the Kaaba in augmented reality.",
                               .fr: "Autorisez la caméra pour vous orienter vers la Kaaba en réalité augmentée.",
                               .ar: "اسمح بالوصول إلى الكاميرا لتوجيهك نحو الكعبة بالواقع المعزّز.",
                               .ur: "کیمرے تک رسائی کی اجازت دیں تاکہ اے آر میں کعبہ کی سمت دکھائی جا سکے۔"],
        "qibla.ar.allow_camera": [.en: "Allow camera", .fr: "Autoriser la caméra", .ar: "السماح للكاميرا", .ur: "کیمرے کی اجازت دیں"],
        "qibla.ar.settings":  [.en: "Settings", .fr: "Réglages", .ar: "الإعدادات", .ur: "سیٹنگز"],
        "qibla.ar.use_map":   [.en: "Use the map instead", .fr: "Utiliser plutôt la carte", .ar: "استخدم الخريطة بدلًا من ذلك", .ur: "اس کے بجائے نقشہ استعمال کریں"],
        "qibla.ar.denied":    [.en: "Camera access is off — showing the map. Enable the camera in Settings to use AR.",
                               .fr: "Accès caméra désactivé — carte affichée. Activez la caméra dans les Réglages pour l'AR.",
                               .ar: "الوصول إلى الكاميرا متوقّف — يتم عرض الخريطة. فعِّل الكاميرا من الإعدادات لاستخدام الواقع المعزّز.",
                               .ur: "کیمرہ بند ہے — نقشہ دکھایا جا رہا ہے۔ اے آر کے لیے سیٹنگز میں کیمرہ آن کریں۔"],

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

        // Per-prayer reciter overrides (mirrors the desktop reciter_<prayer>)
        "athan.per_prayer": [
            .en: "Per-prayer athan",
            .fr: "Athan par prière",
            .ar: "أذان لكل صلاة",
            .ur: "ہر نماز کی اذان",
        ],
        "athan.per_prayer.default": [
            .en: "Default",
            .fr: "Par défaut",
            .ar: "الافتراضي",
            .ur: "طے شدہ",
        ],

        // Custom athan (user-uploaded recordings; mirrors the desktop custom.* keys)
        "athan.custom.add": [
            .en: "Add custom Athan",
            .fr: "Ajouter un Athan",
            .ar: "إضافة أذان مخصّص",
            .ur: "اپنی اذان شامل کریں",
        ],
        "athan.custom.hint": [
            .en: "Add your own Athan recording. It appears in the reciter list with a ★. For closed-app alerts it's trimmed to 30 seconds.",
            .fr: "Ajoutez votre propre enregistrement d'Athan. Il apparaît dans la liste avec une ★. Pour les alertes hors application, il est réduit à 30 secondes.",
            .ar: "أضِف تسجيل أذان خاصًّا بك، يظهر في قائمة المقرئين مع ★. ولتنبيهات التطبيق وهو مغلق يُقتطع إلى ٣٠ ثانية.",
            .ur: "اپنی اذان کی ریکارڈنگ شامل کریں، یہ فہرست میں ★ کے ساتھ ظاہر ہوگی۔ بند ایپ کے الرٹ کے لیے اسے ۳۰ سیکنڈ تک محدود کیا جاتا ہے۔",
        ],
        "athan.custom.adding": [
            .en: "Adding…",
            .fr: "Ajout…",
            .ar: "جارٍ الإضافة…",
            .ur: "شامل کی جا رہی ہے…",
        ],
        "athan.custom.failed": [
            .en: "Couldn't add that audio file. Try a different one.",
            .fr: "Impossible d'ajouter ce fichier audio. Essayez-en un autre.",
            .ar: "تعذّر إضافة هذا الملف الصوتي. جرّب ملفًا آخر.",
            .ur: "یہ آڈیو فائل شامل نہیں ہو سکی۔ کوئی اور آزمائیں۔",
        ],
        "athan.custom.remove": [
            .en: "Remove",
            .fr: "Supprimer",
            .ar: "حذف",
            .ur: "ہٹائیں",
        ],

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

        // Surah of the day (dict: surahday.*)
        "surahday.title": [.en: "Surah of the day", .fr: "Sourate du jour", .ar: "سورة اليوم", .ur: "آج کی سورت"],
        "surahday.surah": [.en: "Surah", .fr: "Sourate", .ar: "سورة", .ur: "سورت"],

        // Hadith of the day (dict: hadith.ofday.*, hadith.grade)
        "hadith.ofday.title": [.en: "Hadith of the day", .fr: "Hadith du jour", .ar: "حديث اليوم", .ur: "آج کی حدیث"],
        "hadith.grade": [.en: "Grade", .fr: "Authenticité", .ar: "الدرجة", .ur: "درجہ"],

        // Support card (dict: support.*)
        "support.title": [.en: "Support", .fr: "Soutenir", .ar: "الدعم", .ur: "تعاون"],
        "support.desc": [
            .en: "Help fund Miqāt’s development, or get in touch about Zakat & Sadaqa.",
            .fr: "Aidez à financer le développement de Miqāt, ou contactez-nous au sujet de la Zakat et de la Sadaqa.",
            .ar: "ساعد في تمويل تطوير مِيقات، أو تواصل بشأن الزكاة والصدقة.",
            .ur: "مِیقات کی تیاری میں مالی تعاون کریں، یا زکوٰۃ و صدقہ کے بارے میں رابطہ کریں۔",
        ],
        "support.donate.title": [
            .en: "Support the developer",
            .fr: "Soutenir le développeur",
            .ar: "ادعم المطوّر",
            .ur: "ڈویلپر کا تعاون کریں",
        ],
        "support.donate.desc": [
            .en: "Optional one-time tip via PayPal. Pick any amount. Helps keep Miqāt updated and ad-free.",
            .fr: "Pourboire ponctuel via PayPal. Choisissez le montant. Aide à garder Miqāt à jour et sans publicité.",
            .ar: "إكرامية اختيارية لمرة واحدة عبر PayPal، اختر المبلغ. تساعد في تحديث مِيقات وإبقائه بلا إعلانات.",
            .ur: "PayPal کے ذریعے اختیاری یکبارگی تعاون، کوئی بھی رقم چنیں۔ مِیقات کو تازہ اور بغیر اشتہار رکھنے میں مدد دیتا ہے۔",
        ],
        "support.donate.cta": [
            .en: "Open PayPal",
            .fr: "Ouvrir PayPal",
            .ar: "فتح PayPal",
            .ur: "PayPal کھولیں",
        ],
        "support.zakat.title": [
            .en: "Zakat & Sadaqa inquiries",
            .fr: "Demandes Zakat & Sadaqa",
            .ar: "استفسارات الزكاة والصدقة",
            .ur: "زکوٰۃ و صدقہ کے سوالات",
        ],
        "support.zakat.desc": [
            .en: "For questions about Zakat or Sadaqa (calculation, recipients, local channels), please reach out by email.",
            .fr: "Pour toute question sur la Zakat ou la Sadaqa (calcul, bénéficiaires, canaux locaux), contactez-nous par e-mail.",
            .ar: "لأي سؤال حول الزكاة أو الصدقة (الحساب، المستحقّون، القنوات المحلية) راسلنا عبر البريد الإلكتروني.",
            .ur: "زکوٰۃ یا صدقہ کے بارے میں سوالات (حساب، مستحقین، مقامی ذرائع) کے لیے براہِ کرم ای میل کریں۔",
        ],
        "support.zakat.email_cta": [
            .en: "Send email",
            .fr: "Envoyer un e-mail",
            .ar: "إرسال بريد",
            .ur: "ای میل بھیجیں",
        ],
        "support.email_copied": [
            .en: "Email copied",
            .fr: "E-mail copié",
            .ar: "تم نسخ البريد",
            .ur: "ای میل کاپی ہو گیا",
        ],

        // Onboarding (first launch: language / madhab / location)
        "onboarding.welcome.title": [
            .en: "Welcome to Miqāt", .fr: "Bienvenue sur Miqāt", .ar: "مرحبًا بك في مِيقات", .ur: "مِیقات میں خوش آمدید",
        ],
        "onboarding.welcome.subtitle": [
            .en: "Accurate prayer times, Qibla and daily content: let's set it up.",
            .fr: "Horaires de prière précis, Qibla et contenu quotidien, configurons tout cela.",
            .ar: "أوقات صلاة دقيقة، القبلة، ومحتوى يومي، لنقم بالإعداد.",
            .ur: "درست اوقاتِ نماز، قبلہ اور روزانہ مواد، آئیے ترتیب دیں۔",
        ],
        "onboarding.language.title": [
            .en: "Choose your language", .fr: "Choisissez votre langue", .ar: "اختر لغتك", .ur: "اپنی زبان منتخب کریں",
        ],
        "onboarding.madhab.title": [
            .en: "Select your madhab", .fr: "Choisissez votre madhab", .ar: "اختر مذهبك", .ur: "اپنا مسلک منتخب کریں",
        ],
        "onboarding.madhab.subtitle": [
            .en: "This sets how the Asr time is calculated. You can change it later.",
            .fr: "Cela définit le calcul de l'heure du Asr. Modifiable plus tard.",
            .ar: "يحدّد هذا طريقة حساب وقت العصر. يمكنك تغييره لاحقًا.",
            .ur: "یہ عصر کے وقت کا حساب طے کرتا ہے۔ بعد میں تبدیل کر سکتے ہیں۔",
        ],
        "onboarding.location.title": [
            .en: "Set your location", .fr: "Définir votre position", .ar: "حدّد موقعك", .ur: "اپنا مقام مقرر کریں",
        ],
        "onboarding.location.subtitle": [
            .en: "Used to compute accurate local prayer times. It stays on your device.",
            .fr: "Sert à calculer des horaires locaux précis. Reste sur votre appareil.",
            .ar: "يُستخدم لحساب أوقات صلاة محلية دقيقة. يبقى على جهازك.",
            .ur: "درست مقامی اوقاتِ نماز کے لیے۔ یہ آپ کے آلے پر رہتا ہے۔",
        ],
        "onboarding.location.hint": [
            .en: "No location? Miqāt shows Mecca until you set one in Settings.",
            .fr: "Pas de position ? Miqāt affiche La Mecque jusqu'à ce que vous en définissiez une dans les Paramètres.",
            .ar: "بدون موقع؟ يعرض مِيقات مكة حتى تحدّد موقعًا في الإعدادات.",
            .ur: "مقام نہیں؟ جب تک آپ ترتیبات میں مقرر نہ کریں مِیقات مکہ دکھاتا ہے۔",
        ],
        "onboarding.continue": [.en: "Continue", .fr: "Continuer", .ar: "متابعة", .ur: "جاری رکھیں"],
        "onboarding.back":     [.en: "Back",     .fr: "Retour",    .ar: "رجوع",   .ur: "واپس"],
        "onboarding.start":    [.en: "Get started", .fr: "Commencer", .ar: "ابدأ", .ur: "شروع کریں"],

        // Madhab labels (for onboarding + settings)
        "madhab.standard":      [.en: "Shāfiʿī · Mālikī · Ḥanbalī", .fr: "Shāfiʿī · Mālikī · Ḥanbalī", .ar: "الشافعي · المالكي · الحنبلي", .ur: "شافعی · مالکی · حنبلی"],
        "madhab.hanafi":        [.en: "Ḥanafī", .fr: "Ḥanafī", .ar: "الحنفي", .ur: "حنفی"],
        "madhab.standard.note": [
            .en: "Asr when an object's shadow equals its length",
            .fr: "Asr quand l'ombre égale la longueur de l'objet",
            .ar: "العصر عندما يساوي ظل الشيء طوله",
            .ur: "عصر جب سایہ شے کے برابر ہو",
        ],
        "madhab.hanafi.note": [
            .en: "Asr when a shadow is twice the object's length",
            .fr: "Asr quand l'ombre vaut deux fois la longueur",
            .ar: "العصر عندما يبلغ الظل ضعف طول الشيء",
            .ur: "عصر جب سایہ شے سے دوگنا ہو",
        ],

        // Hijri card
        "hijri.ah": [.en: "AH", .fr: "AH", .ar: "هـ", .ur: "ھ"],

        // Header status chips (compact, tappable)
        "home.loc_chip": [
            .en: "Set location",
            .fr: "Définir le lieu",
            .ar: "تحديد الموقع",
            .ur: "مقام مقرر کریں",
        ],
        "home.notif_chip": [
            .en: "Enable alerts",
            .fr: "Activer les alertes",
            .ar: "تفعيل التنبيهات",
            .ur: "الرٹس فعال کریں",
        ],

        // Notifications — fired with the app closed, in the chosen language.
        // %@ in the prayer strings is the localised prayer name.
        "notif.prayer.title": [
            .en: "%@ prayer",
            .fr: "Prière : %@",
            .ar: "صلاة %@",
            .ur: "%@ کی نماز",
        ],
        "notif.prayer.body": [
            .en: "It's time for %@.",
            .fr: "C'est l'heure de la prière %@.",
            .ar: "حان وقت %@.",
            .ur: "%@ کا وقت ہو گیا۔",
        ],
        "notif.kahf.title": [
            .en: "Surah Al-Kahf reminder",
            .fr: "Rappel : Sourate Al-Kahf",
            .ar: "تذكير بسورة الكهف",
            .ur: "سورہ الکہف کی یاد دہانی",
        ],
        "notif.kahf.body": [
            .en: "Read Surah Al-Kahf tonight or tomorrow before Maghrib. Light between the two Fridays.",
            .fr: "Lisez la sourate Al-Kahf ce soir ou demain avant le Maghrib : une lumière entre les deux vendredis.",
            .ar: "اقرأ سورة الكهف الليلة أو غدًا قبل المغرب، نورٌ بين الجمعتين.",
            .ur: "آج رات یا کل مغرب سے پہلے سورہ الکہف پڑھیں، دو جمعوں کے درمیان نور۔",
        ],
        "notif.jumuah.pre.title": [
            .en: "Jumu'ah in 1 hour",
            .fr: "Joumou'a dans 1 heure",
            .ar: "الجمعة بعد ساعة",
            .ur: "جمعہ ایک گھنٹے میں",
        ],
        "notif.jumuah.pre.body": [
            .en: "The first ajr-hour starts now. Leaving for the mosque earns the camel.",
            .fr: "La première heure de récompense commence : partir à la mosquée maintenant, c'est comme offrir un chameau.",
            .ar: "تبدأ أولى ساعات الأجر الآن، من راح إلى المسجد الآن فكأنما قرّب بدنة.",
            .ur: "اجر کی پہلی گھڑی شروع، ابھی مسجد جانے پر اونٹ کی قربانی کا ثواب۔",
        ],
        "notif.jumuah.acc.title": [
            .en: "Hour of acceptance",
            .fr: "L'heure de l'exaucement",
            .ar: "ساعة الإجابة",
            .ur: "قبولیت کی گھڑی",
        ],
        "notif.jumuah.acc.body": [
            .en: "A dua in this last hour before Maghrib on Friday is a moment Allah accepts.",
            .fr: "Une invocation en cette dernière heure avant le Maghrib, le vendredi, est un instant que Dieu exauce.",
            .ar: "الدعاء في هذه الساعة الأخيرة قبل مغرب الجمعة ساعةٌ يُستجاب فيها.",
            .ur: "جمعہ کے دن مغرب سے پہلے اس آخری گھڑی میں دعا وہ لمحہ ہے جسے اللہ قبول فرماتا ہے۔",
        ],
    ]
}
