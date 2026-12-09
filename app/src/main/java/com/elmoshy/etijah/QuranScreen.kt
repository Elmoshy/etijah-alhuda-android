package com.elmoshy.etijah

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class Reciter(val id: String, val name: String, val server: String)
private val reciters = listOf(
    Reciter("afs", "مشاري العفاسي", "https://server8.mp3quran.net/afs/"),
    Reciter("basit", "عبد الباسط عبد الصمد", "https://server7.mp3quran.net/basit/"),
    Reciter("husr", "محمود خليل الحصري", "https://server13.mp3quran.net/husr/"),
    Reciter("minsh", "محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/"),
)

private fun audioUrl(reciter: Reciter, surah: Int) = "${reciter.server}${String.format("%03d", surah)}.mp3"
private fun localAudioFile(ctx: Context, reciterId: String, surah: Int) = File(ctx.filesDir, "quran_audio/${reciterId}_${String.format("%03d", surah)}.mp3")

private fun fetchSurahText(ctx: Context, n: Int): List<Pair<Int, String>> {
    val cache = File(ctx.cacheDir, "quran_$n.txt")
    val parse = { raw: String ->
        val root = JSONObject(raw)
        val data = root.opt("data")
        val arr = when (data) {
            is org.json.JSONArray -> data.optJSONObject(0)?.optJSONArray("ayahs")
            is JSONObject -> data.optJSONArray("ayahs")
            else -> null
        }
        val out = ArrayList<Pair<Int, String>>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add((o.optInt("numberInSurah", i + 1)) to o.optString("text"))
            }
        }
        out
    }
    try { if (cache.exists()) { val cached = parse(cache.readText()); if (cached.isNotEmpty()) return cached } } catch (_: Exception) { }
    val c = URL("https://api.alquran.cloud/v1/surah/$n/editions/quran-uthmani").openConnection() as HttpURLConnection
    c.connectTimeout = 10000; c.readTimeout = 15000; c.setRequestProperty("User-Agent", "EtijahAlhuda/1.0")
    val raw = c.inputStream.bufferedReader().use { it.readText() }
    val out = parse(raw)
    if (out.isNotEmpty()) runCatching { cache.writeText(raw) }
    return out
}

@Composable
fun QuranScreen(state: AppState) {
    val ctx = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0 سور, 1 قراءة, 2 تلاوة
    var openSurah by remember { mutableStateOf<Int?>(state.lastSurah.takeIf { it > 0 }) }
    var openedFromContinue by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    if (openSurah != null) {
        SurahReader(state, openSurah!!, startAt = if (openedFromContinue && openSurah == state.lastSurah) state.lastAyah else 1) { openSurah = null; openedFromContinue = false }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Text("القرآن الكريم", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("السور", "الأجزاء", "التلاوة").forEachIndexed { i, label ->
                val on = mode == i
                Button(onClick = { mode = i }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)) { Text(label) }
            }
        }
        Spacer(Modifier.height(10.dp))
        when (mode) {
            0 -> {
                val last = state.lastSurah
                val meta = QuranData.surahs.firstOrNull { it.n == last }
                if (meta != null) {
                    Surface(shape = RoundedCornerShape(16.dp), color = C.S2, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clickable { openedFromContinue = true; openSurah = last }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bookmark, null, tint = C.Gold)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("متابعة القراءة", color = C.Gold, fontWeight = FontWeight.Bold)
                                Text("سورة ${meta.name} — آية ${state.lastAyah}", color = C.Tx, fontSize = 14.sp)
                            }
                            Icon(Icons.Rounded.ChevronLeft, null, tint = C.Gold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("ابحث عن سورة", color = C.Dim) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = C.Tx, unfocusedTextColor = C.Tx, focusedBorderColor = C.Gold, unfocusedBorderColor = C.Edge), singleLine = true)
                val list = QuranData.surahs.filter { query.isBlank() || it.name.contains(query.trim()) || it.n.toString() == query.trim() }
                LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list) { s ->
                        Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { openedFromContinue = false; openSurah = s.n }) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                    Surface(shape = CircleShape, color = C.S2, modifier = Modifier.size(42.dp)) {}
                                    Text("${s.n}", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${s.type} • ${s.ayahs} آية", color = C.Dim, fontSize = 12.sp)
                                }
                                if (s.n == state.lastSurah) Icon(Icons.Rounded.Bookmark, null, tint = C.Gold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            1 -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QuranData.juzs) { j ->
                    Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(j.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(j.surahs, color = C.Dim, fontSize = 13.sp)
                        }
                    }
                }
            }
            else -> QuranAudio(state)
        }
    }
}

