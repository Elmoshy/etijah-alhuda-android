package com.elmoshy.etijah

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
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
    if (presets.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("تعذر تحميل بيانات السبحة.", style = T.bodyMd, color = C.OnSurfaceVariant)
        }
        return
    }
    var idx by remember { mutableIntStateOf(sp.getInt("ts_idx", 0).coerceIn(0, presets.lastIndex)) }
    var count by remember { mutableIntStateOf(sp.getInt("ts_count", 0)) }
    val haptic = LocalHapticFeedback.current
    val p = presets[idx]
    fun save() { sp.edit().putInt("ts_idx", idx).putInt("ts_count", count).apply() }

    Column(
        Modifier.fillMaxSize().padding(horizontal = Space.page).padding(top = Space.lg, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        RoyalHeader(
            title = "السبحة الإلكترونية",
            subtitle = "${presets.size.arabized()} أذكار مأثورة بعداد تفاعلي",
            trailing = {
                RoyalPillButton(onClick = { count = 0; save() }) {
                    Icon(Icons.Rounded.Refresh, null, tint = C.OnSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text("تصفير", style = T.labelSm, color = C.OnSurfaceVariant)
                }
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            itemsIndexed(presets) { i, t ->
                val on = i == idx
                val shape = RoundedCornerShape(Radius.full)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (on) C.SecondaryContainer.copy(alpha = 0.80f) else C.SurfaceLow.copy(alpha = 0.65f))
                        .border(1.dp, if (on) C.Primary else C.OutlineVariant.copy(alpha = 0.70f), shape)
                        .clickable { idx = i; count = 0; save() }
                        .padding(horizontal = Space.md, vertical = Space.sm)
                ) {
                    Text(t.ar, style = T.labelLg, color = if (on) C.Primary else C.OnSurfaceVariant, maxLines = 1)
                }
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 10.dp.toPx()
                    val tl = Offset(w / 2, w / 2)
                    val sz = Size(size.width - w, size.height - w)
                    drawArc(C.Track, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                    drawArc(C.Primary, -90f, 360f * (count.toFloat() / p.n), false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                Box(
                    Modifier.size(200.dp).clip(CircleShape)
                        .background(C.SurfaceLow.copy(alpha = 0.75f))
                        .border(1.dp, C.Primary.copy(alpha = 0.40f), CircleShape)
                        .clickable { if (count < p.n) { count++; save(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) } },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(count.arabized(), style = T.displayLgMobile, color = C.Primary)
                        Text("من ${p.n.arabized()}", style = T.labelSm, color = C.OnSurfaceVariant)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(Radius.md),
            color = C.SurfaceLow.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, C.OutlineVariant.copy(alpha = 0.70f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(C.SecondaryContainer.copy(alpha = 0.75f))
                            .border(1.dp, C.Primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.WorkspacePremium, null, tint = C.Primary, modifier = Modifier.size(16.dp)) }
                    Column {
                        Text("مجموع التسبيحات", style = T.titleMd, color = C.OnSurface)
                        Text("يُحفظ تلقائياً لكل ذكر", style = T.labelSm, color = C.OnSurfaceVariant)
                    }
                }
                Text(count.arabized(), style = T.headlineMd, color = C.Primary)
            }
        }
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
            containerColor = C.Surface,
            title = { Text("معايرة البوصلة", style = T.headlineMd, color = C.Primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text("١. امسك الهاتف بيدك وحرّكه في الهواء على شكل علامة اللانهاية (∞) — مرّر الهاتف يمينًا ويسارًا وفوق وتحت.", style = T.bodyMd, color = C.OnSurface)
                    Text("٢. كرّر الحركة من ١٠ إلى ١٥ ثانية.", style = T.bodyMd, color = C.OnSurface)
                    Text("٣. ابتعد عن القطع المعدنية والمغناطيسات والأجهزة الكهربائية.", style = T.bodyMd, color = C.OnSurface)
                    Text("٤. ضع الهاتف على سطح مستوٍ أفقيًا وانتظر حتى تستقر دقة البوصلة.", style = T.bodyMd, color = C.OnSurface)
                }
            },
            confirmButton = { TextButton(onClick = { showCalibHelp = false }) { Text("فهمت", style = T.labelLg, color = C.Primary) } }
        )
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = Space.page).padding(top = Space.lg, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        RoyalHeader(
            title = "اتجاه القبلة",
            subtitle = "${city.displayName}، ${city.countryName} • ${bearing.toInt().arabized()}° من الشمال",
            trailing = {
                Box(
                    Modifier.clip(RoundedCornerShape(Radius.full))
                        .background(C.SecondaryContainer.copy(alpha = 0.75f))
                        .border(1.dp, C.Primary.copy(alpha = 0.70f), RoundedCornerShape(Radius.full))
                        .padding(horizontal = Space.md, vertical = Space.xs)
                ) { Text("${bearing.toInt().arabized()}°", style = T.labelLg, color = C.Primary) }
            }
        )

        if (needsCalib) {
            Surface(
                shape = RoundedCornerShape(Radius.md),
                color = C.SurfaceLow.copy(alpha = 0.70f),
                border = BorderStroke(1.dp, C.Primary.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Space.cardH, vertical = Space.cardV),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Icon(Icons.Rounded.Explore, null, tint = C.Primary, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text("دقة البوصلة $accuracyLabel", style = T.labelLg, color = C.OnSurface)
                        Text("حرّك الهاتف على شكل ∞ لبضع ثوانٍ لمعايرة البوصلة.", style = T.labelSm, color = C.OnSurfaceVariant)
                    }
                    TextButton(onClick = { showCalibHelp = true }) { Text("معايرة", style = T.labelSm, color = C.Primary) }
                }
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(288.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 6.dp.toPx()
                    drawCircle(C.OutlineVariant.copy(alpha = 0.60f), radius = size.minDimension / 2 - w, style = Stroke(w))
                    drawCircle(C.Primary.copy(alpha = 0.25f), radius = size.minDimension / 2 - w * 4, style = Stroke(1.dp.toPx()))
                }
                // القرص الداخلي يدور مع الهاتف، والسهم الذهبي يشير للقبلة
                Box(Modifier.size(224.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2, size.height / 2)
                        rotate(bearing - heading, c) {
                            val path = Path().apply {
                                moveTo(c.x, c.y - size.height * 0.40f)
                                lineTo(c.x - 22.dp.toPx(), c.y + 12.dp.toPx())
                                lineTo(c.x, c.y)
                                lineTo(c.x + 22.dp.toPx(), c.y + 12.dp.toPx())
                                close()
                            }
                            drawPath(path, if (aligned) C.Good else C.Primary)
                        }
                    }
                }
                Box(
                    Modifier.size(56.dp).clip(CircleShape)
                        .background(C.SecondaryContainer)
                        .border(1.dp, C.Primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("${((bearing - heading + 360) % 360).toInt().arabized()}°", style = T.labelLg, color = C.Primary) }
                Text("ش", style = T.labelLg, color = C.Primary, modifier = Modifier.align(Alignment.TopCenter).padding(top = Space.md))
                Text("ج", style = T.labelLg, color = C.OnSurfaceVariant, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Space.md))
                Text("ق", style = T.labelLg, color = C.OnSurfaceVariant, modifier = Modifier.align(Alignment.CenterStart).padding(start = Space.md))
                Text("غ", style = T.labelLg, color = C.OnSurfaceVariant, modifier = Modifier.align(Alignment.CenterEnd).padding(end = Space.md))
            }
        }

        Text(
            when {
                !hasSensor -> "مستشعر البوصلة غير متاح على هذا الجهاز"
                aligned -> "أنت تواجه القبلة الآن"
                else -> "لف الهاتف حتى يتجه السهم للأعلى"
            },
            style = T.titleMd,
            color = if (aligned) C.Good else C.OnSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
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
        else -> LazyColumn(
            contentPadding = PaddingValues(start = Space.page, end = Space.page, top = Space.lg, bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            item {
                Column(Modifier.padding(bottom = Space.xs)) {
                    Text("المزيد", style = T.headlineLg, color = C.Primary)
                    Text("أدواتك اليومية وإعدادات الأذان والتقويم", style = T.bodyMd, color = C.OnSurfaceVariant)
                }
            }
            val entries: List<Quad> = listOf(
                Quad("adhan", "إعدادات الأذان والموقع", "صوت المؤذن، التذكير، وتعديل المواقيت", Icons.Rounded.Tune),
                Quad("calendar", "التقويم الهجري", "الأشهر والمناسبات الإسلامية", Icons.Rounded.CalendarMonth),
                Quad("tasbih", "السبحة الإلكترونية", "عداد تفاعلي للأذكار المأثورة", Icons.Rounded.Star),
                Quad("qibla", "اتجاه القبلة", "بوصلة نحو الكعبة من موقعك", Icons.Rounded.Explore)
            )
            itemsIndexed(entries) { _, e ->
                Surface(
                    shape = RoundedCornerShape(Radius.md),
                    color = C.SurfaceLow.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, C.OutlineVariant.copy(alpha = 0.70f)),
                    modifier = Modifier.fillMaxWidth().clickable { page = e.key }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.md)
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape)
                                .background(C.SecondaryContainer.copy(alpha = 0.75f))
                                .border(1.dp, C.Primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(e.icon, null, tint = C.Primary, modifier = Modifier.size(20.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = T.titleMd, color = C.OnSurface)
                            Text(e.subtitle, style = T.labelSm, color = C.OnSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronLeft, null, tint = C.Primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private data class Quad(val key: String, val title: String, val subtitle: String, val icon: ImageVector)
