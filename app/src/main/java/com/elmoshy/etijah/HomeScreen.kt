package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(state: AppState, hub: PlayerHub) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    val city = state.city
    val zone = remember(city.tz) { TimeZone.getTimeZone(city.tz) }

    val offsetsKey = state.offsets.joinToString(",")
    val offsets = remember(offsetsKey) { IntArray(5) { state.offsets[it] } }
    val today = remember(city.countryCode, city.name, now / 60_000L) { PrayerEngine.localDate(city, Date(now)) }
    val timeline = remember(city.countryCode, city.name, today, offsetsKey) { PrayerEngine.timeline(city, Date(now), offsets) }
    val day = remember(city.countryCode, city.name, today, offsetsKey) { PrayerEngine.day(city, today, offsets) }
    val sunrise = remember(city.countryCode, city.name, today) { PrayerEngine.sunrise(city, today) }

    val next = timeline.firstOrNull { it.time.time > now && state.enabled[it.index] }
    val prev = timeline.lastOrNull { it.time.time <= now }
    val remaining = if (next != null) (next.time.time - now) / 1000 else 0L
    val progress = if (next != null && prev != null && next.time.time > prev.time.time)
        ((now - prev.time.time).toFloat() / (next.time.time - prev.time.time)).coerceIn(0f, 1f) else 0f

    val timePattern = if (state.use24h) "HH:mm" else "hh:mm a"
    val hm = remember(zone, state.use24h) { SimpleDateFormat(timePattern, Locale("ar")).apply { timeZone = zone } }
    val dateFmt = remember(zone) { SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).apply { timeZone = zone } }
    val hijri = remember(city.countryCode, city.name, state.hijriOffset, today) { Hijri.format(Date(now), city, state.hijriOffset) }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column {
                Text(dateFmt.format(Date(now)), color = C.Dim, fontSize = 13.sp)
                Text(hijri, color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                val occasion = remember(today, city.countryCode, city.name, state.hijriOffset) {
                    val hd = Hijri.of(Date(now), city, state.hijriOffset)
                    Hijri.eventsOf(hd.month, hd.day).firstOrNull()?.name
                }
                if (occasion != null) Text("مناسبة اليوم: $occasion", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                    Text("${city.displayName}، ${city.countryName}", color = C.Tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { state.updateUse24h(!state.use24h) }) {
                    Text(if (state.use24h) "نظام الساعة: ٢٤ ساعة" else "نظام الساعة: ١٢ ساعة", color = C.Dim, fontSize = 13.sp)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(216.dp)) {
                    val w = 8.dp.toPx()
                    val tl = Offset(w / 2, w / 2)
                    val sz = Size(size.width - w, size.height - w)
                    drawArc(Color(0x14FFFFFF), 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                    drawArc(C.Gold, -90f, 360f * progress, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الصلاة القادمة", color = C.Dim, fontSize = 15.sp)
                    Text(next?.name ?: "-", color = C.Tx, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        String.format(Locale.US, "%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60).arabized(),
                        color = C.Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold
                    )
                    Text(if (next != null) hm.format(next.time) else "", color = C.Dim, fontSize = 14.sp)
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("الشروق", color = C.Dim, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(hm.format(sunrise), color = C.Dim, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        items(day) { p ->
            val isNext = next != null && p.index == next.index && p.time.time == next.time.time
            val past = p.time.time <= now
            Surface(
                shape = RoundedCornerShape(16.dp), color = if (isNext) C.S2 else C.S1,
                border = BorderStroke(1.dp, if (isNext) C.Gold else C.Edge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(start = 16.dp, end = 6.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.name, color = if (past) C.Dim else C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(hm.format(p.time), color = if (isNext) C.Gold else if (past) C.Dim else C.Tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    if (state.offsets[p.index] != 0) {
                        Text(
                            if (state.offsets[p.index] > 0) "+${state.offsets[p.index].arabized()}" else state.offsets[p.index].arabized(),
                            color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(onClick = { state.toggle(p.index); AdhanScheduler.scheduleNext(ctx) }) {
                        Icon(
                            if (state.enabled[p.index]) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                            contentDescription = "تنبيه ${p.name}", tint = if (state.enabled[p.index]) C.Gold else C.Dim
                        )
                    }
                }
            }
        }
    }
    // أيقونة الإذاعة: موجات راديو فوق أقصى اليسار، وداخل الرئيسية فقط (TopEnd في RTL = اليسار فعليًا)
    FloatingActionButton(
        onClick = { hub.toggleRadio() },
        containerColor = C.Gold,
        contentColor = C.OnGold,
        shape = CircleShape,
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp).size(64.dp)
    ) {
        RadioWavesIcon(C.OnGold)
    }
    }
}

/** أيقونة إذاعة: نقطة وأقواس موجات صاعدة (خطوط)، بدون علامة تشغيل */
@Composable
private fun RadioWavesIcon(color: Color) {
    Canvas(Modifier.size(34.dp)) {
        val dot = Offset(size.width / 2, size.height * 0.68f)
        drawCircle(color, radius = 3.0.dp.toPx(), center = dot)
        listOf(9.dp.toPx(), 15.dp.toPx(), 21.dp.toPx()).forEach { r ->
            drawArc(
                color, startAngle = -152f, sweepAngle = 124f, useCenter = false,
                topLeft = Offset(dot.x - r, dot.y - r), size = Size(2 * r, 2 * r),
                style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
