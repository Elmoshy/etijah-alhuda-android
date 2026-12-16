package com.elmoshy.etijah

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray

data class Dhikr(val text: String, val count: Int, val src: String)
data class AdhkarCat(val title: String, val items: List<Dhikr>)
data class TasbihPreset(val ar: String, val n: Int)

object AssetData {
    private fun source(ctx: Context): String? = try {
        ctx.assets.open("adhkar_data.js").bufferedReader().use { it.readText() }
            .lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")
    } catch (_: Exception) { null }

    private fun array(src: String, name: String): JSONArray? {
        val k = src.indexOf("const $name")
        if (k < 0) return null
        val s = src.indexOf('[', k)
        var depth = 0
        var inStr = false
        var i = s
        while (i < src.length) {
            val ch = src[i]
            if (inStr) { if (ch == '\\') i++ else if (ch == '"') inStr = false }
            else if (ch == '"') inStr = true
            else if (ch == '[') depth++
            else if (ch == ']') { depth--; if (depth == 0) break }
            i++
        }
        val raw = src.substring(s, minOf(i + 1, src.length))
            .replace(Regex("([{,]\\s*)([A-Za-z_][A-Za-z0-9_]*)\\s*:"), "$1\"$2\":")
            .replace(Regex(",(\\s*[}\\]])"), "$1")
        return try { JSONArray(raw) } catch (_: Exception) { null }
    }

    fun adhkar(ctx: Context): List<AdhkarCat> {
        val a = array(source(ctx) ?: return emptyList(), "ADHKAR_CATS") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { c ->
            val items = c.optJSONArray("items")
            AdhkarCat(c.optString("title"), if (items == null) emptyList() else (0 until items.length()).map { items.getJSONObject(it) }
                .map { Dhikr(it.optString("text"), it.optInt("count", 1).coerceAtLeast(1), it.optString("src")) })
        }
    }

    fun tasbih(ctx: Context): List<TasbihPreset> {
        val a = array(source(ctx) ?: return emptyList(), "TASBIH_PRESETS") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { TasbihPreset(it.optString("ar"), it.optInt("n", 33).coerceAtLeast(1)) }
    }
}

@Composable
private fun EhCard(modifier: Modifier = Modifier, selected: Boolean = false, content: @Composable () -> Unit) = Surface(
    shape = RoundedCornerShape(16.dp), color = if (selected) C.S2 else C.S1,
    border = BorderStroke(1.dp, if (selected) C.Gold else C.Edge), modifier = modifier.fillMaxWidth(), content = content
)

