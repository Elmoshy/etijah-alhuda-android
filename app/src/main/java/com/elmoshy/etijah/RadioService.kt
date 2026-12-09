package com.elmoshy.etijah

import android.app.PendingIntent
import android.content.Intent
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

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus= */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    reconnect?.let { handler.removeCallbacks(it) }
                    reconnect = null
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // إعادة اتصال تلقائية للبث المباشر فقط؛ خطأ تلاوة لا يحوّل التشغيل للإذاعة.
                val current = player.currentMediaItem
                val isRadio = current?.mediaId == "radio" ||
                    current?.localConfiguration?.uri?.toString() == RADIO_URL
                if (!isRadio) return
                reconnect?.let { handler.removeCallbacks(it) }
                reconnect = Runnable {
                    val item = player.currentMediaItem ?: MediaItem.fromUri(RADIO_URL)
                    player.setMediaItem(item)
                    player.prepare()
                    player.playWhenReady = true
                }
                handler.postDelayed(reconnect!!, 3000)
            }
        })
        val open = PendingIntent.getActivity(
            this, 10, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
