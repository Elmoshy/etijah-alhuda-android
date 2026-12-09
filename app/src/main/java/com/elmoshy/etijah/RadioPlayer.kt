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
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

const val RADIO_URL = "https://stream.radiojar.com/8s5u5tpdtwzuv"

/** إذاعة القرآن الكريم من القاهرة (نفس بث الموقع) */
class RadioState {
    var playing by mutableStateOf(false)
    var controller: MediaController? = null

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) { c.pause(); return }
        if (c.mediaItemCount == 0) {
            c.setMediaItem(
                MediaItem.Builder().setUri(RADIO_URL)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle("إذاعة القرآن الكريم من القاهرة").setArtist("اتجاه الهدى").build())
                    .build()
            )
            c.prepare()
        }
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
                })
                s.playing = c.isPlaying
                s.controller = c
            } catch (e: Exception) {
                // الشاشة قفلت قبل ما الاتصال يخلص
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }
    return s
}
