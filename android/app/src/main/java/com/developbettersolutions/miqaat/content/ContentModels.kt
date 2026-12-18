package com.developbettersolutions.miqaat.content

/**
 * Daily-content domain models, ported from the iOS `Content.swift` /
 * `HadeethEncClient.swift`. The source text (Arabic + translation + footnotes)
 * is kept verbatim, and every rendered item carries its mandatory attribution:
 * IslamHouse's credit-only terms require the platform, the translator/author or
 * publisher and the version to travel with the text, including offline, so
 * attribution is stored alongside the cached item and the UI never shows text
 * without it.
 */

/** A single Qur'an ayah as served by QuranEnc, narrowed from the wire shape. */
data class Ayah(
    val sura: Int,
    val aya: Int,
    val arabic: String,
    val translation: String,
    val footnotes: String,
)

/**
 * The citation that must accompany any rendered ayah, mirroring
 * `@miqaat/content`'s `Attribution` and the iOS `Attribution`.
 */
data class Attribution(
    val platform: String, // always "QuranEnc.com" here
    val translationKey: String,
    val version: String?,
    val translator: String?,
    val publisher: String?,
    val language: String,
    val sourceUrl: String,
) {
    /**
     * The one-line credit, matching the iOS `creditSuffix` and the desktop
     * `ContentSourceLine`: "<who> · v<version>" after the linked platform name.
     */
    val creditSuffix: String
        get() {
            val who = translator ?: publisher
            val v = version?.let { "v$it" }
            return listOfNotNull(who, v).joinToString(" · ")
        }
}

/** Content bundled with its mandatory attribution. */
data class AttributedAyah(
    val ayah: Ayah,
    val attribution: Attribution,
)

/** Credit line for a hadith, matching the iOS `HadithAttribution`. */
data class HadithAttribution(
    val platform: String, // always "HadeethEnc.com"
    val language: String,
    val sourceUrl: String,
)

/**
 * A single hadith as served by HadeethEnc, narrowed from the wire shape and
 * paired with its mandatory attribution.
 */
data class Hadith(
    val id: Int,
    val title: String,
    val arabic: String, // hadeeth_ar (may be empty)
    val translation: String, // hadeeth, in the requested language
    val explanation: String,
    val grade: String,
    val attribution: HadithAttribution,
)

/**
 * Bundled QuranEnc translation metadata per app language, mirroring the iOS
 * `QuranEncCatalog` and the desktop's `TRANSLATION_META` (versions captured
 * live on 2026-11-28). Bundling it means attribution renders correctly even
 * before the first network hit and while offline. English Saheeh is the hard
 * fallback: complete, widely trusted, and always present.
 */
object QuranEncCatalog {
    data class Translation(
        val key: String,
        val language: String,
        val version: String,
        val translator: String?,
        val publisher: String?,
    )

    val fallback = Translation(
        key = "english_saheeh",
        language = "en",
        version = "1.1.2",
        translator = "Saheeh International",
        publisher = null,
    )

    val byLanguage: Map<String, Translation> = mapOf(
        "en" to fallback,
        "fr" to Translation(
            key = "french_rashid", language = "fr", version = "1.0.3",
            translator = "Rachid Maach", publisher = null,
        ),
        "ar" to Translation(
            key = "arabic_moyassar", language = "ar", version = "1",
            translator = null,
            publisher = "King Fahd Complex for the Printing of the Holy Quran",
        ),
        "ur" to Translation(
            key = "urdu_junagarhi", language = "ur", version = "1.1.3",
            translator = "Muhammad Junagarhi", publisher = null,
        ),
    )

    /**
     * Resolve the preferred language code to a translation, falling back to
     * English Saheeh for anything unmapped.
     */
    fun translation(for_: String): Translation =
        byLanguage[for_.lowercase()] ?: fallback
}
