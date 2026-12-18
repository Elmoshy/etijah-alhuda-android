package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

    Column(
        Modifier.fillMaxSize().padding(horizontal = Space.page).padding(top = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        RoyalHeader(
            title = "التقويم الهجري",
            subtitle = "والمناسبات الإسلامية",
            trailing = {
                // هجري / ميلادي
                Row(
                    Modifier.clip(RoundedCornerShape(Radius.full))
                        .background(C.SurfaceLow.copy(alpha = 0.70f))
                        .border(1.dp, C.OutlineVariant.copy(alpha = 0.70f), RoundedCornerShape(Radius.full))
                        .padding(Space.xs),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    listOf(false to "ميلادي", true to "هجري").forEach { (h, label) ->
                        val on = hijriMode == h
                        Box(
                            Modifier.clip(RoundedCornerShape(Radius.full))
                                .background(if (on) C.SecondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                .then(if (on) Modifier.border(1.dp, C.OutlineVariant, RoundedCornerShape(Radius.full)) else Modifier)
                                .clickable { hijriMode = h; monthOffset = 0 }
                                .padding(horizontal = Space.md, vertical = Space.xs)
                        ) {
                            Text(label, style = T.labelSm, color = if (on) C.Primary else C.OnSurfaceVariant)
                        }
                    }
                }
            }
        )

        // شبكة الشهر
        Surface(
            shape = RoundedCornerShape(Radius.md),
            color = C.SurfaceLow.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, C.OutlineVariant.copy(alpha = 0.70f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(Space.cardH), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                val cal = remember(monthOffset, hijriMode) { Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) } }
                val base = cal.time
                val h = Hijri.of(base, city, state.hijriOffset)
                val title = if (hijriMode) "${Hijri.months.getOrElse(h.month - 1) { "" }} ${h.year.arabized()} هـ"
                else SimpleDateFormat("MMMM yyyy", Locale("ar")).format(base)

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton48(onClick = { monthOffset-- }) { Icon(Icons.Rounded.ChevronRight, "الشهر السابق", tint = C.Primary, modifier = Modifier.size(18.dp)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, style = T.titleMd, color = C.OnSurface)
                        Text(
                            if (hijriMode) SimpleDateFormat("MMMM yyyy", Locale("ar")).format(base)
                            else "${Hijri.months.getOrElse(h.month - 1) { "" }} ${h.year.arabized()} هـ",
                            style = T.labelSm, color = C.OnSurfaceVariant
                        )
                    }
                    IconButton48(onClick = { monthOffset++ }) { Icon(Icons.Rounded.ChevronLeft, "الشهر التالي", tint = C.Primary, modifier = Modifier.size(18.dp)) }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    listOf("ح", "ن", "ث", "ر", "خ", "ج", "س").forEachIndexed { i, d ->
                        Text(
                            d, style = T.labelSm,
                            color = if (i == 5) C.Primary else C.OnSurfaceVariant,
                            modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                        )
                    }
                }

                val monthCal = remember(monthOffset) { Calendar.getInstance().apply { time = base; set(Calendar.DAY_OF_MONTH, 1) } }
                val firstDow = monthCal.get(Calendar.DAY_OF_WEEK) - 1
                val maxDay = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val cells = mutableListOf<Int?>()
                repeat(firstDow) { cells.add(null) }
                for (d in 1..maxDay) cells.add(d)
                while (cells.size % 7 != 0) cells.add(null)

                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                            week.forEach { day ->
                                val cellCal = if (day != null) Calendar.getInstance().apply { time = base; set(Calendar.DAY_OF_MONTH, day) } else null
                                val isToday = cellCal != null && isSameDay(cellCal.time, today)
                                val hd = cellCal?.let { Hijri.of(it.time, city, state.hijriOffset) }
                                val selected = cellCal != null && selectedDay != null && isSameDay(cellCal.time, selectedDay!!)
                                Box(
                                    Modifier.weight(1f).height(Space.touch)
                                        .clip(RoundedCornerShape(Radius.card))
                                        .background(
                                            when {
                                                isToday -> C.Primary
                                                selected -> C.SecondaryContainer
                                                else -> C.SurfaceHigh.copy(alpha = 0.40f)
                                            }
                                        )
                                        .then(if (selected && !isToday) Modifier.border(1.dp, C.Primary, RoundedCornerShape(Radius.card)) else Modifier)
                                        .clickable(enabled = day != null) { if (cellCal != null) selectedDay = cellCal.time },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day != null && hd != null) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                (if (hijriMode) hd.day else day).arabized(),
                                                style = T.labelLg,
                                                color = if (isToday) C.OnPrimary else if (selected) C.Primary else C.OnSurface
                                            )
                                            Text(
                                                (if (hijriMode) day else hd.day).arabized(),
                                                style = T.labelSm,
                                                color = (if (isToday) C.OnPrimary else C.OnSurfaceVariant).copy(
                                                    alpha = if (isToday) 1f else 0.70f
                                                )
                                            )
                                        }
                                        if (Hijri.eventsOf(hd.month, hd.day).isNotEmpty()) {
                                            Box(
                                                Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                                                    .size(6.dp).clip(CircleShape)
                                                    .background(if (isToday) C.OnPrimary else C.Primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // تفاصيل اليوم المحدد
        val sel = selectedDay
        val shown = sel ?: today
        val sh = Hijri.of(shown, city, state.hijriOffset)
        Surface(
            shape = RoundedCornerShape(Radius.md),
            color = C.SurfaceLow.copy(alpha = 0.70f),
            border = BorderStroke(1.dp, C.Primary.copy(alpha = 0.50f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${SimpleDateFormat("EEEE", Locale("ar")).format(shown)} ${sh.day.arabized()} ${Hijri.months.getOrElse(sh.month - 1) { "" }} ${sh.year.arabized()} هـ",
                        style = T.titleMd, color = C.Primary
                    )
                    Text(
                        "الموافق ${SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(shown)} م",
                        style = T.labelSm, color = C.OnSurfaceVariant
                    )
                }
                if (sel == null || isSameDay(shown, today)) {
                    Box(
                        Modifier.clip(RoundedCornerShape(Radius.full))
                            .background(C.SecondaryContainer)
                            .border(1.dp, C.OutlineVariant, RoundedCornerShape(Radius.full))
                            .padding(horizontal = Space.md, vertical = Space.xs)
                    ) { Text("اليوم", style = T.labelSm, color = C.Primary) }
                }
            }
        }

        // مناسبات الشهر
        val monthH = Hijri.of(Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) }.time, city, state.hijriOffset)
        val monthEvents = Hijri.events.filter { it.month == monthH.month }
        LazyColumn(contentPadding = PaddingValues(bottom = Space.xl), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            item { Text("المناسبات الإسلامية", style = T.titleMd, color = C.OnSurface, modifier = Modifier.padding(bottom = Space.xs)) }
            if (monthEvents.isEmpty()) item {
                Text("لا توجد مناسبات معروفة لهذا الشهر.", style = T.bodyMd, color = C.OnSurfaceVariant)
            }
            items(monthEvents) { ev ->
                Surface(
                    shape = RoundedCornerShape(Radius.md),
                    color = C.SurfaceLow.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, C.OutlineVariant.copy(alpha = 0.70f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Space.cardH, vertical = Space.cardV),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(C.Primary))
                            Text(ev.name, style = T.bodyMd, color = C.OnSurface)
                        }
                        Text(
                            "${if (ev.endDay > ev.day) "${ev.day.arabized()}–${ev.endDay.arabized()}" else ev.day.arabized()} ${Hijri.months.getOrElse(ev.month - 1) { "" }}",
                            style = T.labelSm, color = C.Primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconButton48(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(Space.touch).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        content()
    }
}

private fun isSameDay(a: Date, b: Date): Boolean {
    val ca = Calendar.getInstance().apply { time = a }
    val cb = Calendar.getInstance().apply { time = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}
