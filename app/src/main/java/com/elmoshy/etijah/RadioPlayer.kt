package com.elmoshy.etijah

import android.content.ComponentName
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
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

const val RADIO_URL = "https://stream.radiojar.com/8s5u5tpdtwzuv"
const val RADIO_NAME = "إذاعة القرآن الكريم من القاهرة"

class RadioState {
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var controller: MediaController? = null

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying || c.playWhenReady) {
            c.pause()
            c.playWhenReady = false
            return
        }
        if (c.mediaItemCount == 0 || c.currentMediaItem?.localConfiguration?.uri?.toString() != RADIO_URL) {
            c.setMediaItem(
                MediaItem.Builder().setUri(RADIO_URL)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(RADIO_NAME).setArtist("الإذاعة المصرية").build())
                    .build()
            )
            c.prepare()
        }
        c.playWhenReady = true
        c.play()
    }
}

@Composable
fun rememberRadio(): RadioState {
    val ctx = LocalContext.current
    val s = remember { RadioState() }
    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, RadioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                if (future.isCancelled) return@addListener
                val c = future.get()
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) { s.playing = isPlaying }
                    override fun onPlaybackStateChanged(state: Int) {
                        s.buffering = state == Player.STATE_BUFFERING
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        // try to recover
                        runCatching {
                            c.seekToDefaultPosition()
                            c.prepare()
                            c.playWhenReady = true
                        }
                    }
                })
                s.playing = c.isPlaying
                s.buffering = c.playbackState == Player.STATE_BUFFERING
                s.controller = c
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }
    return s
}
