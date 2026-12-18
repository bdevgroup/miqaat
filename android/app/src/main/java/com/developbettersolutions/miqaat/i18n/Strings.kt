package com.developbettersolutions.miqaat.i18n

/**
 * App-wide string table, ported verbatim from the iOS `Strings.table`
 * (`ios/Miqaat/i18n/Localization.swift`), which itself mirrors the desktop
 * `dict.ts`. A value missing in the current language falls back to English, then
 * to the key itself, exactly as iOS does (notably Urdu is partial by design).
 *
 * Notification format strings use `%s` (Java/Kotlin) where iOS used `%@`.
 */
object Strings {
    /** Localised value for [key] in [lang]; falls back to English, then the key. */
    fun t(key: String, lang: AppLang): String {
        val entry = table[key] ?: return key
        return entry[lang] ?: entry[AppLang.EN] ?: key
    }

    /** Localised value with positional format args applied (uses the lang's locale). */
    fun t(key: String, lang: AppLang, vararg args: Any?): String =
        String.format(lang.locale, t(key, lang), *args)

    private fun e(
        en: String,
        fr: String? = null,
        ar: String? = null,
        ur: String? = null,
    ): Map<AppLang, String> = buildMap {
        put(AppLang.EN, en)
        if (fr != null) put(AppLang.FR, fr)
        if (ar != null) put(AppLang.AR, ar)
        if (ur != null) put(AppLang.UR, ur)
    }

