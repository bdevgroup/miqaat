package com.developbettersolutions.miqaat.audio

import android.content.Context
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * A user-uploaded athan recording, the Android counterpart of the iOS
 * `CustomReciter`. The original audio is copied into the app's internal files
 * (`filesDir/custom-athans/`) and played in-app by [AthanPlayer]; only this
 * metadata is persisted (as JSON in SharedPreferences). Closed-app alert sounds
 * for custom reciters fall back to the default channel sound, because a
 * notification channel can only sound a bundled `res/raw` resource.
 */
data class CustomReciter(
    /** `custom:<uuid>`; the prefix keeps it from colliding with a bundled id. */
    val id: String,
    val name: String,
    /** Filename under `filesDir/custom-athans/` (keeps the picked extension). */
    val audioFile: String,
) {
    companion object {
        const val ID_PREFIX = "custom:"
        fun isCustom(reciterId: String): Boolean = reciterId.startsWith(ID_PREFIX)
    }
}

/**
 * Owns the user's custom athans: persistence, the on-disk copies, and the
 * lookups the player and Settings need. A single process-wide instance so the
 * player, view model and UI all resolve a custom id against the same state.
 */
class CustomReciterStore private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _reciters = MutableStateFlow(load())
    val reciters: StateFlow<List<CustomReciter>> = _reciters.asStateFlow()

    // --- Lookup --------------------------------------------------------------

    fun reciter(id: String): CustomReciter? = _reciters.value.firstOrNull { it.id == id }

    /** The raw display name, or null if [id] is not a known custom reciter. */
    fun displayName(id: String): String? = reciter(id)?.name

    /** The playable file [Uri] for a custom reciter, if the file still exists. */
    fun audioUri(id: String): Uri? {
        val r = reciter(id) ?: return null
        val file = File(audioDir(), r.audioFile)
        return if (file.exists()) Uri.fromFile(file) else null
    }

    // --- Mutations -----------------------------------------------------------

    /**
     * Import a picked audio file: copy its bytes into internal storage, record
     * the reciter, and return its new id. Throws only if the source cannot be
     * read or copied.
     */
    suspend fun add(name: String, source: Uri): String = withContext(Dispatchers.IO) {
        val uuid = java.util.UUID.randomUUID().toString()
        val id = CustomReciter.ID_PREFIX + uuid
        val dir = audioDir().apply { mkdirs() }
        val ext = extensionOf(source).ifEmpty { "mp3" }
        val audioFile = "$uuid.$ext"
        val dest = File(dir, audioFile)

        appContext.contentResolver.openInputStream(source)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: throw java.io.IOException("Could not open the picked audio file.")

        val trimmed = name.trim().ifEmpty { "Athan" }
        val updated = _reciters.value + CustomReciter(id, trimmed, audioFile)
        _reciters.value = updated
        save(updated)
        id
    }

    fun remove(id: String) {
        val r = reciter(id) ?: return
        File(audioDir(), r.audioFile).delete()
        val updated = _reciters.value.filterNot { it.id == id }
        _reciters.value = updated
        save(updated)
    }

    // --- Persistence ---------------------------------------------------------

    private fun load(): List<CustomReciter> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CustomReciter(o.getString("id"), o.getString("name"), o.getString("audioFile"))
            }
        }.getOrDefault(emptyList())
    }

    private fun save(list: List<CustomReciter>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("audioFile", r.audioFile),
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun audioDir(): File = File(appContext.filesDir, "custom-athans")

    private fun extensionOf(uri: Uri): String {
        // Prefer the content-resolver's MIME type; fall back to the path suffix.
        val fromMime = appContext.contentResolver.getType(uri)
            ?.let { android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrEmpty()) return fromMime
        val path = uri.lastPathSegment ?: return ""
        return path.substringAfterLast('.', "")
    }

    companion object {
        private const val PREFS = "miqaat_custom_reciters"
        private const val KEY = "custom_reciters"

        @Volatile
        private var instance: CustomReciterStore? = null

        fun get(context: Context): CustomReciterStore =
            instance ?: synchronized(this) {
                instance ?: CustomReciterStore(context).also { instance = it }
            }
    }
}
