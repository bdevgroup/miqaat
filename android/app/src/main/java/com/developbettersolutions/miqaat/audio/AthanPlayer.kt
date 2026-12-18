package com.developbettersolutions.miqaat.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Plays the athan (and the short dua afterwards) through Media3 ExoPlayer,
 * mirroring the iOS `AthanPlayer`. Uses the alarm audio usage so the call to
 * prayer is heard even when the ringer is on silent, and releases the player
 * when playback finishes.
 *
 * Playback is foreground-only: it is triggered from the view model's per-second
 * tick, which the system pauses while the app is backgrounded. Reminders for the
 * closed-app case are handled by the notification scheduler, which sets a
 * per-reciter channel sound instead.
 *
 * The bundled athan/dua assets live in `res/raw`, are git-ignored and ship
 * absent (same as iOS); [play] resolves them at runtime and no-ops cleanly when
 * a resource is missing, so the app is simply silent until the owner adds files.
 */
class AthanPlayer(context: Context) {

    private val appContext = context.applicationContext

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _nowPlaying = MutableStateFlow<String?>(null)
    /** The reciter id currently sounding, for the UI to reflect. */
    val nowPlaying: StateFlow<String?> = _nowPlaying.asStateFlow()

    private var player: ExoPlayer? = null

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) stop()
        }
    }

    /**
     * Play the athan for [reciterId], then the dua, unless [withDua] is false
     * (the Settings preview). A `none` reciter is ignored. A custom reciter plays
     * its own recording with no dua, since that file is the user's whole athan.
     * If the bundled athan resource is absent this is a clean no-op.
     */
    fun play(reciterId: String, withDua: Boolean = true) {
        val sources = resolveSources(reciterId, withDua)
        if (sources.isEmpty()) return
        start(sources, reciterId)
    }

    /** A short preview from Settings: the athan only, no dua. */
    fun preview(reciterId: String) = play(reciterId, withDua = false)

    /** Stop immediately, clear the queue and release the player. */
    fun stop() {
        player?.let {
            it.removeListener(listener)
            it.release()
        }
        player = null
        _isPlaying.value = false
        _nowPlaying.value = null
    }

    // --- Internals -----------------------------------------------------------

    /** The ordered list of playable items for a reciter, or empty when absent. */
    private fun resolveSources(reciterId: String, withDua: Boolean): List<Uri> {
        if (reciterId == ReciterCatalog.NONE_ID) return emptyList()

        if (CustomReciter.isCustom(reciterId)) {
            val uri = CustomReciterStore.get(appContext).audioUri(reciterId) ?: return emptyList()
            return listOf(uri) // A custom recording is the user's complete athan.
        }

        val athanRes = ReciterCatalog.rawResId(appContext, ReciterCatalog.audioResName(reciterId))
        if (athanRes == 0) return emptyList()
        val sources = mutableListOf(rawUri(athanRes))
        if (withDua) {
            val duaRes = ReciterCatalog.rawResId(appContext, ReciterCatalog.DUA_RES_NAME)
            if (duaRes != 0) sources.add(rawUri(duaRes))
        }
        return sources
    }

    private fun start(sources: List<Uri>, reciterId: String) {
        stop()
        val exo = ExoPlayer.Builder(appContext).build().apply {
            // USAGE_ALARM so the call to prayer is heard even when the ringer is
            // on silent (the iOS `.playback` intent). Media3 only auto-handles
            // audio focus for USAGE_MEDIA/USAGE_GAME, so focus is left unmanaged
            // here; the athan is short and simply plays over other audio.
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_ALARM)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                    .build(),
                /* handleAudioFocus = */ false,
            )
            setMediaItems(sources.map { MediaItem.fromUri(it) })
            addListener(listener)
            prepare()
            playWhenReady = true
        }
        player = exo
        _nowPlaying.value = reciterId
        _isPlaying.value = true
    }

    private fun rawUri(resId: Int): Uri =
        Uri.parse("android.resource://${appContext.packageName}/$resId")
}
