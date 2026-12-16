package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(state: AppState) {
    val city = state.city
    var hijriMode by remember { mutableStateOf(false) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDay by remember { mutableStateOf<Date?>(null) }
    val today = remember { Date() }
    val todayH = remember(city.countryCode, state.hijriOffset) { Hijri.of(today, city, state.hijriOffset) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("التقويم", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { hijriMode = false; monthOffset = 0 }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (!hijriMode) C.Gold else C.S1, contentColor = if (!hijriMode) C.OnGold else C.Dim)) { Text("ميلادي") }
            Button(onClick = { hijriMode = true; monthOffset = 0 }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (hijriMode) C.Gold else C.S1, contentColor = if (hijriMode) C.OnGold else C.Dim)) { Text("هجري") }
        }
        Spacer(Modifier.height(12.dp))

        val cal = remember(monthOffset, hijriMode) { Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) } }
        val base = cal.time
        val h = Hijri.of(base, city, state.hijriOffset)
        val title = if (hijriMode) "${Hijri.months.getOrElse(h.month - 1) { "" }} ${h.year.arabized()} هـ" else {
            val df = SimpleDateFormat("MMMM yyyy", Locale("ar")); df.format(base)
        }
        MonthHeader(title, { monthOffset-- }, { monthOffset++ })
        Spacer(Modifier.height(8.dp))
        WeekHeader()
        Spacer(Modifier.height(6.dp))

        val monthCal = Calendar.getInstance().apply { time = base; set(Calendar.DAY_OF_MONTH, 1) }
        val firstDow = monthCal.get(Calendar.DAY_OF_WEEK) - 1
        val maxDay = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Int?>()
        repeat(firstDow) { cells.add(null) }
        for (d in 1..maxDay) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(cells.chunked(7)) { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { day ->
                        val cellCal = if (day != null) Calendar.getInstance().apply { time = base; set(Calendar.DAY_OF_MONTH, day) } else null
                        val isToday = cellCal != null && isSameDay(cellCal.time, today)
                        val hd = cellCal?.let { Hijri.of(it.time, city, state.hijriOffset) }
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(if (isToday) C.Gold else C.S1)
                            .clickable(enabled = day != null) { if (cellCal != null) selectedDay = cellCal.time }, contentAlignment = Alignment.Center) {
                            if (day != null && hd != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text((if (hijriMode) hd.day else day).arabized(), color = if (isToday) C.OnGold else C.Tx, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text((if (hijriMode) day else hd.day).arabized(), color = if (isToday) C.OnGold else C.Dim, fontSize = 9.sp)
                                    if (Hijri.eventsOf(hd.month, hd.day).isNotEmpty()) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(if (isToday) C.OnGold else C.Gold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val todayOccasion = Hijri.eventsOf(todayH.month, todayH.day).firstOrNull()
            if (todayOccasion != null) item {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = C.S2, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth()) {
                    Text("مناسبة اليوم: ${todayOccasion.name}", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                }
            }
            val sel = selectedDay
            if (sel != null) item {
                Spacer(Modifier.height(8.dp))
                val sh = Hijri.of(sel, city, state.hijriOffset)
                val sOcc = Hijri.eventsOf(sh.month, sh.day).firstOrNull()
                Surface(shape = RoundedCornerShape(14.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(Hijri.format(sel, city, state.hijriOffset), color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(sOcc?.name ?: "لا توجد مناسبة في هذا اليوم", color = if (sOcc != null) C.Gold else C.Dim, fontSize = 14.sp, fontWeight = if (sOcc != null) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            item {
                Spacer(Modifier.height(10.dp))
                val monthEvents = Hijri.events.filter { it.month == h.month }
                Text("مناسبات شهر ${Hijri.months.getOrElse(h.month - 1) { "" }}", color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (monthEvents.isEmpty()) Text("لا توجد مناسبات معروفة لهذا الشهر.", color = C.Dim)
            }
            items(Hijri.events.filter { it.month == h.month }) { ev ->
                Surface(shape = RoundedCornerShape(12.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (ev.endDay > ev.day) "${ev.day.arabized()} - ${ev.endDay.arabized()}" else ev.day.arabized()} ${Hijri.months.getOrElse(ev.month - 1) { "" }}", color = C.Gold, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(ev.name, color = C.Tx)
                    }
                }
            }
        }
    }
}

private fun isSameDay(a: Date, b: Date): Boolean {
    val ca = Calendar.getInstance().apply { time = a }
    val cb = Calendar.getInstance().apply { time = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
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
