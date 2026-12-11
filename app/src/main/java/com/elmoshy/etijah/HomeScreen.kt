package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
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
fun HomeScreen(state: AppState) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    val city = Cities.all[state.cityIndex]
    val country = city.country
    val zone = remember(country.tz) { TimeZone.getTimeZone(country.tz) }

    // اليوم بيتحدد بتوقيت المدينة مش بتوقيت الجهاز
    val today = remember(state.cityIndex, now / 60_000L) { PrayerEngine.localDate(city, Date(now)) }
    val timeline = remember(state.cityIndex, today) { PrayerEngine.timeline(city, Date(now)) }
    val day = remember(state.cityIndex, today) { PrayerEngine.day(city, today) }

    val next = timeline.firstOrNull { it.time.time > now && state.enabled[it.index] }
    val prev = timeline.lastOrNull { it.time.time <= now }
    val remaining = if (next != null) (next.time.time - now) / 1000 else 0L
    val progress = if (next != null && prev != null && next.time.time > prev.time.time)
        ((now - prev.time.time).toFloat() / (next.time.time - prev.time.time)).coerceIn(0f, 1f) else 0f

    val hm = remember(zone, state.clock24) { SimpleDateFormat(if (state.clock24) "HH:mm" else "h:mm", Locale.US).apply { timeZone = zone } }
    val ap = remember(zone) { SimpleDateFormat("a", Locale.US).apply { timeZone = zone } }
    val clock = { d: Date -> hm.format(d) + if (state.clock24) "" else if (ap.format(d) == "AM") " ص" else " م" }
    val dateFmt = remember(zone) { SimpleDateFormat("EEEE d MMMM", Locale("ar")).apply { timeZone = zone } }
    val hijri = remember(country.id, state.hijriOffset, today) { Hijri.format(Date(now), country, state.hijriOffset) }

    LazyColumn(contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column {
                Text(dateFmt.format(Date(now)), color = C.Dim, fontSize = 13.sp)
                Text(hijri, color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                    Text("${city.name}، ${country.name}", color = C.Tx, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { state.toggleClock() }) { Text(if (state.clock24) "نظام الساعة: 24 ساعة" else "نظام الساعة: 12 ساعة", color = C.Dim, fontSize = 13.sp) }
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
                    Text(next?.name ?: "—", color = C.Tx, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        String.format(Locale.US, "%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60),
                        color = C.Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold
                    )
                    Text(clock(next?.time ?: Date(now)), color = C.Dim, fontSize = 14.sp)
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
                    Text(clock(p.time), color = if (isNext) C.Gold else if (past) C.Dim else C.Tx, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { state.toggle(p.index); AdhanScheduler.scheduleNext(ctx) }) {
                        Icon(
                            if (state.enabled[p.index]) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                            contentDescription = "تفعيل أذان ${p.name}", tint = if (state.enabled[p.index]) C.Gold else C.Dim
                        )
                    }
                }
            }
        }
    }
}
