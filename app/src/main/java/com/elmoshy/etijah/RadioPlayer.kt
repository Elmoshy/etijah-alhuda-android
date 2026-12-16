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
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

const val RADIO_URL = "https://stream.radiojar.com/8s5u5tpdtwzuv"
const val RADIO_NAME = "إذاعة القرآن الكريم من القاهرة"

/**
 * مشغّل واحد للتطبيق: إذاعة القرآن الكريم من القاهرة + تلاوات المصحف،
 * على نفس خدمة الخلفية (RadioService) عشان ميتنافسش مشغّلان على الصوت.
 */
class PlayerHub {
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var mediaId by mutableStateOf("")
    var controller: MediaController? = null
    var onEnded: (() -> Unit)? = null
    var onError: ((PlaybackException) -> Unit)? = null

    val radioPlaying: Boolean get() = playing && mediaId == "radio"

    private fun item(id: String, uri: Uri, title: String, artist: String) =
        MediaItem.Builder().setMediaId(id).setUri(uri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build()).build()

    private fun start(i: MediaItem) {
        val c = controller ?: return
        c.setMediaItem(i)
        c.prepare()
        c.playWhenReady = true
        c.play()
        mediaId = i.mediaId
    }

    fun toggleRadio() {
        val c = controller ?: return
        if (c.currentMediaItem?.mediaId == "radio") {
            if (c.isPlaying || c.playWhenReady) {
                c.pause()
                c.playWhenReady = false
            } else {
                c.playWhenReady = true
                c.play()
            }
        } else {
            start(item("radio", Uri.parse(RADIO_URL), RADIO_NAME, "الإذاعة المصرية"))
        }
    }

    fun toggle() = toggleRadio()

    fun playSurah(uri: Uri, id: String, title: String, artist: String) = start(item(id, uri, title, artist))

    /** تشغيل ملف السورة من موضع زمني محدد بعد تحميل عنصر الصوت */
    fun playSurahFrom(uri: Uri, id: String, title: String, artist: String, positionMs: Long) {
        val c = controller ?: return
        c.setMediaItem(item(id, uri, title, artist))
        c.prepare()
        c.seekTo(positionMs.coerceAtLeast(0L))
        c.playWhenReady = true
        c.play()
        mediaId = id
    }

    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs.coerceAtLeast(0L)) }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying || c.playWhenReady) {
            c.pause()
            c.playWhenReady = false
        } else {
            c.playWhenReady = true
            c.play()
        }
    }

    fun stop() {
        val c = controller ?: return
        c.stop()
        c.clearMediaItems()
        mediaId = ""
        playing = false
        buffering = false
    }

    fun stopQuran() {
        if (mediaId.startsWith("quran:")) stop()
    }
}

/** الاسم القديم، للتوافق مع أي كود بيستخدم النوع السابق. */
typealias RadioState = PlayerHub

@Composable
fun rememberHub(): PlayerHub {
    val ctx = LocalContext.current
    val s = remember { PlayerHub() }
    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, RadioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                if (future.isCancelled) return@addListener
                val c = future.get()
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) { s.playing = isPlaying }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        s.mediaId = mediaItem?.mediaId ?: ""
                    }
                    override fun onPlaybackStateChanged(state: Int) {
                        s.buffering = state == Player.STATE_BUFFERING
                        if (state == Player.STATE_ENDED) s.onEnded?.invoke()
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        s.buffering = false
                        s.playing = false
                        if (s.mediaId != "radio") s.onError?.invoke(error)
                    }
                })
                s.playing = c.isPlaying
                s.buffering = c.playbackState == Player.STATE_BUFFERING
                s.mediaId = c.currentMediaItem?.mediaId ?: ""
                s.controller = c
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }
    return s
}

@Composable
fun rememberRadio(): PlayerHub = rememberHub()
