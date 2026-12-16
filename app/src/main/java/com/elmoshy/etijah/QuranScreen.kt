package com.elmoshy.etijah

import android.app.DownloadManager
import android.content.ContentValues
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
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

/** بداية كل جزء: (رقم السورة، رقم الآية) */
private val juzStarts = listOf(
    1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111,
    7 to 88, 8 to 41, 9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75,
    21 to 1, 23 to 1, 25 to 21, 27 to 56, 29 to 46, 33 to 31, 36 to 28, 39 to 32,
    41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
)

private fun audioUrl(reciter: Reciter, surah: Int) = "${reciter.server}${String.format("%03d", surah)}.mp3"
private fun localAudioFile(ctx: Context, reciterId: String, surah: Int) = File(ctx.filesDir, "quran_audio/${reciterId}_${String.format("%03d", surah)}.mp3")

private fun fetchSurahText(ctx: Context, n: Int): List<Pair<Int, String>> {
    // تخزين دائم داخل التطبيق (مش cache قابلة للمسح) عشان القراءة أوفلاين تفضل موجودة
    val cache = File(ctx.filesDir, "quran_text/quran_$n.txt").apply { parentFile?.mkdirs() }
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
fun QuranScreen(state: AppState, hub: PlayerHub) {
    val ctx = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0 سور, 1 قراءة, 2 تلاوة
    var openSurah by remember { mutableStateOf<Int?>(state.lastSurah.takeIf { it > 0 }) }
    var openAyah by remember { mutableIntStateOf(1) }
    var openedFromContinue by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    if (openSurah != null) {
        SurahReader(
            state = state,
            hub = hub,
            surahN = openSurah!!,
            startAt = if (openedFromContinue && openSurah == state.lastSurah) state.lastAyah else openAyah,
            onBack = { openSurah = null; openedFromContinue = false; openAyah = 1 },
            onNavigate = { n -> openSurah = n; openAyah = 1; openedFromContinue = false }
        )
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
                                Text("سورة ${meta.name} — آية ${state.lastAyah.arabized()}", color = C.Tx, fontSize = 14.sp)
                            }
                            Icon(Icons.Rounded.ChevronLeft, null, tint = C.Gold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                val bm = state.quranBookmark.split(":").mapNotNull { it.toIntOrNull() }
                if (bm.size == 2 && bm[0] in 1..114 && bm[1] >= 1 && !(bm[0] == state.lastSurah && bm[1] == state.lastAyah)) {
                    val bmMeta = QuranData.surahs.firstOrNull { it.n == bm[0] }
                    if (bmMeta != null) {
                        Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clickable { openedFromContinue = false; openAyah = bm[1]; openSurah = bm[0] }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bookmark, null, tint = C.Dim)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("علامتي المرجعية", color = C.Tx, fontWeight = FontWeight.Bold)
                                    Text("سورة ${bmMeta.name} — آية ${bm[1].arabized()}", color = C.Dim, fontSize = 14.sp)
                                }
                                Icon(Icons.Rounded.ChevronLeft, null, tint = C.Dim)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("ابحث عن سورة", color = C.Dim) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = C.Tx, unfocusedTextColor = C.Tx, focusedBorderColor = C.Gold, unfocusedBorderColor = C.Edge), singleLine = true)
                val list = QuranData.surahs.filter { query.isBlank() || it.name.contains(query.trim()) || it.n.toString() == query.trim() || it.n.arabized() == query.trim() }
                LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list) { s ->
                        Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { openedFromContinue = false; openAyah = 1; openSurah = s.n }) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                    Surface(shape = CircleShape, color = C.S2, modifier = Modifier.size(42.dp)) {}
                                    Text(s.n.arabized(), color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${s.type} • ${s.ayahs.arabized()} آية", color = C.Dim, fontSize = 12.sp)
                                }
                                if (s.n == state.lastSurah) Icon(Icons.Rounded.Bookmark, null, tint = C.Gold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            1 -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QuranData.juzs) { j ->
                    val start = juzStarts.getOrElse(j.n - 1) { 1 to 1 }
                    Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { openedFromContinue = false; openAyah = start.second; openSurah = start.first }) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(j.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(j.surahs, color = C.Dim, fontSize = 13.sp)
                            }
                            Icon(Icons.Rounded.ChevronLeft, null, tint = C.Gold)
                        }
                    }
                }
            }
            else -> QuranAudio(state, hub)
        }
    }
}

