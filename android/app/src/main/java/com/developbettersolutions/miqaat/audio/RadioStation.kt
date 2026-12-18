package com.developbettersolutions.miqaat.audio

import com.developbettersolutions.miqaat.i18n.AppLang

/**
 * A live radio station: a long-running Qur'an stream. Mirrors the iOS
 * `RadioStation` (and the desktop `RadioStation`). Passive listening only; the
 * radio never fires at prayer time (streams have no defined end and can't chain
 * the Dua), so playback is entirely user-initiated.
 *
 * Exactly one of [streamUrl] / [externalUrl] is set:
 *  - [streamUrl]: a direct HTTPS stream played in-app via ExoPlayer.
 *  - [externalUrl]: opened in the system browser (HLS / WAF-protected streams
 *    like SNRT Assadissa that the in-app player can't play inline).
 */
data class RadioStation(
    val id: String,
    val name: String,
    val who: String,
    val nameAr: String,
    val whoAr: String,
    val streamUrl: String? = null,
    val externalUrl: String? = null,
) {
    val isExternal: Boolean get() = externalUrl != null

    /** Arabic name when the UI is Arabic (matches iOS `pickStationName`), else Latin. */
    fun name(lang: AppLang): String =
        if (lang == AppLang.AR && nameAr.isNotEmpty()) nameAr else name

    fun who(lang: AppLang): String =
        if (lang == AppLang.AR && whoAr.isNotEmpty()) whoAr else who
}

/**
 * The curated station list, copied from the iOS `RadioCatalog` — the same
 * qurango.net streams confirmed to work there, plus the external-only Assadissa
 * (Radio Mohammed VI, Morocco).
 */
object RadioCatalog {
    val stations: List<RadioStation> = listOf(
        RadioStation(
            id = "tarateel", name = "Tarateel", who = "Recitation · multi-reciter",
            nameAr = "ترتيل", whoAr = "تلاوة · متعدّد القرّاء",
            streamUrl = "https://qurango.net/radio/tarateel",
        ),
        RadioStation(
            id = "mix", name = "Qurango Mix", who = "Mp3Quran · multi-reciter",
            nameAr = "مزيج قرآنغو", whoAr = "Mp3Quran · متعدّد القرّاء",
            streamUrl = "https://qurango.net/radio/mix",
        ),
        RadioStation(
            id = "tafseer", name = "Tafseer", who = "Qur’an commentary",
            nameAr = "تفسير", whoAr = "تفسير القرآن الكريم",
            streamUrl = "https://qurango.net/radio/tafseer",
        ),
        RadioStation(
            id = "maher", name = "Maher al-Muʿaiqly", who = "Madina · imam",
            nameAr = "ماهر المعيقلي", whoAr = "المدينة · إمام",
            streamUrl = "https://qurango.net/radio/maher",
        ),
        RadioStation(
            id = "shuraim", name = "Saud ash-Shuraim", who = "Makkah · imam",
            nameAr = "سعود الشريم", whoAr = "مكة · إمام",
            streamUrl = "https://qurango.net/radio/saud_alshuraim",
        ),
        RadioStation(
            id = "ghamdi", name = "Saʿd al-Ghāmidi", who = "Saudi Arabia · reciter",
            nameAr = "سعد الغامدي", whoAr = "السعودية · قارئ",
            streamUrl = "https://qurango.net/radio/saad_alghamdi",
        ),
        RadioStation(
            id = "ajmy", name = "Ahmad al-ʿAjmī", who = "Saudi Arabia · reciter",
            nameAr = "أحمد العجمي", whoAr = "السعودية · قارئ",
            streamUrl = "https://qurango.net/radio/ahmad_alajmy",
        ),
        RadioStation(
            id = "assadissa", name = "Assadissa", who = "Morocco · Radio Mohammed VI",
            nameAr = "إذاعة السادسة", whoAr = "المغرب · إذاعة محمد السادس للقرآن",
            externalUrl = "https://snrtlive.ma/fr/idaat-mohammed-assadiss",
        ),
    )

    const val DEFAULT_ID = "tarateel"

    fun station(id: String): RadioStation? = stations.firstOrNull { it.id == id }
}