@Composable
private fun SurahReader(state: AppState, surahN: Int, startAt: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var ayahs by remember(surahN) { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var error by remember(surahN) { mutableStateOf(false) }
    var loading by remember(surahN) { mutableStateOf(true) }
    val meta = QuranData.surahs.firstOrNull { it.n == surahN }
    val listState = rememberLazyListState()

    LaunchedEffect(surahN) {
        loading = true; error = false
        try {
            ayahs = withContext(Dispatchers.IO) { fetchSurahText(ctx, surahN) }
            error = ayahs.isEmpty()
        } catch (_: Exception) { error = true }
        loading = false
        val idx = ayahs.indexOfFirst { it.first == startAt }.coerceAtLeast(0)
        if (idx > 0) listState.scrollToItem(idx + 1) // +1 for header
        state.saveLastRead(surahN, startAt)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, "رجوع", tint = C.Gold) }
            Text("سورة ${meta?.name ?: surahN}", color = C.Tx, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { state.applyQuranFontSize(state.quranFontSize - 2) }) { Icon(Icons.Rounded.Remove, "تصغير", tint = C.Gold) }
            IconButton(onClick = { state.applyQuranFontSize(state.quranFontSize + 2) }) { Icon(Icons.Rounded.Add, "تكبير", tint = C.Gold) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = C.Gold)
                error -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("تعذر تحميل السورة. تحقق من الاتصال بالإنترنت.", color = C.Dim, modifier = Modifier.padding(20.dp), textAlign = TextAlign.Center)
                    OutlinedButton(onClick = { loading = true; error = false }) { Text("إعادة المحاولة", color = C.Gold) }
                }
                else -> LazyColumn(state = listState, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        Text("${meta?.type ?: ""} • ${meta?.ayahs ?: ayahs.size} آية", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        if (surahN != 1 && surahN != 9) {
                            Spacer(Modifier.height(10.dp))
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = C.Tx, fontSize = (state.quranFontSize + 4).sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = KoKhalayaFont)
                        }
                    }
                    items(ayahs) { (num, text) ->
                        Surface(shape = RoundedCornerShape(14.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { state.saveLastRead(surahN, num) }) {
                            Column(Modifier.padding(14.dp)) {
                                Text(text, color = C.Tx, fontSize = state.quranFontSize.sp, lineHeight = (state.quranFontSize * 1.9f).sp, fontFamily = KoKhalayaFont, textAlign = TextAlign.Justify)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("﴿$num﴾", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.weight(1f))
                                    if (state.lastSurah == surahN && state.lastAyah == num) Text("آخر موضع", color = C.Dim, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranAudio(state: AppState) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var reciter by remember { mutableStateOf(reciters.firstOrNull { it.id == prefs.quranReciter } ?: reciters[0]) }
    var query by remember { mutableStateOf("") }
    var playingN by remember { mutableStateOf<Int?>(null) }
    var loadingN by remember { mutableStateOf<Int?>(null) }
    var playError by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var downloadTarget by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) { onDispose { player?.release(); player = null } }

    fun play(n: Int) {
        playError = null; loadingN = n; playingN = n
        try {
            player?.release()
            val mp = MediaPlayer()
            player = mp
            val local = localAudioFile(ctx, reciter.id, n)
            if (local.exists()) mp.setDataSource(local.absolutePath) else mp.setDataSource(audioUrl(reciter, n))
            mp.setOnPreparedListener { loadingN = null; runCatching { it.start() }.onFailure { playError = "تعذر تشغيل التلاوة"; loadingN = null } }
            mp.setOnCompletionListener {
                // next surah
                val next = n + 1
                if (next <= 114) play(next) else { playingN = null; loadingN = null }
            }
            mp.setOnErrorListener { _, _, _ -> playError = "تعذر تشغيل التلاوة. تحقق من الاتصال."; loadingN = null; playingN = null; true }
            mp.prepareAsync()
        } catch (_: Exception) { playError = "تعذر تشغيل التلاوة."; loadingN = null }
    }
    fun stop() { try { player?.stop() } catch (_: Exception) { }; player?.release(); player = null; playingN = null; loadingN = null }

    fun saveToApp(n: Int) {
        val target = localAudioFile(ctx, reciter.id, n)
        target.parentFile?.mkdirs()
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val conn = URL(audioUrl(reciter, n)).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000; conn.readTimeout = 30000
                    conn.inputStream.use { inp -> target.outputStream().use { out -> inp.copyTo(out) } }
                }
                Toast.makeText(ctx, "تم حفظ السورة داخل التطبيق", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(ctx, "فشل التحميل. تحقق من الاتصال.", Toast.LENGTH_SHORT).show(); runCatching { target.delete() } }
        }
    }

    fun saveToPhone(n: Int) {
        val name = "سورة-${QuranData.surahs.getOrNull(n-1)?.name ?: n}-${reciter.name}.mp3"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/EtijahQuran")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException()
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val conn = URL(audioUrl(reciter, n)).openConnection() as HttpURLConnection
                            conn.connectTimeout = 15000; conn.readTimeout = 30000
                            resolver.openOutputStream(uri).use { out ->
                                conn.inputStream.use { inp -> inp.copyTo(out!!) }
                            }
                            values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
                            resolver.update(uri, values, null, null)
                        }
                        Toast.makeText(ctx, "تم الحفظ في التنزيلات", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        runCatching { resolver.delete(uri, null, null) }
                        Toast.makeText(ctx, "فشل التحميل. تحقق من الاتصال.", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                val req = DownloadManager.Request(Uri.parse(audioUrl(reciter, n)))
                    .setTitle(name)
                    .setDescription("تحميل تلاوة ${reciter.name}")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "EtijahQuran/$name")
                (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                Toast.makeText(ctx, "بدأ التحميل إلى التنزيلات", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) { Toast.makeText(ctx, "تعذر بدء التحميل", Toast.LENGTH_SHORT).show() }
    }

    if (downloadTarget != null) {
        val n = downloadTarget!!
        val sName = QuranData.surahs.getOrNull(n - 1)?.name ?: "$n"
        AlertDialog(
            onDismissRequest = { downloadTarget = null },
            confirmButton = {},
            title = { Text("تحميل سورة $sName", color = C.Tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر مكان حفظ التلاوة (${reciter.name})", color = C.Dim, fontSize = 13.sp)
                    Button(onClick = { downloadTarget = null; saveToApp(n) }, modifier = Modifier.fillMaxWidth()) { Text("حفظ داخل التطبيق (أوفلاين)") }
                    OutlinedButton(onClick = { downloadTarget = null; saveToPhone(n) }, modifier = Modifier.fillMaxWidth()) { Text("حفظ على الهاتف (التنزيلات)", color = C.Gold) }
                }
            },
            containerColor = C.S1
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            reciters.forEach { r ->
                val on = r.id == reciter.id
                Button(onClick = { reciter = r; prefs.quranReciter = r.id; stop() }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)) {
                    Text(r.name.split(" ").take(2).joinToString(" "), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        if (playError != null) Text(playError!!, color = C.Gold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("ابحث عن سورة", color = C.Dim) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = C.Tx, unfocusedTextColor = C.Tx, focusedBorderColor = C.Gold, unfocusedBorderColor = C.Edge), singleLine = true)
        val list = QuranData.surahs.filter { query.isBlank() || it.name.contains(query.trim()) || it.n.toString() == query.trim() }
        LazyColumn(contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { s ->
                val isThis = playingN == s.n
                val isLoading = loadingN == s.n
                val downloaded = localAudioFile(ctx, reciter.id, s.n).exists()
                Surface(shape = RoundedCornerShape(16.dp), color = if (isThis) C.S2 else C.S1, border = BorderStroke(1.dp, if (isThis) C.Gold else C.Edge), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledIconButton(onClick = { if (isThis && player?.isPlaying == true) { player?.pause(); playingN = s.n } else if (isThis && player != null) { player?.start() } else play(s.n) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.Gold, contentColor = C.OnGold)) {
                            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = C.OnGold, strokeWidth = 2.dp)
                            else Icon(if (isThis && player?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("${s.ayahs} آية • ${reciter.name}" + if (downloaded) " • محفوظة" else "", color = C.Dim, fontSize = 12.sp)
                        }
                        if (isThis) {
                            IconButton(onClick = { if (s.n > 1) play(s.n - 1) }) { Icon(Icons.Rounded.SkipNext, "السابق", tint = C.Dim) }
                            IconButton(onClick = { if (s.n < 114) play(s.n + 1) }) { Icon(Icons.Rounded.SkipPrevious, "التالي", tint = C.Dim) }
                        }
                        IconButton(onClick = { downloadTarget = s.n }) { Icon(Icons.Rounded.Download, "تحميل", tint = if (downloaded) C.Gold else C.Dim) }
                        if (isThis) IconButton(onClick = { stop() }) { Icon(Icons.Rounded.Stop, "إيقاف", tint = C.Dim) }
                    }
                }
            }
        }
    }
}
