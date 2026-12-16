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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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

    val dayDhikr = remember(today) {
        val idx = Math.floorMod(today.toEpochDay(), AdhkarData.home.size.toLong()).toInt()
        AdhkarData.home[idx]
    }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                    Text("${city.name}، ${city.countryName}", color = C.Tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { state.updateUse24h(!state.use24h) }) {
                    Text(if (state.use24h) "نظام الساعة: 24 ساعة" else "نظام الساعة: 12 ساعة", color = C.Dim, fontSize = 13.sp)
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
                        String.format(Locale.US, "%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60),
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
                            if (state.offsets[p.index] > 0) "+${state.offsets[p.index]}" else "${state.offsets[p.index]}",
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
        item {
            Spacer(Modifier.height(6.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = C.S2, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(dayDhikr.cat, color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(dayDhikr.text, color = C.Tx, fontSize = 17.sp, lineHeight = 27.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("${dayDhikr.src} • اضغط تبويب الأذكار للمزيد", color = C.Dim, fontSize = 12.sp)
                }
            }
        }
    }
    // أيقونة الإذاعة: فوق أقصى اليسار، وداخل الرئيسية فقط (TopEnd في RTL = اليسار فعليًا)
    FloatingActionButton(
        onClick = { hub.toggleRadio() },
        containerColor = C.Gold,
        contentColor = C.OnGold,
        shape = CircleShape,
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp).size(64.dp)
    ) {
        Icon(
            if (hub.radioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (hub.radioPlaying) "إيقاف إذاعة القرآن الكريم" else "تشغيل إذاعة القرآن الكريم",
            modifier = Modifier.size(32.dp)
        )
    }
    }
}
