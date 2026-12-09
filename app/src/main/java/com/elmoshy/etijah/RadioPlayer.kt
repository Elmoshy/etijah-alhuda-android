package com.elmoshy.etijah

import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

const val RADIO_URL = "https://stream.radiojar.com/8s5u5tpdtwzuv"

/** مشغّل واحد للتطبيق: إذاعة القرآن الكريم من القاهرة + تلاوات المصحف (نفس خدمة الخلفية) */
class PlayerHub {
    var playing by mutableStateOf(false)
    var mediaId by mutableStateOf("")
    var controller: MediaController? = null
    var onEnded: (() -> Unit)? = null

    val radioPlaying: Boolean get() = playing && mediaId == "radio"

    private fun item(id: String, uri: Uri, title: String, artist: String) =
        MediaItem.Builder().setMediaId(id).setUri(uri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build()).build()

    private fun start(i: MediaItem) {
        val c = controller ?: return
        c.setMediaItem(i)
        c.prepare()
        c.play()
        mediaId = i.mediaId
    }

    fun toggleRadio() {
        val c = controller ?: return
        if (c.currentMediaItem?.mediaId == "radio") { if (c.isPlaying) c.pause() else c.play() }
        else start(item("radio", Uri.parse(RADIO_URL), "إذاعة القرآن الكريم من القاهرة", "اتجاه الهدى"))
    }

    fun toggle() = toggleRadio()

    fun playSurah(uri: Uri, id: String, title: String, artist: String) = start(item(id, uri, title, artist))

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }
}

@Composable
fun rememberHub(): PlayerHub {
    val ctx = LocalContext.current
    val s = remember { PlayerHub() }
    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, RadioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val c = future.get()
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { s.playing = isPlaying }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { s.mediaId = mediaItem?.mediaId ?: "" }
                override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) s.onEnded?.invoke() }
            })
            s.playing = c.isPlaying
            s.mediaId = c.currentMediaItem?.mediaId ?: ""
            s.controller = c
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }
    return s
}

@Composable
fun rememberRadio(): PlayerHub = rememberHub()
