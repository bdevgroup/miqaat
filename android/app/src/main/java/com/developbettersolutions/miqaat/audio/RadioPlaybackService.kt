package com.developbettersolutions.miqaat.audio

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Background playback for the live radio. Hosts a single [ExoPlayer] behind a
 * [MediaSession] so playback survives the app being backgrounded and surfaces
 * lock-screen / notification transport controls (an improvement over iOS, which
 * has no media session). Streams are user-initiated only; the radio never fires
 * at prayer time.
 *
 * The UI connects with a `MediaController` bound to this service's session token
 * and drives playback through it (set the station's media item, prepare, play).
 */
class RadioPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            // Request audio focus and pause/duck when another app takes it.
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            // Pause (not duck) playback when headphones are unplugged.
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    /**
     * When the user swipes the app away, stop the service if nothing is playing
     * so no dangling notification lingers. If audio is still playing, let it
     * continue in the background.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
