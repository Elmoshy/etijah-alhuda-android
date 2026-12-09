package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
            ) { Text("┘à┘è┘ä╪º╪»┘è") }
            Button(
                onClick = { hijriMode = true; monthOffset = 0 }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (hijriMode) C.Gold else C.S1, contentColor = if (hijriMode) C.OnGold else C.Dim)
            ) { Text("┘ç╪¼╪▒┘è") }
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
            val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1 // ╪º┘ä╪ú╪¡╪»=0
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
                    item { Text("┘à┘å╪º╪│╪¿╪º╪¬ ╪º┘ä╪┤┘ç╪▒", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)) }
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
            MonthHeader("${Hijri.months[hm - 1]} $hy ┘ç┘Ç", { monthOffset-- }, { monthOffset++ })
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
                    item { Text("┘à┘å╪º╪│╪¿╪º╪¬ ${Hijri.months[hm - 1]}", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)) }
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
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.KeyboardArrowRight, "╪º┘ä╪┤┘ç╪▒ ╪º┘ä╪│╪º╪¿┘é", tint = C.Gold) }
        Text(title, color = C.Tx, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        IconButton(onClick = onNext) { Icon(Icons.Rounded.KeyboardArrowLeft, "╪º┘ä╪┤┘ç╪▒ ╪º┘ä╪¬╪º┘ä┘è", tint = C.Gold) }
    }
}

@Composable
private fun WeekHeader() {
    Row(Modifier.fillMaxWidth()) {
        listOf("╪ú╪¡╪»", "╪º╪½┘å┘è┘å", "╪½┘ä╪º╪½╪º╪í", "╪ú╪▒╪¿╪╣╪º╪í", "╪«┘à┘è╪│", "╪¼┘à╪╣╪⌐", "╪│╪¿╪¬").forEach { d ->
            Text(d, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
}
