package com.developbettersolutions.miqaat.audio

import android.content.Context

/**
 * A selectable athan reciter, mirroring the iOS `Reciter` / desktop `RECITERS`.
 * The [id] doubles as the bundled audio resource's stem: the full athan lives at
 * `res/raw/athan_<id>` and the trimmed closed-app alert clip at
 * `res/raw/athan_<id>_notif`. The `none` id disables athan playback.
 *
 * Android resource names allow only `[a-z0-9_]`, so where iOS uses
 * `athan-makkah.mp3` this uses the resource name `athan_makkah`. The audio files
 * are git-ignored and absent until the owner adds them, exactly like iOS; every
 * lookup here resolves by name at runtime and tolerates a missing resource.
 */
data class Reciter(val id: String, val name: String, val who: String)

object ReciterCatalog {
    /** The id used to turn athan off. */
    const val NONE_ID = "none"

    /** The default reciter (matches iOS / desktop). */
    const val DEFAULT_ID = "makkah"

    val reciters: List<Reciter> = listOf(
        Reciter("makkah", "Makkah · Al-Haram", "Sheikh Ali Mulla"),
        Reciter("madina", "Madina · An-Nabawi", "Sheikh Essam Bukhari"),
        Reciter("alaqsa", "Al-Aqsa · Jerusalem", "Sheikh Abu Ikrima"),
        Reciter("egypt", "Egypt · Cairo", "Sheikh Mahmoud Abd al-Hakam"),
        Reciter(NONE_ID, "No Athan", ""),
    )

    /** Display name for a reciter id. */
    fun name(id: String): String =
        reciters.firstOrNull { it.id == id }?.name ?: "Makkah · Al-Haram"

    /** True for one of the bundled ids above (excludes custom / unknown ids). */
    fun isBundled(id: String): Boolean = reciters.any { it.id == id }

    /**
     * The `res/raw` resource name for the full athan of a bundled reciter, or
     * null for `none` / an unknown id. The resource itself may still be absent.
     */
    fun audioResName(id: String): String? {
        if (id == NONE_ID || !isBundled(id)) return null
        return "athan_$id"
    }

    /** The `res/raw` resource name for the short dua played after the athan. */
    const val DUA_RES_NAME = "dua_after_athan"

    /**
     * The `res/raw` resource name for the trimmed closed-app alert clip, used as
     * a per-reciter notification channel sound. Null for `none` / unknown ids.
     */
    fun notificationSoundResName(id: String): String? {
        val stem = audioResName(id) ?: return null
        return "${stem}_notif"
    }

    /**
     * Resolve a `res/raw` resource name to its id, or 0 when the file is absent
     * (the audio assets are git-ignored and ship absent). Callers treat 0 as
     * "no asset" and fall back gracefully.
     */
    fun rawResId(context: Context, resName: String?): Int {
        if (resName.isNullOrEmpty()) return 0
        return context.resources.getIdentifier(resName, "raw", context.packageName)
    }
}
