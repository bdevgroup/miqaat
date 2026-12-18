package com.developbettersolutions.miqaat.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Thrown when a response is missing or malformed, so it is never cached. */
internal class ContentException(message: String) : Exception(message)

/**
 * Builds and holds the shared OkHttp/Retrofit stack and the content cache.
 * One OkHttpClient (10s connect/read/write timeouts, matching the iOS 10s
 * request timeout) is reused across both APIs. The clients are created lazily
 * from the application context so composables can obtain them cheaply.
 */
object ContentClients {
    @Volatile
    private var instance: Holder? = null

    private class Holder(
        val quran: QuranEncClient,
        val hadeeth: HadeethEncClient,
    )

    private fun holder(context: Context): Holder =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(appContext: Context): Holder {
        val http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
        val cache = ContentCache(appContext)

        fun <T> api(base: String, service: Class<T>): T =
            Retrofit.Builder()
                .baseUrl(base)
                .client(http)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(service)

        return Holder(
            quran = QuranEncClient(api("https://quranenc.com/api/v1/", QuranEncApi::class.java), cache),
            hadeeth = HadeethEncClient(api("https://hadeethenc.com/api/v1/", HadeethEncApi::class.java), cache),
        )
    }

    fun quran(context: Context): QuranEncClient = holder(context).quran

    fun hadeeth(context: Context): HadeethEncClient = holder(context).hadeeth
}

/**
 * Fetches Qur'an ayat from QuranEnc and builds the `@miqaat/content`
 * attribution, reproducing the iOS `QuranEncClient`: cache first, then network,
 * then any cached copy on a network failure, so offline still shows the verse.
 */
class QuranEncClient internal constructor(
    private val api: QuranEncApi,
    private val cache: ContentCache,
) {
    suspend fun ayah(key: String, sura: Int, aya: Int): AttributedAyah = withContext(Dispatchers.IO) {
        cache.loadAyah(key, sura, aya)?.let { return@withContext it }
        try {
            val fetched = fetch(key, sura, aya)
            cache.saveAyah(fetched)
            fetched
        } catch (e: Exception) {
            cache.loadAyah(key, sura, aya) ?: throw e
        }
    }

    private suspend fun fetch(key: String, sura: Int, aya: Int): AttributedAyah {
        val raw = api.aya(key, sura, aya).result ?: throw ContentException("missing result")
        val s = raw.sura?.toIntOrNull()
        val a = raw.aya?.toIntOrNull()
        val arabic = raw.arabicText
        if (s == null || a == null || arabic.isNullOrEmpty()) {
            throw ContentException("malformed ayah")
        }
        val ayah = Ayah(
            sura = s,
            aya = a,
            arabic = arabic,
            translation = raw.translation ?: "",
            footnotes = raw.footnotes ?: "",
        )
        return AttributedAyah(ayah = ayah, attribution = attribution(key, sura))
    }

    /** Build the attribution from the bundled catalogue, matching iOS. */
    private fun attribution(key: String, sura: Int): Attribution {
        val meta = QuranEncCatalog.byLanguage.values.firstOrNull { it.key == key }
        return Attribution(
            platform = "QuranEnc.com",
            translationKey = key,
            version = meta?.version,
            translator = meta?.translator,
            publisher = meta?.publisher,
            language = meta?.language ?: key.substringBefore('_').ifEmpty { "en" },
            sourceUrl = "https://quranenc.com/en/browse/$key/$sura",
        )
    }
}

/**
 * Fetches one hadith from HadeethEnc and builds its attribution, reproducing
 * the iOS `HadeethEncClient`: cache first, then network, then any cached copy on
 * a network failure.
 */
class HadeethEncClient internal constructor(
    private val api: HadeethEncApi,
    private val cache: ContentCache,
) {
    suspend fun hadith(id: Int, language: String): Hadith = withContext(Dispatchers.IO) {
        cache.loadHadith(id, language)?.let { return@withContext it }
        try {
            val fetched = fetch(id, language)
            cache.saveHadith(fetched)
            fetched
        } catch (e: Exception) {
            cache.loadHadith(id, language) ?: throw e
        }
    }

    private suspend fun fetch(id: Int, language: String): Hadith {
        val raw = api.hadith(language, id)
        val arabic = (raw.hadeethAr ?: "").trim()
        val translation = (raw.hadeeth ?: "").trim()
        // Need at least one body of text to be worth showing.
        if (arabic.isEmpty() && translation.isEmpty()) throw ContentException("empty hadith")
        return Hadith(
            id = id,
            title = (raw.title ?: "").trim(),
            arabic = arabic,
            translation = translation,
            explanation = (raw.explanation ?: "").trim(),
            grade = (raw.grade ?: "").trim(),
            attribution = HadithAttribution(
                platform = "HadeethEnc.com",
                language = language,
                sourceUrl = "https://hadeethenc.com/$language/browse/hadith/$id",
            ),
        )
    }
}