@Composable
private fun SurahReader(state: AppState, hub: PlayerHub, surahN: Int, startAt: Int, onBack: () -> Unit, onNavigate: (Int) -> Unit) {
    val ctx = LocalContext.current
    var ayahs by remember(surahN) { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var error by remember(surahN) { mutableStateOf(false) }
    var loading by remember(surahN) { mutableStateOf(true) }
    var retry by remember(surahN) { mutableIntStateOf(0) }
    var pageMode by remember(surahN) { mutableStateOf(false) }
    var playError by remember(surahN) { mutableStateOf<String?>(null) }
    val meta = QuranData.surahs.firstOrNull { it.n == surahN }
    val listState = rememberLazyListState()
    var currentAyah by remember(surahN) { mutableIntStateOf(startAt.coerceAtLeast(1)) }
    var readerReciter by remember { mutableStateOf(QuranAyahApi.Reciter("mahmoud-husary", "محمود خليل الحصري", "EG")) }
    var availableAyahReciters by remember { mutableStateOf<List<QuranAyahApi.Reciter>>(emptyList()) }
    var showReciterPicker by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        availableAyahReciters = withContext(Dispatchers.IO) {
            val egypt = runCatching { QuranAyahApi.reciters("EG").take(5) }.getOrDefault(emptyList())
            val saudi = runCatching { QuranAyahApi.reciters("SA").take(5) }.getOrDefault(emptyList())
            egypt + saudi
        }
        val savedCode = ctx.getSharedPreferences("quran_reader", Context.MODE_PRIVATE).getString("reciter_code", "mahmoud-husary")
        availableAyahReciters.firstOrNull { it.code == savedCode }?.let { readerReciter = it }
    }

    val continuousText = remember(ayahs, surahN) {
        buildAnnotatedString {
            if (surahN != 1 && surahN != 9) append("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n\n")
            ayahs.forEach { (num, text) ->
                append("$text ")
                withStyle(SpanStyle(color = C.Gold, fontWeight = FontWeight.Bold)) { append("﴿${num.arabized()}﴾ ") }
            }
        }
    }

    val audioScope = rememberCoroutineScope()
    var ayahAudioLoading by remember(surahN) { mutableIntStateOf(0) }
    var heardCount by remember(surahN) { mutableIntStateOf(QuranListeningHistory.all(ctx).size) }
    var showListeningHistory by remember { mutableStateOf(false) }
    var ayahTimings by remember(surahN, readerReciter.code) { mutableStateOf<List<Triple<Int, Long, Long>>>(emptyList()) }
    var trackingStartMs by remember(surahN) { mutableLongStateOf(0L) }
    // Keep the last observed position across pause/resume effect restarts.
    var lastTrackedPosition by remember(surahN, readerReciter.code) { mutableLongStateOf(0L) }
    fun readerQuranId() = "quran:${readerReciter.code}:$surahN"
    val isThisPlaying = hub.mediaId == readerQuranId() || hub.mediaId.startsWith("quran-clip:${readerReciter.code}:$surahN:")
    fun playClip(firstAyah: Int, lastAyah: Int, historyAyahs: IntRange) {
        if (ayahAudioLoading != 0) return
        playError = null
        ayahAudioLoading = firstAyah
        audioScope.launch {
            try {
                val clip = withContext(Dispatchers.IO) {
                    val recitation = QuranAyahApi.findTimedRecitation(readerReciter.code, surahN)
                        ?: throw IllegalStateException("لا توجد تلاوة متاحة بتوقيتات الآيات لهذا القارئ")
                    if (surahN !in recitation.surahs && recitation.surahs.isNotEmpty()) throw IllegalStateException("التلاوة لا تحتوي على هذه السورة")
                    val ayahSpec = if (firstAyah == lastAyah) firstAyah.toString() else "$firstAyah-$lastAyah"
                    QuranAyahApi.ayahClipUrl(recitation.code, surahN, ayahSpec)
                }
                val clipId = "quran-clip:${readerReciter.code}:$surahN:$firstAyah:$lastAyah"
                hub.onEnded = clipEnded@{
                    // Do not let a stale clip callback mark an ayah after playback switched elsewhere.
                    if (hub.mediaId != clipId) return@clipEnded
                    historyAyahs.forEach { QuranListeningHistory.recordCompleted(ctx, surahN, it) }
                    heardCount = QuranListeningHistory.all(ctx).size
                    ayahAudioLoading = 0
                    hub.mediaId = ""
                    hub.onEnded = null
                    hub.onError = null
                }
                hub.onError = {
                    if (hub.mediaId == clipId) {
                        ayahAudioLoading = 0
                        playError = "تعذر تشغيل مقطع الآية"
                        hub.onEnded = null
                        hub.onError = null
                    }
                }
                hub.playSurah(Uri.parse(clip), clipId, "سورة ${meta?.name ?: surahN} — الآية $firstAyah", readerReciter.name)
                ayahAudioLoading = 0
                state.saveLastRead(surahN, firstAyah)
                currentAyah = firstAyah
            } catch (e: Exception) {
                ayahAudioLoading = 0
                playError = e.message ?: "تعذر تجهيز التلاوة"
            }
        }
    }
    fun playThisSurah() {
        if (isThisPlaying) { hub.togglePlay(); return }
        if (ayahAudioLoading != 0) return
        val first = currentAyah.coerceIn(1, meta?.ayahs ?: ayahs.size)
        playError = null
        ayahAudioLoading = first
        audioScope.launch {
            try {
                val audio = withContext(Dispatchers.IO) {
                    val recitation = QuranAyahApi.findTimedRecitation(readerReciter.code, surahN)
                        ?: throw IllegalStateException("لا توجد تلاوة بتوقيتات لهذا القارئ في هذه السورة")
                    val timings = QuranAyahApi.allAyahTimings(recitation.code, surahN)
                    val start = timings.firstOrNull { it.first == first }?.second
                        ?: throw IllegalStateException("توقيت الآية الحالية غير متاح")
                    Triple(QuranAyahApi.surahAudioUrl(recitation.code, surahN), timings, start)
                }
                ayahTimings = audio.second
                trackingStartMs = audio.third
                lastTrackedPosition = audio.third
                hub.onEnded = { ayahAudioLoading = 0; hub.mediaId = "" }
                hub.onError = { ayahAudioLoading = 0; playError = "تعذر تشغيل التلاوة" }
                hub.playSurahFrom(Uri.parse(audio.first), readerQuranId(), "سورة ${meta?.name ?: surahN}", readerReciter.name, audio.third)
                ayahAudioLoading = 0
                state.saveLastRead(surahN, first)
            } catch (e: Exception) {
                ayahAudioLoading = 0
                playError = e.message ?: "تعذر تجهيز التلاوة"
            }
        }
    }
    fun playSingleAyah(num: Int) {
        if (hub.mediaId == "quran-clip:${readerReciter.code}:$surahN:$num:$num") { hub.togglePlay(); return }
        playClip(num, num, num..num)
    }
    LaunchedEffect(hub.mediaId, hub.playing, ayahTimings, trackingStartMs) {
        var lastObservedPosition = lastTrackedPosition.takeIf { it >= trackingStartMs } ?: trackingStartMs
        while (hub.playing && hub.mediaId == readerQuranId() && ayahTimings.isNotEmpty()) {
            val position = hub.controller?.currentPosition ?: 0L
            val current = ayahTimings.firstOrNull { position >= it.second && position < it.third }
            if (current != null && currentAyah != current.first) { currentAyah = current.first; state.saveLastRead(surahN, current.first) }
            val continuousPlayback = position >= lastObservedPosition && position - lastObservedPosition <= 2000L
            if (continuousPlayback) {
                val heard = QuranListeningHistory.all(ctx)
                ayahTimings.filter { it.second >= trackingStartMs && it.third > lastObservedPosition && it.third <= position }.forEach { timing ->
                    if ("$surahN:${timing.first}" !in heard) QuranListeningHistory.recordCompleted(ctx, surahN, timing.first)
                }
                heardCount = QuranListeningHistory.all(ctx).size
            }
            if (position > 0L) {
                lastObservedPosition = position
                lastTrackedPosition = position
            }
            delay(250)
        }
    }
    DisposableEffect(surahN) {
        onDispose { hub.onEnded = null; hub.onError = null }
    }

    LaunchedEffect(surahN, retry) {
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

    // احفظ موضع القراءة تلقائيًا أثناء التمرير، وليس عند الضغط على الآية فقط.
    LaunchedEffect(surahN, ayahs, pageMode) {
        if (!pageMode && ayahs.isNotEmpty()) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .collect { visibleIndex ->
                    val ayahNumber = ayahs.getOrNull(visibleIndex - 1)?.first
                    if (ayahNumber != null) {
                        currentAyah = ayahNumber
                        state.saveLastRead(surahN, ayahNumber)
                    }
                }
        }
    }

    if (showListeningHistory) {
        val historyItems = QuranListeningHistory.all(ctx).mapNotNull { key ->
            val parts = key.split(":").mapNotNull { it.toIntOrNull() }
            if (parts.size == 2) parts[0] to parts[1] else null
        }.sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        AlertDialog(
            onDismissRequest = { showListeningHistory = false },
            confirmButton = { TextButton(onClick = { showListeningHistory = false }) { Text("إغلاق") } },
            title = { Text("سجل الآيات المسموعة", color = C.Tx) },
            text = {
                if (historyItems.isEmpty()) Text("لم يتم تسجيل آيات مكتملة بعد", color = C.Dim)
                else Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    historyItems.forEach { item ->
                        val surahName = QuranData.surahs.getOrNull(item.first - 1)?.name ?: item.first.toString()
                        Text("سورة $surahName — الآية ${item.second.arabized()}", color = C.Tx, modifier = Modifier.padding(vertical = 5.dp))
                    }
                }
            },
            containerColor = C.S1
        )
    }
    if (showReciterPicker) {
        AlertDialog(
            onDismissRequest = { showReciterPicker = false },
            confirmButton = { TextButton(onClick = { showReciterPicker = false }) { Text("إغلاق") } },
            title = { Text("اختيار القارئ", color = C.Tx) },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    Text("قراء مصر", color = C.Gold, fontWeight = FontWeight.Bold)
                    availableAyahReciters.filter { it.country == "EG" }.forEach { choice ->
                        TextButton(onClick = {
                            readerReciter = choice
                            ctx.getSharedPreferences("quran_reader", Context.MODE_PRIVATE).edit().putString("reciter_code", choice.code).apply()
                            showReciterPicker = false
                            playError = null
                        }) { Text(choice.name, color = if (choice.code == readerReciter.code) C.Gold else C.Tx) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("قراء السعودية", color = C.Gold, fontWeight = FontWeight.Bold)
                    availableAyahReciters.filter { it.country == "SA" }.forEach { choice ->
                        TextButton(onClick = {
                            readerReciter = choice
                            ctx.getSharedPreferences("quran_reader", Context.MODE_PRIVATE).edit().putString("reciter_code", choice.code).apply()
                            showReciterPicker = false
                            playError = null
                        }) { Text(choice.name, color = if (choice.code == readerReciter.code) C.Gold else C.Tx) }
                    }
                    if (availableAyahReciters.isEmpty()) Text("تعذر تحميل قائمة القراء. تحقق من الاتصال.", color = C.Dim)
                }
            },
            containerColor = C.S1
        )
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, "رجوع", tint = C.Gold) }
            Text("سورة ${meta?.name ?: surahN}", color = C.Tx, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { state.applyQuranFontSize(state.quranFontSize - 2) }) { Icon(Icons.Rounded.Remove, "تصغير", tint = C.Gold) }
            IconButton(onClick = { state.applyQuranFontSize(state.quranFontSize + 2) }) { Icon(Icons.Rounded.Add, "تكبير", tint = C.Gold) }
        }
        OutlinedButton(onClick = { showReciterPicker = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("القارئ: ${readerReciter.name}", color = C.Gold)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { if (surahN > 1) onNavigate(surahN - 1) }, enabled = surahN > 1, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("السابقة", fontSize = 13.sp, color = C.Gold) }
            FilledIconButton(onClick = { playThisSurah() }, enabled = ayahAudioLoading == 0, colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.Gold, contentColor = C.OnGold)) {
                if (ayahAudioLoading != 0 || (isThisPlaying && hub.buffering)) CircularProgressIndicator(Modifier.size(20.dp), color = C.OnGold, strokeWidth = 2.dp)
                else Icon(if (isThisPlaying && hub.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل من الآية الحالية", tint = C.OnGold)
            }
            IconButton(onClick = {
                state.applyQuranBookmark("$surahN:$currentAyah")
                Toast.makeText(ctx, "تم حفظ علامة الآية ${currentAyah.arabized()}", Toast.LENGTH_SHORT).show()
            }) { Icon(Icons.Rounded.Bookmark, "حفظ علامة مرجعية", tint = if (state.quranBookmark == "$surahN:$currentAyah") C.Gold else C.Dim) }
            OutlinedButton(onClick = { pageMode = !pageMode }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text(if (pageMode) "آيات" else "عرض متصل", fontSize = 13.sp, color = C.Gold) }
            OutlinedButton(onClick = { if (surahN < 114) onNavigate(surahN + 1) }, enabled = surahN < 114, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("التالية", fontSize = 13.sp, color = C.Gold) }
        }
        TextButton(onClick = { showListeningHistory = true }, modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp)) { Text("سجل الاستماع: ${heardCount.arabized()} آية مكتملة", color = C.Gold, fontSize = 11.sp) }
        if (playError != null) Text(playError!!, color = C.Gold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = C.Gold)
                error -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("تعذر تحميل السورة. تحقق من الاتصال بالإنترنت.", color = C.Dim, modifier = Modifier.padding(20.dp), textAlign = TextAlign.Center)
                    OutlinedButton(onClick = { loading = true; error = false; retry++ }) { Text("إعادة المحاولة", color = C.Gold) }
                }
                else -> if (pageMode) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                        Surface(shape = RoundedCornerShape(14.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp)) {
                                Text("سورة ${meta?.name ?: ""}", color = C.Gold, fontSize = 26.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = QuranFont)
                                Spacer(Modifier.height(6.dp))
                                Text("${meta?.type ?: ""} • ${(meta?.ayahs ?: ayahs.size).arabized()} آية", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                                Spacer(Modifier.height(12.dp))
                                Text(continuousText, color = C.Tx, fontSize = state.quranFontSize.sp, lineHeight = (state.quranFontSize * 2.0f).sp, fontFamily = QuranFont, textAlign = TextAlign.Justify)
                            }
                        }
                    }
                } else LazyColumn(state = listState, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        Text("سورة ${meta?.name ?: ""}", color = C.Gold, fontSize = 26.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = QuranFont)
                        Spacer(Modifier.height(6.dp))
                        Text("${meta?.type ?: ""} • ${(meta?.ayahs ?: ayahs.size).arabized()} آية", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        if (surahN != 1 && surahN != 9) {
                            Spacer(Modifier.height(10.dp))
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = C.Tx, fontSize = (state.quranFontSize + 4).sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = QuranFont)
                        }
                    }
                    items(ayahs) { (num, text) ->
                        Surface(shape = RoundedCornerShape(14.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { currentAyah = num; state.saveLastRead(surahN, num) }) {
                            Column(Modifier.padding(14.dp)) {
                                Text(text, color = C.Tx, fontSize = state.quranFontSize.sp, lineHeight = (state.quranFontSize * 1.9f).sp, fontFamily = QuranFont, textAlign = TextAlign.Justify)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("﴿${num.arabized()}﴾", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = QuranFont)
                                    Spacer(Modifier.weight(1f))
                                    if (state.quranBookmark == "$surahN:$num") { Text("علامة", color = C.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)) }
                                    if (currentAyah == num) Text("موضع القراءة", color = C.Dim, fontSize = 11.sp)
                                    IconButton(onClick = { playSingleAyah(num) }, enabled = ayahAudioLoading == 0) { Icon(Icons.Rounded.PlayArrow, "تشغيل الآية وحدها", tint = C.Gold, modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = {
                                        val verse = "$text ﴿${num.arabized()}﴾ — سورة ${meta?.name ?: surahN}"
                                        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("آية من القرآن الكريم", verse))
                                        Toast.makeText(ctx, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
                                    }) { Icon(Icons.Rounded.ContentCopy, "نسخ الآية", tint = C.Dim, modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = {
                                        val verse = "$text ﴿${num.arabized()}﴾ — سورة ${meta?.name ?: surahN}"
                                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, verse) }
                                        ctx.startActivity(Intent.createChooser(send, "مشاركة الآية"))
                                    }) { Icon(Icons.Rounded.Share, "مشاركة الآية", tint = C.Dim, modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = {
                                        currentAyah = num
                                        state.saveLastRead(surahN, num)
                                        state.applyQuranBookmark("$surahN:$num")
                                        Toast.makeText(ctx, "تم حفظ علامة الآية ${num.arabized()}", Toast.LENGTH_SHORT).show()
                                    }) { Icon(Icons.Rounded.BookmarkAdd, "حفظ علامة الآية", tint = if (state.quranBookmark == "$surahN:$num") C.Gold else C.Dim, modifier = Modifier.size(19.dp)) }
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
private fun QuranAudio(state: AppState, hub: PlayerHub) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var reciter by remember { mutableStateOf(reciters.firstOrNull { it.id == prefs.quranReciter } ?: reciters[0]) }
    var query by remember { mutableStateOf("") }
    var playError by remember { mutableStateOf<String?>(null) }
    var downloadTarget by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    // السورة الحالية مستمدة من الـ Hub المشترك مع الإذاعة (تستمر بعد مغادرة التبويب)
    val playingN: Int? = if (hub.mediaId.startsWith("quran:")) hub.mediaId.substringAfterLast(":").toIntOrNull() else null
    fun quranId(n: Int) = "quran:${reciter.id}:$n"

    DisposableEffect(Unit) {
        onDispose {
            hub.onEnded = null
            hub.onError = null
        }
    }

    fun play(n: Int) {
        playError = null
        val local = localAudioFile(ctx, reciter.id, n)
        val uri = if (local.exists()) Uri.fromFile(local) else Uri.parse(audioUrl(reciter, n))
        val sName = QuranData.surahs.getOrNull(n - 1)?.name ?: "$n"
        hub.onEnded = { if (n < 114) play(n + 1) else hub.mediaId = "" }
        hub.onError = { playError = "تعذر تشغيل التلاوة. تحقق من الاتصال." }
        hub.playSurah(uri, quranId(n), "سورة $sName", reciter.name)
        state.saveLastRead(n, if (state.lastSurah == n) state.lastAyah else 1)
    }
    fun stop() {
        hub.onEnded = null
        hub.onError = null
        hub.stop()
    }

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
                Button(onClick = { reciter = r; prefs.quranReciter = r.id; playError = null; hub.onEnded = null; hub.onError = null; hub.stopQuran() }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)) {
                    Text(r.name.split(" ").take(2).joinToString(" "), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        if (playError != null) Text(playError!!, color = C.Gold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("ابحث عن سورة", color = C.Dim) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = C.Tx, unfocusedTextColor = C.Tx, focusedBorderColor = C.Gold, unfocusedBorderColor = C.Edge), singleLine = true)
        val list = QuranData.surahs.filter { query.isBlank() || it.name.contains(query.trim()) || it.n.toString() == query.trim() || it.n.arabized() == query.trim() }
        LazyColumn(contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { s ->
                val isThis = playingN == s.n
                val isLoading = isThis && hub.buffering
                val downloaded = localAudioFile(ctx, reciter.id, s.n).exists()
                Surface(shape = RoundedCornerShape(16.dp), color = if (isThis) C.S2 else C.S1, border = BorderStroke(1.dp, if (isThis) C.Gold else C.Edge), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledIconButton(onClick = { if (isThis && hub.mediaId == quranId(s.n)) hub.togglePlay() else play(s.n) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.Gold, contentColor = C.OnGold)) {
                            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = C.OnGold, strokeWidth = 2.dp)
                            else Icon(if (isThis && hub.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("${s.ayahs.arabized()} آية • ${reciter.name}" + if (downloaded) " • محفوظة" else "", color = C.Dim, fontSize = 12.sp)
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