    val table: Map<String, Map<AppLang, String>> = mapOf(
        // Prayers
        "prayer.fajr" to e("Fajr", "Fajr", "الفجر", "فجر"),
        "prayer.sunrise" to e("Sunrise", "Lever", "الشروق", "طلوعِ آفتاب"),
        "prayer.dhuhr" to e("Dhuhr", "Dhouhr", "الظهر", "ظہر"),
        "prayer.asr" to e("Asr", "Asr", "العصر", "عصر"),
        "prayer.maghrib" to e("Maghrib", "Maghrib", "المغرب", "مغرب"),
        "prayer.isha" to e("Isha", "Isha", "العشاء", "عشاء"),
        "prayer.jumuah" to e("Jumu’ah", "Joumou’a", "الجمعة", "جمعہ"),

        // Solar phases
        "phase.night" to e("Night", "Nuit", "الليل"),
        "phase.predawn" to e("Predawn", "Aube", "قبل الفجر"),
        "phase.morning" to e("Morning", "Matin", "الصباح"),
        "phase.midday" to e("Midday", "Mi-journée", "الظهيرة"),
        "phase.afternoon" to e("Afternoon", "Après-midi", "بعد الظهر"),
        "phase.dusk" to e("Dusk", "Crépuscule", "الغسق"),
        "phase.evening" to e("Evening", "Soir", "المساء"),

        // Hero + grid
        "ui.next" to e("Next", "Suivante", "التالية", "اگلی"),
        "ui.passed" to e("Passed", "Passée", "مرت", "گزر گئی"),
        "ui.in" to e("in", "dans", "خلال", "میں"),
        "ui.at" to e("at", "à", "في", "بوقت"),

        // Tabs
        "tab.home" to e("Home", "Accueil", "الرئيسية", "ہوم"),
        "tab.qibla" to e("Qibla", "Qibla", "القبلة", "قبلہ"),
        "tab.radio" to e("Radio", "Radio", "الراديو", "ریڈیو"),

        // Live radio
        "radio.title" to e("Live radio", "Radio en direct", "الراديو المباشر", "لائیو ریڈیو"),
        "radio.live" to e("Live", "Direct", "مباشر", "لائیو"),
        "radio.open_external" to e("Open in browser", "Ouvrir dans le navigateur", "افتح في المتصفّح", "براؤزر میں کھولیں"),
        "ui.play" to e("Play", "Lire", "تشغيل", "چلائیں"),
        "ui.stop" to e("Stop", "Arrêter", "إيقاف", "روکیں"),
        "radio.note" to e(
            "Live radio is for passive listening. At prayer time, the local Athan reciter is played instead. Streams have no defined end and can't be chained with Dua.",
            "La radio en direct est pour l’écoute passive. À l’heure de la prière, le récitateur local est joué à la place. Les flux n’ont pas de fin définie.",
            "راديو مباشر للاستماع في الخلفية؛ يتم الانتقال إلى المقرئ المحلي تلقائياً عند حلول وقت الصلاة. علماً بأن البث المباشر مستمر دون نهاية محددة.",
            "لائیو ریڈیو غیر فعال سماعت کے لیے ہے۔ نماز کے وقت اس کی جگہ مقامی اذان چلتی ہے، اسٹریم کا کوئی مقررہ اختتام نہیں اور اسے دعا کے ساتھ نہیں جوڑا جا سکتا۔",
        ),
        "radio.note.external" to e(
            "This station plays in your system browser because its stream is protected (HLS + WAF). Miqāt keeps running in the background.",
            "Cette station s’ouvre dans votre navigateur car son flux est protégé (HLS + WAF). Miqāt continue de fonctionner en arrière-plan.",
            "هذه المحطة تفتح في متصفّحك لأن بثّها محميّ (HLS + جدار حماية). يستمر ميقات في العمل في الخلفية.",
            "یہ اسٹیشن آپ کے براؤزر میں چلتا ہے کیونکہ اس کی اسٹریم محفوظ ہے (HLS + WAF)۔ مِیقات پس منظر میں چلتا رہتا ہے۔",
        ),

        // Qibla
        "qibla.title" to e("Qibla", "Qibla", "القبلة"),
        "qibla.to_makkah" to e("to Makkah", "vers La Mecque", "إلى مكة"),
        "qibla.live" to e("Live", "En direct", "مباشر"),
        "qibla.you" to e("You", "Vous", "أنت"),
        "qibla.makkah" to e("Makkah", "La Mecque", "مكة"),
        "qibla.from_north" to e("from north", "depuis le nord", "من الشمال"),
        "qibla.great_circle" to e("Great-circle direction", "Direction orthodromique", "اتجاه الدائرة العظمى"),
        "qibla.to_kaaba" to e("to the Kaaba", "vers la Kaaba", "إلى الكعبة"),
        "qibla.kaaba_label" to e("Kaaba", "Kaaba", "الكعبة", "کعبہ"),
        "qibla.show_map" to e("Map", "Carte", "الخريطة", "نقشہ"),
        "qibla.show_compass" to e("Compass", "Boussole", "البوصلة", "قطب نما"),
        "qibla.show_ar" to e("AR", "AR", "الواقع", "اے آر"),
        "qibla.map_needs_key" to e(
            "The map needs a Google Maps key. The compass works without one.",
            "La carte nécessite une clé Google Maps. La boussole fonctionne sans.",
            "تحتاج الخريطة إلى مفتاح خرائط Google. البوصلة تعمل بدونه.",
            "نقشے کے لیے گوگل میپس کی کلید درکار ہے۔ قطب نما اس کے بغیر کام کرتا ہے۔",
        ),
        "qibla.ar.aligned" to e("Facing the Qibla", "Face à la Qibla", "في اتجاه القبلة", "قبلہ کی سمت"),
        "qibla.ar.turn_left" to e("Turn left", "Tournez à gauche", "استدر يسارًا", "بائیں مڑیں"),
        "qibla.ar.turn_right" to e("Turn right", "Tournez à droite", "استدر يمينًا", "دائیں مڑیں"),
        "qibla.ar.search" to e(
            "Move your phone around to find the Qibla",
            "Balayez avec votre téléphone pour trouver la Qibla",
            "حرّك هاتفك للعثور على القبلة",
            "قبلہ تلاش کرنے کے لیے فون گھمائیں",
        ),
        "qibla.ar.calibrating" to e(
            "Move your phone slowly to start",
            "Déplacez lentement votre téléphone pour commencer",
            "حرّك هاتفك ببطء للبدء",
            "آغاز کے لیے فون آہستہ حرکت دیں",
        ),
        "qibla.ar.camera_prompt" to e(
            "Allow camera access to point you to the Kaaba in augmented reality.",
            "Autorisez la caméra pour vous orienter vers la Kaaba en réalité augmentée.",
            "اسمح بالوصول إلى الكاميرا لتوجيهك نحو الكعبة بالواقع المعزّز.",
            "کیمرے تک رسائی کی اجازت دیں تاکہ اے آر میں کعبہ کی سمت دکھائی جا سکے۔",
        ),
        "qibla.ar.allow_camera" to e("Allow camera", "Autoriser la caméra", "السماح للكاميرا", "کیمرے کی اجازت دیں"),
        "qibla.ar.settings" to e("Settings", "Réglages", "الإعدادات", "سیٹنگز"),
        "qibla.ar.use_map" to e("Use the map instead", "Utiliser plutôt la carte", "استخدم الخريطة بدلًا من ذلك", "اس کے بجائے نقشہ استعمال کریں"),
        "qibla.ar.denied" to e(
            "Camera access is off — showing the map. Enable the camera in Settings to use AR.",
            "Accès caméra désactivé — carte affichée. Activez la caméra dans les Réglages pour l'AR.",
            "الوصول إلى الكاميرا متوقّف — يتم عرض الخريطة. فعِّل الكاميرا من الإعدادات لاستخدام الواقع المعزّز.",
            "کیمرہ بند ہے — نقشہ دکھایا جا رہا ہے۔ اے آر کے لیے سیٹنگز میں کیمرہ آن کریں۔",
        ),

        // Settings
        "settings.title" to e("Settings", "Paramètres", "الإعدادات"),
        "settings.done" to e("Done", "Terminé", "تم"),
        "section.location" to e("Location", "Localisation", "الموقع", "مقام"),
        "section.calculation" to e("Calculation", "Calcul", "الحساب"),
        "section.athan" to e("Athan", "Athan", "الأذان"),
        "section.language" to e("Language", "Langue", "اللغة"),
        "loc.pinned" to e("Pinned city", "Ville épinglée", "مدينة مثبّتة"),
        "loc.using_gps" to e("Using your location", "Position actuelle", "موقعك الحالي"),
        "loc.use_mine" to e("Use my location", "Utiliser ma position", "استخدم موقعي"),
        "loc.search" to e("Search for a city", "Rechercher une ville", "ابحث عن مدينة"),
        "loc.no_results" to e("No matches found", "Aucun résultat", "لا توجد نتائج", "کوئی نتیجہ نہیں"),
        "loc.quick_pick" to e("Quick pick", "Choix rapide", "اختيار سريع"),
        "settings.method" to e("Method", "Méthode", "الطريقة"),
        "settings.madhab" to e("Madhab", "Madhab", "المذهب"),
        "settings.custom_angles" to e("Custom angles", "Angles personnalisés", "زوايا مخصصة"),
        "settings.custom_fajr_angle" to e("Fajr angle", "Angle du Fajr", "زاوية الفجر"),
        "settings.custom_isha_angle" to e("Isha angle", "Angle du Isha", "زاوية العشاء"),
        "settings.version" to e("Version", "Version", "الإصدار", "ورژن"),

        // Athan
        "athan.reciter" to e("Reciter", "Récitateur", "المُقرئ"),
        "athan.preview" to e("Preview athan", "Écouter l’athan", "معاينة الأذان"),
        "athan.stop_preview" to e("Stop preview", "Arrêter", "إيقاف"),
        "athan.none" to e("No Athan", "Sans athan", "بدون أذان"),
        "athan.hint.on" to e("The athan plays when a prayer time arrives while the app is open."),
        "athan.hint.off" to e("No athan will play at prayer times."),
        "athan.per_prayer" to e("Per-prayer athan", "Athan par prière", "أذان لكل صلاة", "ہر نماز کی اذان"),
        "athan.per_prayer.default" to e("Default", "Par défaut", "الافتراضي", "طے شدہ"),
        "athan.custom.add" to e("Add custom Athan", "Ajouter un Athan", "إضافة أذان مخصّص", "اپنی اذان شامل کریں"),
        "athan.custom.hint" to e(
            "Add your own Athan recording. It appears in the reciter list with a ★. For closed-app alerts it's trimmed to 30 seconds.",
            "Ajoutez votre propre enregistrement d'Athan. Il apparaît dans la liste avec une ★. Pour les alertes hors application, il est réduit à 30 secondes.",
            "أضِف تسجيل أذان خاصًّا بك، يظهر في قائمة المقرئين مع ★. ولتنبيهات التطبيق وهو مغلق يُقتطع إلى ٣٠ ثانية.",
            "اپنی اذان کی ریکارڈنگ شامل کریں، یہ فہرست میں ★ کے ساتھ ظاہر ہوگی۔ بند ایپ کے الرٹ کے لیے اسے ۳۰ سیکنڈ تک محدود کیا جاتا ہے۔",
        ),
        "athan.custom.adding" to e("Adding…", "Ajout…", "جارٍ الإضافة…", "شامل کی جا رہی ہے…"),
        "athan.custom.failed" to e(
            "Couldn't add that audio file. Try a different one.",
            "Impossible d'ajouter ce fichier audio. Essayez-en un autre.",
            "تعذّر إضافة هذا الملف الصوتي. جرّب ملفًا آخر.",
            "یہ آڈیو فائل شامل نہیں ہو سکی۔ کوئی اور آزمائیں۔",
        ),
        "athan.custom.remove" to e("Remove", "Supprimer", "حذف", "ہٹائیں"),

        // Verse / content
        "verse.title" to e("Verse of the day", "Verset du jour", "آية اليوم"),
        "verse.surah" to e("Surah Al-Kahf", "Sourate Al-Kahf", "سورة الكهف"),
        "content.source" to e("Source", "Source", "المصدر", "ماخذ"),
        "content.loading" to e("Loading today’s verse…", "Chargement du verset…", "جارٍ تحميل الآية…", "لوڈ ہو رہا ہے…"),
        "content.error" to e(
            "Could not load this. Check your connection and try again.",
            "Impossible de charger. Vérifiez votre connexion et réessayez.",
            "تعذّر التحميل. تحقّق من اتصالك وحاول مرة أخرى.",
            "یہ لوڈ نہیں ہو سکا۔ اپنا کنکشن چیک کریں اور دوبارہ کوشش کریں۔",
        ),
        "content.retry" to e("Try again", "Réessayer", "إعادة المحاولة", "دوبارہ کوشش کریں"),
        "surahday.title" to e("Surah of the day", "Sourate du jour", "سورة اليوم", "آج کی سورت"),
        "surahday.surah" to e("Surah", "Sourate", "سورة", "سورت"),
        "hadith.ofday.title" to e("Hadith of the day", "Hadith du jour", "حديث اليوم", "آج کی حدیث"),
        "hadith.grade" to e("Grade", "Authenticité", "الدرجة", "درجہ"),

        // Support
        "support.title" to e("Support", "Soutenir", "الدعم", "تعاون"),
        "support.desc" to e(
            "Help fund Miqāt’s development, or get in touch about Zakat & Sadaqa.",
            "Aidez à financer le développement de Miqāt, ou contactez-nous au sujet de la Zakat et de la Sadaqa.",
            "ساعد في تمويل تطوير مِيقات، أو تواصل بشأن الزكاة والصدقة.",
            "مِیقات کی تیاری میں مالی تعاون کریں، یا زکوٰۃ و صدقہ کے بارے میں رابطہ کریں۔",
        ),
        "support.donate.title" to e("Support the developer", "Soutenir le développeur", "ادعم المطوّر", "ڈویلپر کا تعاون کریں"),
        "support.donate.desc" to e(
            "Optional one-time tip via PayPal. Pick any amount. Helps keep Miqāt updated and ad-free.",
            "Pourboire ponctuel via PayPal. Choisissez le montant. Aide à garder Miqāt à jour et sans publicité.",
            "إكرامية اختيارية لمرة واحدة عبر PayPal، اختر المبلغ. تساعد في تحديث مِيقات وإبقائه بلا إعلانات.",
            "PayPal کے ذریعے اختیاری یکبارگی تعاون، کوئی بھی رقم چنیں۔ مِیقات کو تازہ اور بغیر اشتہار رکھنے میں مدد دیتا ہے۔",
        ),
        "support.donate.cta" to e("Open PayPal", "Ouvrir PayPal", "فتح PayPal", "PayPal کھولیں"),
        "support.zakat.title" to e("Zakat & Sadaqa inquiries", "Demandes Zakat & Sadaqa", "استفسارات الزكاة والصدقة", "زکوٰۃ و صدقہ کے سوالات"),
        "support.zakat.desc" to e(
            "For questions about Zakat or Sadaqa (calculation, recipients, local channels), please reach out by email.",
            "Pour toute question sur la Zakat ou la Sadaqa (calcul, bénéficiaires, canaux locaux), contactez-nous par e-mail.",
            "لأي سؤال حول الزكاة أو الصدقة (الحساب، المستحقّون، القنوات المحلية) راسلنا عبر البريد الإلكتروني.",
            "زکوٰۃ یا صدقہ کے بارے میں سوالات (حساب، مستحقین، مقامی ذرائع) کے لیے براہِ کرم ای میل کریں۔",
        ),
        "support.zakat.email_cta" to e("Send email", "Envoyer un e-mail", "إرسال بريد", "ای میل بھیجیں"),
        "support.email_copied" to e("Email copied", "E-mail copié", "تم نسخ البريد", "ای میل کاپی ہو گیا"),

        // Onboarding
        "onboarding.welcome.title" to e("Welcome to Miqāt", "Bienvenue sur Miqāt", "مرحبًا بك في مِيقات", "مِیقات میں خوش آمدید"),
        "onboarding.welcome.subtitle" to e(
            "Accurate prayer times, Qibla and daily content: let's set it up.",
            "Horaires de prière précis, Qibla et contenu quotidien, configurons tout cela.",
            "أوقات صلاة دقيقة، القبلة، ومحتوى يومي، لنقم بالإعداد.",
            "درست اوقاتِ نماز، قبلہ اور روزانہ مواد، آئیے ترتیب دیں۔",
        ),
        "onboarding.language.title" to e("Choose your language", "Choisissez votre langue", "اختر لغتك", "اپنی زبان منتخب کریں"),
        "onboarding.madhab.title" to e("Select your madhab", "Choisissez votre madhab", "اختر مذهبك", "اپنا مسلک منتخب کریں"),
        "onboarding.madhab.subtitle" to e(
            "This sets how the Asr time is calculated. You can change it later.",
            "Cela définit le calcul de l'heure du Asr. Modifiable plus tard.",
            "يحدّد هذا طريقة حساب وقت العصر. يمكنك تغييره لاحقًا.",
            "یہ عصر کے وقت کا حساب طے کرتا ہے۔ بعد میں تبدیل کر سکتے ہیں۔",
        ),
        "onboarding.location.title" to e("Set your location", "Définir votre position", "حدّد موقعك", "اپنا مقام مقرر کریں"),
        "onboarding.location.subtitle" to e(
            "Used to compute accurate local prayer times. It stays on your device.",
            "Sert à calculer des horaires locaux précis. Reste sur votre appareil.",
            "يُستخدم لحساب أوقات صلاة محلية دقيقة. يبقى على جهازك.",
            "درست مقامی اوقاتِ نماز کے لیے۔ یہ آپ کے آلے پر رہتا ہے۔",
        ),
        "onboarding.location.hint" to e(
            "No location? Miqāt shows Mecca until you set one in Settings.",
            "Pas de position ? Miqāt affiche La Mecque jusqu'à ce que vous en définissiez une dans les Paramètres.",
            "بدون موقع؟ يعرض مِيقات مكة حتى تحدّد موقعًا في الإعدادات.",
            "مقام نہیں؟ جب تک آپ ترتیبات میں مقرر نہ کریں مِیقات مکہ دکھاتا ہے۔",
        ),
        "onboarding.continue" to e("Continue", "Continuer", "متابعة", "جاری رکھیں"),
        "onboarding.back" to e("Back", "Retour", "رجوع", "واپس"),
        "onboarding.start" to e("Get started", "Commencer", "ابدأ", "شروع کریں"),

        // Madhab labels
        "madhab.standard" to e("Shāfiʿī · Mālikī · Ḥanbalī", "Shāfiʿī · Mālikī · Ḥanbalī", "الشافعي · المالكي · الحنبلي", "شافعی · مالکی · حنبلی"),
        "madhab.hanafi" to e("Ḥanafī", "Ḥanafī", "الحنفي", "حنفی"),
        "madhab.standard.note" to e(
            "Asr when an object's shadow equals its length",
            "Asr quand l'ombre égale la longueur de l'objet",
            "العصر عندما يساوي ظل الشيء طوله",
            "عصر جب سایہ شے کے برابر ہو",
        ),
        "madhab.hanafi.note" to e(
            "Asr when a shadow is twice the object's length",
            "Asr quand l'ombre vaut deux fois la longueur",
            "العصر عندما يبلغ الظل ضعف طول الشيء",
            "عصر جب سایہ شے سے دوگنا ہو",
        ),

        // Hijri
        "hijri.ah" to e("AH", "AH", "هـ", "ھ"),

        // Header status chips
        "home.loc_chip" to e("Set location", "Définir le lieu", "تحديد الموقع", "مقام مقرر کریں"),
        "home.notif_chip" to e("Enable alerts", "Activer les alertes", "تفعيل التنبيهات", "الرٹس فعال کریں"),

        // Notifications (%s is the localised prayer name)
        "notif.prayer.title" to e("%s prayer", "Prière : %s", "صلاة %s", "%s کی نماز"),
        "notif.prayer.body" to e("It's time for %s.", "C'est l'heure de la prière %s.", "حان وقت %s.", "%s کا وقت ہو گیا۔"),
        "notif.kahf.title" to e("Surah Al-Kahf reminder", "Rappel : Sourate Al-Kahf", "تذكير بسورة الكهف", "سورہ الکہف کی یاد دہانی"),
        "notif.kahf.body" to e(
            "Read Surah Al-Kahf tonight or tomorrow before Maghrib. Light between the two Fridays.",
            "Lisez la sourate Al-Kahf ce soir ou demain avant le Maghrib : une lumière entre les deux vendredis.",
            "اقرأ سورة الكهف الليلة أو غدًا قبل المغرب، نورٌ بين الجمعتين.",
            "آج رات یا کل مغرب سے پہلے سورہ الکہف پڑھیں، دو جمعوں کے درمیان نور۔",
        ),
        "notif.jumuah.pre.title" to e("Jumu'ah in 1 hour", "Joumou'a dans 1 heure", "الجمعة بعد ساعة", "جمعہ ایک گھنٹے میں"),
        "notif.jumuah.pre.body" to e(
            "The first ajr-hour starts now. Leaving for the mosque earns the camel.",
            "La première heure de récompense commence : partir à la mosquée maintenant, c'est comme offrir un chameau.",
            "تبدأ أولى ساعات الأجر الآن، من راح إلى المسجد الآن فكأنما قرّب بدنة.",
            "اجر کی پہلی گھڑی شروع، ابھی مسجد جانے پر اونٹ کی قربانی کا ثواب۔",
        ),
        "notif.jumuah.acc.title" to e("Hour of acceptance", "L'heure de l'exaucement", "ساعة الإجابة", "قبولیت کی گھڑی"),
        "notif.jumuah.acc.body" to e(
            "A dua in this last hour before Maghrib on Friday is a moment Allah accepts.",
            "Une invocation en cette dernière heure avant le Maghrib, le vendredi, est un instant que Dieu exauce.",
            "الدعاء في هذه الساعة الأخيرة قبل مغرب الجمعة ساعةٌ يُستجاب فيها.",
            "جمعہ کے دن مغرب سے پہلے اس آخری گھڑی میں دعا وہ لمحہ ہے جسے اللہ قبول فرماتا ہے۔",
        ),
    )
}
