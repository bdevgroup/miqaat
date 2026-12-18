package com.developbettersolutions.miqaat.content

import android.content.Context
import com.google.gson.Gson

/**
 * Durable cache for daily content. Qur'an and hadith text is immutable, so a
 * validated item is stored in SharedPreferences together with its attribution
 * and reused indefinitely: the of-the-day cards then render offline after the
 * first successful fetch. This is the Android analogue of the iOS clients'
 * `UserDefaults` cache. Only validated items are ever written (the clients
 * throw on a malformed response before caching), so a cache hit is always
 * renderable.
 */
internal class ContentCache(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("miqaat_content_cache", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadAyah(key: String, sura: Int, aya: Int): AttributedAyah? =
        read(ayahKey(key, sura, aya), AttributedAyah::class.java)

    fun saveAyah(value: AttributedAyah) {
        write(ayahKey(value.attribution.translationKey, value.ayah.sura, value.ayah.aya), value)
    }

    fun loadHadith(id: Int, language: String): Hadith? =
        read(hadithKey(id, language), Hadith::class.java)

    fun saveHadith(value: Hadith) {
        write(hadithKey(value.id, value.attribution.language), value)
    }

    private fun <T> read(key: String, type: Class<T>): T? {
        val json = prefs.getString(key, null) ?: return null
        return runCatching { gson.fromJson(json, type) }.getOrNull()
    }

    private fun write(key: String, value: Any) {
        val json = runCatching { gson.toJson(value) }.getOrNull() ?: return
        prefs.edit().putString(key, json).apply()
    }

    private fun ayahKey(key: String, sura: Int, aya: Int) = "quranenc.$key.$sura.$aya"
    private fun hadithKey(id: Int, language: String) = "hadeethenc.$language.$id"
}
