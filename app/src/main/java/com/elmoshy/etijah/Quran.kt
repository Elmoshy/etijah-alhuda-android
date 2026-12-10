package com.elmoshy.etijah

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Reciter(val name: String, val server: String)

object Http {
    fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "EtijahAlhuda/1.0")
        return c
    }
    fun get(url: String): String = open(url).inputStream.bufferedReader().use { it.readText() }
}

/** نص المصحف (عثماني): بيتنزل مرة ويتخزن على الجهاز وبعدها يشتغل أوفلاين — المصدر quran-json (Tanzil) */
object QuranData {
    private const val BASE = "https://quran-json.risanb.com"
    private fun cache(ctx: Context, n: Int) = File(ctx.filesDir, "quran_text/$n.json")
    fun cachedCount(ctx: Context): Int = (1..114).count { cache(ctx, it).exists() }

    fun verses(ctx: Context, n: Int): List<String>? {
        val f = cache(ctx, n)
        var body: String? = if (f.exists()) f.readText() else null
        if (body == null) {
            body = try { Http.get("$BASE/text/uthmani/chapters/$n.json") } catch (e: Exception) { null }
            if (body == null) return null
            f.parentFile?.mkdirs()
            f.writeText(body)
        }
        return try {
            val a = JSONObject(body).getJSONArray("verses")
            (0 until a.length()).map { a.getJSONObject(it).optString("text") }
        } catch (e: Exception) { f.delete(); null }
    }
}

object ReciterApi {
    val fallback = listOf(
        Reciter("مشاري العفاسي", "https://server8.mp3quran.net/afs/"),
        Reciter("عبد الرحمن السديس", "https://server11.mp3quran.net/sds/"),
        Reciter("سعد الغامدي", "https://server7.mp3quran.net/s_gmd/"),
        Reciter("أبو بكر الشاطري", "https://server11.mp3quran.net/shatri/"),
        Reciter("عبد الباسط عبد الصمد", "https://server7.mp3quran.net/basit/"),
        Reciter("ماهر المعيقلي", "https://server12.mp3quran.net/maher/"),
        Reciter("محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/")
    )

    /** القراء من MP3Quran (اللي عندهم المصحف كامل 114 سورة) */
    fun fetch(): List<Reciter> = try {
        val arr = JSONObject(Http.get("https://www.mp3quran.net/api/v3/reciters?language=ar")).getJSONArray("reciters")
        val out = ArrayList<Reciter>()
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            val mo = r.optJSONArray("moshaf") ?: continue
            for (j in 0 until mo.length()) {
                val m = mo.getJSONObject(j)
                val server = m.optString("server")
                if (server.isBlank() || m.optInt("surah_total") < 114) continue
                out.add(Reciter(r.optString("name") + if (mo.length() > 1) " — " + m.optString("name") else "", server))
            }
        }
        if (out.isEmpty()) fallback else out
    } catch (e: Exception) { fallback }
}

object Downloader {
    private fun num(n: Int) = String.format("%03d", n)
    fun remoteUrl(r: Reciter, n: Int) = r.server + num(n) + ".mp3"
    fun appFile(ctx: Context, r: Reciter, n: Int) = File(ctx.filesDir, "quran_audio/${Math.abs(r.server.hashCode())}/${num(n)}.mp3")

    /** حفظ داخل التطبيق (أوفلاين ومش ظاهر في ملفات الموبايل) */
    fun toApp(ctx: Context, r: Reciter, n: Int): Boolean = try {
        val f = appFile(ctx, r, n)
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".part")
        Http.open(remoteUrl(r, n)).inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        tmp.renameTo(f)
    } catch (e: Exception) { false }

    /** حفظ على التلفون في Downloads باسم السورة والقارئ (أندرويد 10 فما فوق) */
    fun toPhone(ctx: Context, r: Reciter, n: Int, surahName: String): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "سورة $surahName - ${r.name}.mp3")
                put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            Http.open(remoteUrl(r, n)).inputStream.use { i -> ctx.contentResolver.openOutputStream(uri)!!.use { o -> i.copyTo(o) } }
            true
        } catch (e: Exception) { false }
    }
}

