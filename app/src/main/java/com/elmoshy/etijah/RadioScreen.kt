package com.elmoshy.etijah

import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RadioScreen() {
    val ctx = LocalContext.current
    val tabs = remember { Countries.all.map { it.name } + "القرآن" }
    var tab by remember { mutableIntStateOf(0) }
    var stations by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf<Station?>(null) }
    var playing by remember { mutableStateOf(false) }
    var playError by remember { mutableStateOf<String?>(null) }
    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, RadioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val c = future.get()
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
                override fun onPlayerError(e: PlaybackException) {
                    playing = false
                    playError = "تعذّر تشغيل الإذاعة — جرّب غيرها"
                }
            })
            playing = c.isPlaying
            controller = c
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }

    LaunchedEffect(tab, reload) {
        loading = true
        error = false
        val list = withContext(Dispatchers.IO) {
            if (tab < Countries.all.size) RadioApi.top(Countries.all[tab]) else RadioApi.quran()
        }
        stations = list
        error = list.isEmpty()
        loading = false
    }

    fun play(s: Station) {
        val c = controller ?: return
        playError = null
        current = s
        c.setMediaItem(
            MediaItem.Builder()
                .setUri(s.url)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(s.name).setArtist("اتجاه الهدى").build())
                .build()
        )
        c.prepare()
        c.play()
    }

    Column(Modifier.fillMaxSize()) {
        Text("الراديو", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        Text(
            if (tab < Countries.all.size) "الأكثر استماعًا في ${Countries.all[tab].name}"
            else "إذاعات القرآن الكريم — MP3Quran",
            color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp)
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { i, label ->
                val on = tab == i
                Button(
                    onClick = { tab = i }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text(label, fontSize = 13.sp, maxLines = 1) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = C.Gold)
                error -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("تعذّر تحميل الإذاعات — اتأكد من النت", color = C.Dim, modifier = Modifier.padding(20.dp))
                    OutlinedButton(onClick = { reload++ }) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إعادة المحاولة", color = C.Gold)
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stations) { s ->
                        val on = current?.url == s.url
                        Surface(
                            shape = RoundedCornerShape(16.dp), color = if (on) C.S2 else C.S1,
                            border = BorderStroke(1.dp, if (on) C.Gold else Color(0x10FFFFFF)),
                            modifier = Modifier.fillMaxWidth().clickable { play(s) }
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 40.dp), verticalArrangement = Arrangement.Center) {
                                Text(s.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                if (s.info.isNotBlank()) Text(s.info, color = C.Dim, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        current?.let { s ->
            Surface(shape = RoundedCornerShape(20.dp), color = C.S2, border = BorderStroke(1.dp, Color(0x1AFFFFFF)), modifier = Modifier.fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 12.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledIconButton(
                        onClick = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                        modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.Gold, contentColor = C.OnGold)
                    ) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "إيقاف مؤقت" else "تشغيل") }
                    Column(Modifier.weight(1f)) {
                        Text(s.name, color = C.Tx, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(playError ?: "بث مباشر", color = if (playError != null) C.Gold else C.Dim, fontSize = 12.sp, maxLines = 2)
                    }
                }
            }
        }
    }
}
