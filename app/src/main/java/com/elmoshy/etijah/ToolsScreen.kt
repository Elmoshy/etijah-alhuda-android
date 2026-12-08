package com.elmoshy.etijah

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ToolsScreen(state: AppState) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Text("أدوات", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("القبلة", "السبحة", "التقويم").forEachIndexed { i, label ->
                val on = tab == i
                Button(
                    onClick = { tab = i }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(8.dp))
        when (tab) {
            0 -> QiblaContent()
            1 -> TasbihContent()
            else -> CalendarContent(state)
        }
    }
}

// ---------------- القبلة ----------------

private fun qiblaAngle(lat: Double, lng: Double): Double {
    val ml = 21.3891 * Math.PI / 180
    val mlg = 39.8579 * Math.PI / 180
    val ul = lat * Math.PI / 180
    val ulg = lng * Math.PI / 180
    val dlg = mlg - ulg
    val y = sin(dlg) * cos(ml)
    val x = cos(ul) * sin(ml) - sin(ul) * cos(ml) * cos(dlg)
    return (atan2(y, x) * 180 / Math.PI + 360) % 360
}

@Composable
private fun QiblaContent() {
    val ctx = LocalContext.current
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var azimuth by remember { mutableStateOf(0.0) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasSensor by remember { mutableStateOf(false) }

    fun fetchLocation() {
        error = null
        try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            var loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (loc == null) {
                val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                for (p in providers) {
                    loc = lm.getLastKnownLocation(p)
                    if (loc != null) break
                }
            }
            if (loc != null) {
                lat = loc.latitude; lng = loc.longitude
            } else {
                // جرّب طلب تحديث واحد
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f) { l ->
                    lat = l.latitude; lng = l.longitude
                }
                error = "بنحاول نحدد موقعك… ولو ما ظهرش فعّل GPS وجرّب تاني"
            }
        } catch (e: SecurityException) {
            error = "محتاج إذن الموقع عشان أحسب القبلة"
        } catch (e: Exception) {
            error = "تعذّر تحديد الموقع — فعّل GPS وجرّب تاني"
        }
    }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetchLocation() else error = "محتاج إذن الموقع عشان أحسب القبلة"
    }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        hasSensor = acc != null && mag != null
        val gravity = FloatArray(3)
        val geomag = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) System.arraycopy(e.values, 0, gravity, 0, 3)
                else System.arraycopy(e.values, 0, geomag, 0, 3)
                val r = FloatArray(9)
                if (SensorManager.getRotationMatrix(r, null, gravity, geomag)) {
                    val o = FloatArray(3)
                    SensorManager.getOrientation(r, o)
                    azimuth = Math.toDegrees(o[0].toDouble())
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (hasSensor) {
            sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_GAME)
            sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { sm.unregisterListener(listener) }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val angle = if (lat != null && lng != null) qiblaAngle(lat!!, lng!!) else null
        Box(Modifier.size(270.dp).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2; val cy = size.height / 2
                val r = size.minDimension / 2 - 10.dp.toPx()
                drawCircle(color = C.S1, radius = r, center = Offset(cx, cy))
                drawCircle(color = C.Gold, radius = r, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                val dirs = listOf("شمال", "شرق", "جنوب", "غرب")
                for (i in 0..3) {
                    val a = (i * 90.0 - 90.0) * Math.PI / 180
                    val x = cx + (r - 26.dp.toPx()) * cos(a).toFloat()
                    val y = cy + (r - 26.dp.toPx()) * sin(a).toFloat()
                    drawContext.canvas.nativeCanvas.drawText(
                        dirs[i], x, y + 5.dp.toPx(),
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.rgb(0xD9, 0xB6, 0x6B)
                            textSize = 13.dp.toPx()
                            isFakeBoldText = true
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                    )
                }
                if (angle != null) {
                    val rel = Math.toRadians(angle - azimuth - 90.0)
                    val tx = cx + (r - 52.dp.toPx()) * cos(rel).toFloat()
                    val ty = cy + (r - 52.dp.toPx()) * sin(rel).toFloat()
                    drawLine(C.Gold, Offset(cx, cy), Offset(tx, ty), strokeWidth = 4.dp.toPx())
                    drawCircle(C.Gold, radius = 9.dp.toPx(), center = Offset(tx, ty))
                    drawCircle(C.S2, radius = 5.dp.toPx(), center = Offset(tx, ty))
                }
                drawCircle(C.Tx, radius = 5.dp.toPx(), center = Offset(cx, cy))
            }
        }
        if (angle != null) {
            Text("اتجاه القبلة من الشمال: ${angle.toInt()}°", color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("الموقع: ${String.format(Locale.US, "%.4f", lat)}, ${String.format(Locale.US, "%.4f", lng)}", color = C.Dim, fontSize = 13.sp)
            if (hasSensor) Text("دوّر الموبايل لحد ما السهم الذهبي يبقى على اتجاه الكعبة", color = C.Dim, fontSize = 13.sp, textAlign = TextAlign.Center)
            else Text("موبايلك من غير حساس بوصلة — استخدم الدرجة مع بوصلة خارجية", color = C.Dim, fontSize = 13.sp, textAlign = TextAlign.Center)
        } else {
            Text("حدد موقعك عشان نحسب اتجاه القبلة", color = C.Dim, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        if (error != null) Text(error!!, color = C.Gold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                ) fetchLocation() else perm.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("حدّد موقعي واحسب القبلة")
        }
    }
}

// ---------------- السبحة ----------------

@Composable
private fun TasbihContent() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var presetIdx by remember { mutableIntStateOf(prefs.tasbihPreset.coerceIn(0, AdhkarData.tasbihPresets.lastIndex)) }
    var count by remember { mutableIntStateOf(prefs.tasbihCount) }
    val preset = AdhkarData.tasbihPresets[presetIdx]
    val pct = if (preset.n > 0) count.toFloat() / preset.n else 0f

    fun save() { prefs.tasbihCount = count; prefs.tasbihPreset = presetIdx }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdhkarData.tasbihPresets.forEachIndexed { i, p ->
                        val on = i == presetIdx
                        Surface(
                            shape = RoundedCornerShape(14.dp), color = if (on) C.S2 else C.S1,
                            border = BorderStroke(1.dp, if (on) C.Gold else Color(0x10FFFFFF)),
                            modifier = Modifier.weight(1f).clickable { presetIdx = i; count = 0; save() }
                        ) {
                            Column(Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(p.ar, color = if (on) C.Gold else C.Tx, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${p.n}", color = C.Dim, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(240.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(C.S2, style = androidx.compose.ui.graphics.drawscope.Stroke(10.dp.toPx()))
                            drawArc(
                                C.Gold, -90f, 360f * pct.coerceIn(0f, 1f), false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(10.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                        }
                        Column(
                            Modifier.padding(24.dp).clip(CircleShape).clickable {
                                if (count < preset.n) count++
                                if (count >= preset.n) {
                                    presetIdx = (presetIdx + 1) % AdhkarData.tasbihPresets.size
                                    count = 0
                                }
                                save()
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(preset.ar, color = C.Tx, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("$count", color = C.Gold, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            Text("من ${preset.n} — اضغط للتسبيح", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (count > 0) count--; save() },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) { Icon(Icons.Rounded.Remove, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("تراجع", color = C.Gold) }
                    OutlinedButton(
                        onClick = { count = 0; save() },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) { Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("إعادة", color = C.Gold) }
                    OutlinedButton(
                        onClick = { presetIdx = (presetIdx + 1) % AdhkarData.tasbihPresets.size; count = 0; save() },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) { Text("التالي", color = C.Gold) }
                }
            }
        }
    }
}

// ---------------- التقويم ----------------

@Composable
private fun CalendarContent(state: AppState) {
    val country = Cities.all[state.cityIndex].country
    var hijriMode by remember { mutableStateOf(false) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val today = remember { Date() }
    val todayH = remember(country.id, state.hijriOffset) { Hijri.of(today, country, state.hijriOffset) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { hijriMode = false; monthOffset = 0 }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (!hijriMode) C.Gold else C.S1, contentColor = if (!hijriMode) C.OnGold else C.Dim)
            ) { Text("ميلادي") }
            Button(
                onClick = { hijriMode = true; monthOffset = 0 }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (hijriMode) C.Gold else C.S1, contentColor = if (hijriMode) C.OnGold else C.Dim)
            ) { Text("هجري") }
        }
        Spacer(Modifier.height(12.dp))

        if (!hijriMode) {
            val cal = remember(monthOffset) {
                Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, monthOffset)
                }
            }
            val y = cal.get(Calendar.YEAR); val m = cal.get(Calendar.MONTH)
            val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1 // الأحد=0
            val title = "${Hijri.gregMonths[m]} $y"
            MonthHeader(title, { monthOffset-- }, { monthOffset++ })
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { WeekHeader() }
                item {
                    Column {
                        var d = 1
                        val cells = mutableListOf<Pair<Int?, Int?>>() // (greg, hijriDay)
                        repeat(firstDow) { cells.add(null to null) }
                        while (d <= days) { cells.add(d to null); d++ }
                        cells.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                week.forEach { (g, _) ->
                                    Box(Modifier.weight(1f).heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
                                        if (g != null) {
                                            val date = Calendar.getInstance().apply { set(y, m, g) }.time
                                            val h = Hijri.of(date, country, state.hijriOffset)
                                            val isToday = g == Calendar.getInstance().get(Calendar.DAY_OF_MONTH) &&
                                                m == Calendar.getInstance().get(Calendar.MONTH) &&
                                                y == Calendar.getInstance().get(Calendar.YEAR)
                                            val isFri = Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                                            val isEvent = Hijri.events.any { it.month == h.month && it.day == h.day }
                                            Column(
                                                Modifier.clip(RoundedCornerShape(10.dp))
                                                    .background(if (isToday) C.Gold else Color.Transparent)
                                                    .padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("$g", color = if (isToday) C.OnGold else if (isFri) C.Gold else C.Tx, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                Text("${h.day}", color = if (isToday) C.OnGold else if (isEvent) C.Gold else C.Dim, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val monthEvents = (1..days).mapNotNull { dd ->
                    val date = Calendar.getInstance().apply { set(y, m, dd) }.time
                    val h = Hijri.of(date, country, state.hijriOffset)
                    Hijri.events.firstOrNull { it.month == h.month && it.day == h.day }?.let { ev -> ev to dd }
                }
                if (monthEvents.isNotEmpty()) {
                    item { Text("مناسبات الشهر", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)) }
                    items(monthEvents) { (ev, dd) ->
                        Surface(shape = RoundedCornerShape(12.dp), color = C.S1, border = BorderStroke(1.dp, Color(0x10FFFFFF)), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp)) {
                                Text(ev.name, color = C.Tx, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                Text("$dd ${Hijri.gregMonths[m]}", color = C.Dim, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else {
            var hy = todayH.year; var hm = todayH.month
            var off = monthOffset
            while (off > 0) { hm++; if (hm > 12) { hm = 1; hy++ }; off-- }
            while (off < 0) { hm--; if (hm < 1) { hm = 12; hy-- }; off++ }
            val days = Hijri.daysInMonth(hy, hm, country)
            val firstGreg = Hijri.gregorianOf(hy, hm, 1, country)
            val firstDow = Calendar.getInstance().apply { time = firstGreg }.get(Calendar.DAY_OF_WEEK) - 1
            MonthHeader("${Hijri.months[hm - 1]} $hy هـ", { monthOffset-- }, { monthOffset++ })
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { WeekHeader() }
                item {
                    Column {
                        val cells = mutableListOf<Int?>()
                        repeat(firstDow) { cells.add(null) }
                        for (dd in 1..days) cells.add(dd)
                        cells.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                week.forEach { dd ->
                                    Box(Modifier.weight(1f).heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
                                        if (dd != null) {
                                            val isToday = dd == todayH.day && hm == todayH.month && hy == todayH.year
                                            val isEvent = Hijri.events.any { it.month == hm && it.day == dd }
                                            val gDate = Date(firstGreg.time + (dd - 1) * 86_400_000L)
                                            val isFri = Calendar.getInstance().apply { time = gDate }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                                            Column(
                                                Modifier.clip(RoundedCornerShape(10.dp))
                                                    .background(if (isToday) C.Gold else Color.Transparent)
                                                    .padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("$dd", color = if (isToday) C.OnGold else if (isFri) C.Gold else C.Tx, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                Text("${SimpleDateFormat("d", Locale.US).format(gDate)}", color = if (isToday) C.OnGold else if (isEvent) C.Gold else C.Dim, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val evts = Hijri.eventsOf(hy, hm)
                if (evts.isNotEmpty()) {
                    item { Text("مناسبات ${Hijri.months[hm - 1]}", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)) }
                    items(evts) { ev ->
                        Surface(shape = RoundedCornerShape(12.dp), color = C.S1, border = BorderStroke(1.dp, Color(0x10FFFFFF)), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp)) {
                                Text(ev.name, color = C.Tx, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                Text("${ev.day} ${Hijri.months[hm - 1]}", color = C.Dim, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.KeyboardArrowRight, "الشهر السابق", tint = C.Gold) }
        Text(title, color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        IconButton(onClick = onNext) { Icon(Icons.Rounded.KeyboardArrowLeft, "الشهر التالي", tint = C.Gold) }
    }
}

@Composable
private fun WeekHeader() {
    Row(Modifier.fillMaxWidth()) {
        listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت").forEach { d ->
            Text(d, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
}