private fun arDigits(n: Int) = n.toString().map { ('٠'.code + (it - '0')).toChar() }.joinToString("")

@Composable
fun QuranScreen(hub: PlayerHub) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("etijah", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf<Int?>(null) }
    BackHandler(enabled = open != null) { open = null }
    var reciters by remember { mutableStateOf(ReciterApi.fallback) }
    var reciter by remember { mutableStateOf(Reciter(sp.getString("rc_name", null) ?: ReciterApi.fallback[0].name, sp.getString("rc_server", null) ?: ReciterApi.fallback[0].server)) }
    var fontSize by remember { mutableIntStateOf(sp.getInt("q_font", 26)) }
    var pickReciter by remember { mutableStateOf(false) }
    var dlDialog by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var cached by remember { mutableIntStateOf(QuranData.cachedCount(ctx)) }
    LaunchedEffect(Unit) { reciters = withContext(Dispatchers.IO) { ReciterApi.fetch() } }

    fun play(n: Int) {
        val local = Downloader.appFile(ctx, reciter, n)
        val uri = if (local.exists()) Uri.fromFile(local) else Uri.parse(Downloader.remoteUrl(reciter, n))
        hub.playSurah(uri, "surah:$n", "سورة " + SURAHS[n - 1].name, reciter.name)
    }
    fun go(n: Int, autoplay: Boolean) {
        open = n
        sp.edit().putInt("q_last", n).apply()
        if (autoplay) play(n)
    }
    DisposableEffect(open, reciter) {
        hub.onEnded = { val c = open; if (c != null && hub.mediaId == "surah:$c" && c < 114) go(c + 1, true) }
        onDispose { hub.onEnded = null }
    }

    val cur = open
    Box(Modifier.fillMaxSize()) {
        if (cur == null) {
            val last = sp.getInt("q_last", 0)
            LazyColumn(contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text("المصحف", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { pickReciter = true }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("القارئ", color = C.Dim, fontSize = 14.sp)
                            Text(reciter.name, color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                            Text("تغيير", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                }
                if (last in 1..114) item {
                    Button(onClick = { go(last, false) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("متابعة القراءة — سورة ${SURAHS[last - 1].name}") }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            status = "جاري تنزيل المصحف للأوفلاين..."
                            scope.launch {
                                withContext(Dispatchers.IO) { for (i in 1..114) { QuranData.verses(ctx, i) } }
                                cached = QuranData.cachedCount(ctx)
                                status = "اكتمل تنزيل المصحف"
                            }
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(if (cached >= 114) "المصحف متاح أوفلاين بالكامل" else "تنزيل المصحف للأوفلاين ($cached/114)", color = C.Gold) }
                }
                if (status.isNotEmpty()) item { Text(status, color = C.Dim, fontSize = 13.sp) }
                itemsIndexed(SURAHS) { _, s ->
                    Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().clickable { go(s.n, false) }) {
                        Row(Modifier.padding(horizontal = 16.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(arDigits(s.n), color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                            Text(s.name, color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${arDigits(s.verses)} آية", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            key(cur) {
                var verses by remember { mutableStateOf<List<String>?>(null) }
                var failed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    verses = withContext(Dispatchers.IO) { QuranData.verses(ctx, cur) }
                    failed = verses == null
                    cached = QuranData.cachedCount(ctx)
                }
                val list = rememberLazyListState(sp.getInt("q_idx_$cur", 0))
                LaunchedEffect(list) { snapshotFlow { list.firstVisibleItemIndex }.collect { sp.edit().putInt("q_idx_$cur", it).apply() } }
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { open = null }, modifier = Modifier.heightIn(min = 44.dp)) { Text("القائمة", color = C.Gold) }
                        Text("سورة ${SURAHS[cur - 1].name}", color = C.Tx, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { if (fontSize > 18) { fontSize = fontSize - 2; sp.edit().putInt("q_font", fontSize).apply() } }, modifier = Modifier.size(44.dp), contentPadding = PaddingValues(0.dp)) { Text("أ-", color = C.Gold) }
                        OutlinedButton(onClick = { if (fontSize < 44) { fontSize = fontSize + 2; sp.edit().putInt("q_font", fontSize).apply() } }, modifier = Modifier.size(44.dp), contentPadding = PaddingValues(0.dp)) { Text("أ+", color = C.Gold) }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val v = verses
                        when {
                            v == null && !failed -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = C.Gold)
                            v == null -> Text("اتأكد من النت لتحميل السورة اول مرة", color = C.Dim, modifier = Modifier.align(Alignment.Center))
                            else -> LazyColumn(state = list, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (cur != 1 && cur != 9) item { Text("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", color = C.Gold, fontSize = (fontSize + 4).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                                itemsIndexed(v) { i, t ->
                                    Text("$t \uFD3F${arDigits(i + 1)}\uFD3E", color = C.Tx, fontSize = fontSize.sp, lineHeight = (fontSize * 1.9f).sp, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(24.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 12.dp)) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(reciter.name, color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp).clickable { pickReciter = true })
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { if (cur > 1) go(cur - 1, true) }) { Icon(Icons.Rounded.SkipNext, "السابقة", tint = C.Tx) }
                                FilledIconButton(
                                    onClick = { if (hub.mediaId == "surah:$cur") hub.togglePlay() else play(cur) }, modifier = Modifier.size(52.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = C.Gold, contentColor = C.OnGold)
                                ) { Icon(if (hub.playing && hub.mediaId == "surah:$cur") Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل") }
                                IconButton(onClick = { if (cur < 114) go(cur + 1, true) }) { Icon(Icons.Rounded.SkipPrevious, "التالية", tint = C.Tx) }
                                IconButton(onClick = { dlDialog = true }) { Icon(Icons.Rounded.Download, "تحميل", tint = C.Gold) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (dlDialog && cur != null) {
        AlertDialog(
            onDismissRequest = { dlDialog = false },
            title = { Text("تحميل سورة ${SURAHS[cur - 1].name}") },
            text = { Text("${reciter.name}\n\nداخل التطبيق: يشتغل أوفلاين ومش بيظهر في ملفات الموبايل.\nعلى التلفون: ينزل MP3 في مجلد Downloads.") },
            confirmButton = {
                Column {
                    TextButton(onClick = {
                        dlDialog = false
                        scope.launch {
                            android.widget.Toast.makeText(ctx, "جاري التحميل داخل التطبيق...", android.widget.Toast.LENGTH_SHORT).show()
                            val ok = withContext(Dispatchers.IO) { Downloader.toApp(ctx, reciter, cur) }
                            android.widget.Toast.makeText(ctx, if (ok) "تم الحفظ داخل التطبيق" else "فشل التحميل", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("حفظ داخل التطبيق (أوفلاين)") }
                    TextButton(onClick = {
                        dlDialog = false
                        scope.launch {
                            android.widget.Toast.makeText(ctx, "جاري التحميل على التلفون...", android.widget.Toast.LENGTH_SHORT).show()
                            val ok = withContext(Dispatchers.IO) { Downloader.toPhone(ctx, reciter, cur, SURAHS[cur - 1].name) }
                            android.widget.Toast.makeText(ctx, if (ok) "تم الحفظ في Downloads" else "فشل التحميل (يحتاج أندرويد 10 او اعلى)", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("حفظ على التلفون (Downloads)") }
                }
            },
            dismissButton = { TextButton(onClick = { dlDialog = false }) { Text("إلغاء") } }
        )
    }

    if (pickReciter) {
        var q by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pickReciter = false },
            title = { Text("اختيار القارئ") },
            text = {
                Column {
                    OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true, placeholder = { Text("بحث") }, modifier = Modifier.fillMaxWidth())
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        itemsIndexed(reciters.filter { it.name.contains(q) }) { _, r ->
                            Text(
                                r.name, color = if (r.server == reciter.server) C.Gold else C.Tx, fontSize = 16.sp,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    reciter = r
                                    sp.edit().putString("rc_name", r.name).putString("rc_server", r.server).apply()
                                    pickReciter = false
                                }.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickReciter = false }) { Text("إغلاق") } }
        )
    }
}