@Composable
fun AdhkarScreen() {
    val ctx = LocalContext.current
    val cats = remember { AssetData.adhkar(ctx) }
    var open by remember { mutableStateOf<Int?>(null) }
    BackHandler(enabled = open != null) { open = null }
    val haptic = LocalHapticFeedback.current
    val idx = open
    if (idx == null || idx !in cats.indices) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("الأذكار", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            if (cats.isEmpty()) item { Text("تعذر تحميل الأذكار. تحقق من الاتصال.", color = C.Dim) }
            itemsIndexed(cats) { i, c ->
                EhCard(Modifier.clickable { open = i }) {
                    Row(Modifier.padding(horizontal = 16.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.title, color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(c.items.size.arabized(), color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        val cat = cats[idx]
        val left = remember(idx) { mutableStateListOf(*cat.items.map { it.count }.toTypedArray()) }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { open = null }, modifier = Modifier.heightIn(min = 44.dp)) { Text("رجوع", color = C.Gold) }
                    Text(cat.title, color = C.Tx, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            itemsIndexed(cat.items) { i, d ->
                val done = left[i] == 0
                EhCard(Modifier.clickable { if (left[i] > 0) { left[i] = left[i] - 1; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }, selected = !done) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(d.text, color = if (done) C.Dim else C.Tx, fontSize = 18.sp, lineHeight = 32.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(d.src, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text(if (done) "تم" else "باقي ${left[i].arabized()} من ${d.count.arabized()}", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TasbihScreen() {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("etijah", Context.MODE_PRIVATE) }
    val presets = remember { AssetData.tasbih(ctx) }
    if (presets.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("تعذر تحميل بيانات السبحة.", color = C.Dim) }; return }
    var idx by remember { mutableIntStateOf(sp.getInt("ts_idx", 0).coerceIn(0, presets.lastIndex)) }
    var count by remember { mutableIntStateOf(sp.getInt("ts_count", 0)) }
    val haptic = LocalHapticFeedback.current
    val p = presets[idx]
    fun save() { sp.edit().putInt("ts_idx", idx).putInt("ts_count", count).apply() }

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("السبحة", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(presets) { i, t ->
                val on = i == idx
                Button(onClick = { idx = i; count = 0; save() }, modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)) { Text(t.ar) }
            }
        }
        Text(p.ar, color = C.Tx, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Box(Modifier.size(240.dp).clip(CircleShape).clickable { if (count < p.n) { count++; save(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) } }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 10.dp.toPx(); val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                drawArc(Color(0x14FFFFFF), 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                drawArc(C.Gold, -90f, 360f * (count.toFloat() / p.n), false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", color = C.Gold, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                Text("من ${p.n}", color = C.Dim, fontSize = 15.sp)
            }
        }
        OutlinedButton(onClick = { count = 0; save() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إعادة", color = C.Gold) }
    }
}

fun qiblaBearing(lat: Double, lng: Double): Float {
    val k1 = Math.toRadians(21.4225)
    val l = Math.toRadians(39.8262) - Math.toRadians(lng)
    val p1 = Math.toRadians(lat)
    val y = Math.sin(l) * Math.cos(k1)
    val x = Math.cos(p1) * Math.sin(k1) - Math.sin(p1) * Math.cos(k1) * Math.cos(l)
    return ((Math.toDegrees(Math.atan2(y, x)) + 360) % 360).toFloat()
}

@Composable
fun QiblaScreen(state: AppState) {
    val ctx = LocalContext.current
    val city = state.city
    val bearing = remember(city.lat, city.lng) { qiblaBearing(city.lat, city.lng) }
    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_LOW) }
    var headingInit by remember { mutableStateOf(false) }
    var showCalibHelp by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) { hasSensor = false; onDispose { } } else {
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    val r = FloatArray(9); val o = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(r, e.values)
                    SensorManager.getOrientation(r, o)
                    val raw = ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat()
                    if (!headingInit) { heading = raw; headingInit = true } else {
                        val d = ((raw - heading + 540f) % 360f) - 180f
                        heading = ((heading + d * 0.25f) % 360f + 360f) % 360f
                    }
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {
                    if (s != null) accuracy = a
                }
            }
            sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(l) }
        }
    }
    val diff = ((bearing - heading + 540) % 360) - 180
    val aligned = hasSensor && kotlin.math.abs(diff) < 5f
    val needsCalib = hasSensor && accuracy < SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    val accuracyLabel = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "عالية"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "متوسطة"
        else -> "منخفضة"
    }

    if (showCalibHelp) {
        AlertDialog(
            onDismissRequest = { showCalibHelp = false },
            containerColor = C.S1,
            title = { Text("معايرة البوصلة", color = C.Tx, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("١. امسك الهاتف بيدك وحرّكه في الهواء على شكل علامة اللانهاية (∞) — مرّر الهاتف يمينًا ويسارًا وفوق وتحت.", color = C.Tx, fontSize = 15.sp, lineHeight = 26.sp)
                    Text("٢. كرّر الحركة من ١٠ إلى ١٥ ثانية.", color = C.Tx, fontSize = 15.sp, lineHeight = 26.sp)
                    Text("٣. ابتعد عن القطع المعدنية والمغناطيسات والأجهزة الكهربائية.", color = C.Tx, fontSize = 15.sp, lineHeight = 26.sp)
                    Text("٤. ضع الهاتف على سطح مستوٍ أفقيًا وانتظر حتى تستقر دقة البوصلة.", color = C.Tx, fontSize = 15.sp, lineHeight = 26.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showCalibHelp = false }) { Text("فهمت", color = C.Gold, fontWeight = FontWeight.Bold) } }
        )
    }

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("القبلة", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        Text("${city.displayName} — اتجاه القبلة ${bearing.toInt().arabized()}° من الشمال", color = C.Dim, fontSize = 15.sp)
        if (needsCalib) {
            Surface(shape = RoundedCornerShape(16.dp), color = C.S2, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, null, tint = C.Gold, modifier = Modifier.size(22.dp))
                        Text("البوصلة تحتاج إلى معايرة", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("دقة البوصلة الآن: $accuracyLabel. حرّك هاتفك على شكل ∞ لبضع ثوانٍ ثم ضعه أفقيًا حتى تكون القراءة مظبوطة قبل الصلاة.", color = C.Tx, fontSize = 14.sp, lineHeight = 24.sp)
                    OutlinedButton(onClick = { showCalibHelp = true }, modifier = Modifier.heightIn(min = 44.dp)) { Text("إرشادات المعايرة", color = C.Gold) }
                }
            }
        }
        Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 6.dp.toPx(); drawCircle(Color(0x14FFFFFF), radius = size.minDimension / 2 - w, style = Stroke(w))
                val c = Offset(size.width / 2, size.height / 2)
                rotate(bearing - heading, c) {
                    val a = Path().apply { moveTo(c.x, c.y - size.height * 0.42f); lineTo(c.x - 22.dp.toPx(), c.y + 10.dp.toPx()); lineTo(c.x, c.y); lineTo(c.x + 22.dp.toPx(), c.y + 10.dp.toPx()); close() }
                    drawPath(a, if (aligned) Color(0xFF7BD88F) else C.Gold)
                }
                drawCircle(C.S2, radius = 10.dp.toPx(), center = c)
            }
        }
        Text(if (!hasSensor) "مستشعر البوصلة غير متاح على هذا الجهاز" else if (aligned) "أنت تواجه القبلة الآن" else "لف الهاتف حتى يتجه السهم للأعلى", color = if (aligned) Color(0xFF7BD88F) else C.Dim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (hasSensor && !needsCalib) Text("البوصلة معايرة بدقة عالية", color = Color(0xFF7BD88F), fontSize = 13.sp)
    }
}

@Composable
fun MoreScreen(state: AppState) {
    var page by remember { mutableStateOf("menu") }
    BackHandler(enabled = page != "menu") { page = "menu" }
    when (page) {
        "tasbih" -> TasbihScreen()
        "qibla" -> QiblaScreen(state)
        "calendar" -> CalendarScreen(state)
        "adhan" -> SettingsScreen(state)
        else -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("المزيد", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            val entries: List<Triple<String, String, ImageVector>> = listOf(
                Triple("adhan", "إعدادات الأذان والموقع", Icons.Rounded.Settings),
                Triple("calendar", "التقويم الهجري", Icons.Rounded.CalendarMonth),
                Triple("tasbih", "السبحة", Icons.Rounded.Star),
                Triple("qibla", "اتجاه القبلة", Icons.Rounded.Explore)
            )
            itemsIndexed(entries) { _, (key, label, icon) ->
                EhCard(Modifier.clickable { page = key }) {
                    Row(Modifier.padding(horizontal = 16.dp).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(icon, null, tint = C.Gold)
                        Text(label, color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
