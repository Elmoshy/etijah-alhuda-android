package com.elmoshy.etijah

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class RadioService : MediaSessionService() {
    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private var reconnect: Runnable? = null
    private var retryDelayMs = INITIAL_RETRY_MS
    private var connectivity: ConnectivityManager? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            handler.post {
                val player = session?.player ?: return@post
                if (isRadio(player) && player.playWhenReady) {
                    cancelReconnect()
                    player.prepare()
                    player.play()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    retryDelayMs = INITIAL_RETRY_MS
                    cancelReconnect()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem?.mediaId != RADIO_ID) cancelReconnect()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) cancelReconnect()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (isRadio(player) && player.playWhenReady) scheduleReconnect(player)
            }
        })

        val open = PendingIntent.getActivity(
            this, 10, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        session = MediaSession.Builder(this, player).setSessionActivity(open).build()

        connectivity = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback) }
    }

    private fun isRadio(player: Player): Boolean =
        player.currentMediaItem?.let { it.mediaId == RADIO_ID || it.localConfiguration?.uri?.toString() == RADIO_URL } == true

    private fun scheduleReconnect(player: Player) {
        cancelReconnect()
        val delay = retryDelayMs
        retryDelayMs = (retryDelayMs * 2).coerceAtMost(MAX_RETRY_MS)
        reconnect = Runnable {
            if (player.playWhenReady && isRadio(player)) {
                player.prepare()
                player.play()
            }
        }
        handler.postDelayed(reconnect!!, delay)
    }

    private fun cancelReconnect() {
        reconnect?.let(handler::removeCallbacks)
        reconnect = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        cancelReconnect()
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        connectivity = null
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }

    private companion object {
        const val RADIO_ID = "radio"
        const val INITIAL_RETRY_MS = 3_000L
        const val MAX_RETRY_MS = 30_000L
    }
}
