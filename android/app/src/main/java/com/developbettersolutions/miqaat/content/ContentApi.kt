package com.developbettersolutions.miqaat.content

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit wire definitions for the two public content APIs, plus the untrusted
 * response shapes. Fields are narrowed and validated by the clients before
 * anything is cached or rendered, mirroring the iOS `RawAya` / `RawHadith`
 * boundary types.
 */

/** QuranEnc: GET /translation/aya/{key}/{sura}/{aya} -> { result: RawAya }. */
internal interface QuranEncApi {
    @GET("translation/aya/{key}/{sura}/{aya}")
    suspend fun aya(
        @Path("key") key: String,
        @Path("sura") sura: Int,
        @Path("aya") aya: Int,
    ): RawAyaResponse
}

/** HadeethEnc: GET /hadeeths/one/?language={lang}&id={id} -> RawHadith. */
internal interface HadeethEncApi {
    @GET("hadeeths/one/")
    suspend fun hadith(
        @Query("language") language: String,
        @Query("id") id: Int,
    ): RawHadith
}

/** QuranEnc returns sura/aya as strings; narrowed in `QuranEncClient`. */
internal data class RawAyaResponse(val result: RawAya?)

internal data class RawAya(
    val sura: String?,
    val aya: String?,
    @SerializedName("arabic_text") val arabicText: String?,
    val translation: String?,
    val footnotes: String?,
)

/** HadeethEnc's one-hadith response; narrowed in `HadeethEncClient`. */
internal data class RawHadith(
    val title: String?,
    val hadeeth: String?,
    @SerializedName("hadeeth_ar") val hadeethAr: String?,
    val explanation: String?,
    val grade: String?,
)
