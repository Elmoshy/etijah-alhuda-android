package com.elmoshy.etijah

import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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

/** أوضاع القائمة: دولة / قرآن / مفضلة / بحث */
private sealed interface RadioMode {
    data class CountryMode(val country: Country) : RadioMode
    object Quran : RadioMode
    object Favorites : RadioMode
}

@Composable
fun RadioScreen(state: AppState) {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf<RadioMode>(RadioMode.CountryMode(Cities.all[state.cityIndex].country)) }
    var stations by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var limit by remember { mutableIntStateOf(30) }
    var query by remember { mutableStateOf("") }
    var current by remember { mutableStateOf<Station?>(null) }
    var playing by remember { mutableStateOf(false) }
    var playError by remember { mutableStateOf<String?>(null) }
    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(Unit) {
        val token = SessionToken(ctx, ComponentName(ctx, RadioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                if (future.isCancelled) return@addListener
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
            } catch (e: Exception) {
                // الشاشة قفلت قبل ما الاتصال يخلص
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { MediaController.releaseFuture(future) }
    }

    LaunchedEffect(mode, limit, reload) {
        loading = true
        error = false
        val m = mode
        val list = when (m) {
            is RadioMode.CountryMode -> withContext(Dispatchers.IO) { RadioApi.stations(m.country, limit) }
            RadioMode.Quran -> withContext(Dispatchers.IO) { RadioApi.quran() }
            RadioMode.Favorites -> state.favorites.toList()
        }
        stations = list
        error = list.isEmpty() && m !is RadioMode.Favorites
        loading = false
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length >= 2) {
            loading = true
            val list = withContext(Dispatchers.IO) { RadioApi.search(q) }
            stations = list
            error = list.isEmpty()
            loading = false
        }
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

    val subtitle = when (val m = mode) {
        is RadioMode.CountryMode -> "الأكثر استماعًا في ${m.country.name}"
        RadioMode.Quran -> "إذاعات القرآن الكريم — MP3Quran"
        RadioMode.Favorites -> "المفضلة (${state.favorites.size})"
    }

    Column(Modifier.fillMaxSize()) {
        Text("الراديو", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        Text(
            if (query.trim().length >= 2) "نتائج البحث عن «${query.trim()}»" else subtitle,
            color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("ابحث عن إذاعة بالاسم…", color = C.Dim) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = C.Dim) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = C.Tx, unfocusedTextColor = C.Tx,
                focusedBorderColor = C.Gold, unfocusedBorderColor = Color(0x20FFFFFF)
            ),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Countries.all) { country ->
                val on = (mode as? RadioMode.CountryMode)?.country?.id == country.id && query.isBlank()
                Button(
                    onClick = { query = ""; limit = 30; mode = RadioMode.CountryMode(country) },
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text(country.name, maxLines = 1) }
            }
            item {
                val on = mode is RadioMode.Quran && query.isBlank()
                Button(
                    onClick = { query = ""; mode = RadioMode.Quran },
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text("القرآن", maxLines = 1) }
            }
            item {
                val on = mode is RadioMode.Favorites && query.isBlank()
                Button(
                    onClick = { query = ""; mode = RadioMode.Favorites },
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text("المفضلة", maxLines = 1) }
            }
        }
        Spacer(Modifier.height(8.dp))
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
                stations.isEmpty() && mode is RadioMode.Favorites -> Text(
                    "لسه ما ضفتش إذاعات للمفضلة — دوس النجمة جنب أي إذاعة",
                    color = C.Dim, modifier = Modifier.align(Alignment.Center).padding(20.dp)
                )
                else -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stations) { s ->
                        val on = current?.url == s.url
                        val fav = state.isFavorite(s)
                        Surface(
                            shape = RoundedCornerShape(16.dp), color = if (on) C.S2 else C.S1,
                            border = BorderStroke(1.dp, if (on) C.Gold else Color(0x10FFFFFF)),
                            modifier = Modifier.fillMaxWidth().clickable { play(s) }
                        ) {
                            Row(
                                Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                                    Text(s.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                    if (s.info.isNotBlank()) Text(s.info, color = C.Dim, fontSize = 13.sp)
                                }
                                IconButton(onClick = { state.toggleFavorite(s) }) {
                                    Icon(
                                        if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "مفضلة",
                                        tint = if (fav) C.Gold else C.Dim
                                    )
                                }
                            }
                        }
                    }
                    val m = mode
                    if (m is RadioMode.CountryMode && query.isBlank() && stations.size >= limit) {
                        item {
                            OutlinedButton(onClick = { limit += 30 }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text("عرض إذاعات أكتر", color = C.Gold)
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
