package com.developbettersolutions.miqaat.audio

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A snapshot of what the radio player is doing, surfaced to the UI. */
data class RadioState(
    /** The station currently loaded (playing or buffering), or null when stopped. */
    val stationId: String? = null,
    /** True while the stream is connecting / rebuffering (no audio yet). */
    val isBuffering: Boolean = false,
    /** True once audio is actually flowing. */
    val isPlaying: Boolean = false,
    /** The station whose last playback attempt failed, or null. */
    val errorStationId: String? = null,
)

/**
 * Bridges the Compose UI to [RadioPlaybackService] through a [MediaController].
 * One station plays at a time; playback is strictly user-initiated. All methods
 * run on the application's main looper (where the controller is created), so the
 * UI can call them directly.
 *
 * Call [connect] when the screen appears and [release] when it leaves.
 */
class RadioController(context: Context) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(RadioState())
    val state: StateFlow<RadioState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    errorStationId = it.stationId,
                    isBuffering = false,
                    isPlaying = false,
                )
            }
        }
    }

    /** Connect to the playback service, attaching once the controller is ready. */
    fun connect() {
        if (future != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, RadioPlaybackService::class.java),
        )
        val f = MediaController.Builder(appContext, token).buildAsync()
        future = f
        f.addListener({
            val c = try {
                f.get()
            } catch (_: Exception) {
                return@addListener
            }
            controller = c
            c.addListener(listener)
            syncFromPlayer(c)
        }, MoreExecutors.directExecutor())
    }

    /** Start (or restart) a station's stream. No-op for an external-only station. */
    fun play(station: RadioStation) {
        val url = station.streamUrl ?: return
        val c = controller ?: return
        _state.update { it.copy(errorStationId = null) }
        val item = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name)
                    .setArtist(station.who)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build(),
            )
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.play()
    }

    fun stop() {
        controller?.apply {
            stop()
            clearMediaItems()
        }
        _state.update { it.copy(stationId = null, isBuffering = false, isPlaying = false) }
    }

    /** Toggle a station: stop it if it is the active one, otherwise start it. */
    fun toggle(station: RadioStation) {
        if (_state.value.stationId == station.id) stop() else play(station)
    }

    /** Disconnect the controller. Playback continues in the service if active. */
    fun release() {
        controller?.removeListener(listener)
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
    }

    private fun syncFromPlayer(player: Player) {
        val hasItem = player.currentMediaItem != null
        val id = player.currentMediaItem?.mediaId
        _state.update {
            it.copy(
                stationId = if (hasItem) id else null,
                isBuffering = hasItem && player.playbackState == Player.STATE_BUFFERING,
                isPlaying = player.isPlaying,
            )
        }
    }
}
