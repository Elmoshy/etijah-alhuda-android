package com.elmoshy.etijah

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val dateFmt = remember(zone) { SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).apply { timeZone = zone } }
    val hijri = remember(city.countryCode, city.name, state.hijriOffset, today) { Hijri.format(Date(now), city, state.hijriOffset) }
    val occasion = remember(today, city.countryCode, city.name, state.hijriOffset) {
        val hd = Hijri.of(Date(now), city, state.hijriOffset)
        Hijri.eventsOf(hd.month, hd.day).firstOrNull()?.name
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── واجهة المحراب: التاريخ، الصلاة القادمة، الشروق ─────────────
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.page, vertical = Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                // شريط علوي: الموقع ونظام الساعة
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    RoyalPill(onClick = null) {
                        Icon(Icons.Rounded.LocationOn, null, tint = C.Primary, modifier = Modifier.size(14.dp))
                        Text("${city.displayName}، ${city.countryName}", style = T.labelSm, color = C.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    RoyalPill(onClick = { state.updateUse24h(!state.use24h) }) {
                        Icon(Icons.Rounded.Schedule, null, tint = C.Primary, modifier = Modifier.size(12.dp))
                        Text(if (state.use24h) "نظام ٢٤ ساعة" else "نظام ١٢ ساعة", style = T.labelSm, color = C.OnSurfaceVariant)
                    }
                }

                // التاريخ الهجري والميلادي والمناسبة
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(hijri, style = T.quranMd, color = C.Primary, maxLines = 1)
                    Text(dateFmt.format(Date(now)), style = T.labelSm, color = C.OnSurfaceVariant)
                    if (occasion != null) {
                        Surface(
                            shape = RoundedCornerShape(Radius.full),
                            color = C.SecondaryContainer.copy(alpha = 0.70f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, C.OutlineVariant.copy(alpha = 0.70f))
                        ) {
                            Row(
                                Modifier.padding(horizontal = Space.md, vertical = Space.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                Icon(Icons.Rounded.Brightness7, null, tint = C.Primary, modifier = Modifier.size(12.dp))
                                Text("مناسبة اليوم: $occasion", style = T.labelSm, color = C.OnSurface)
                            }
                        }
                    }
                }

                // قرص العد التنازلي الملكي
                Box(Modifier.fillMaxWidth().padding(vertical = Space.xs), contentAlignment = Alignment.Center) {
                    CountdownDial(next, remaining, progress, hm)
                }

                // شريط الشروق
                Surface(
                    shape = RoundedCornerShape(Radius.card),
                    color = C.SurfaceLow.copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, C.Primary.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Icon(Icons.Rounded.WbTwilight, null, tint = C.Primary, modifier = Modifier.size(16.dp))
                            Text("الشروق", style = T.labelLg, color = C.OnSurface)
                        }
                        Text(hm.format(sunrise), style = T.titleMd, color = C.Primary)
                    }
                }
            }

            GoldHairline()

            // ── الجسم: الإذاعة ومواقيت الصلوات ─────────────────────────────
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.page).padding(top = Space.md, bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                // بطاقة إذاعة القرآن الكريم
                EtCard(
                    onClick = { hub.toggleRadio() },
                    contentPadding = PaddingValues(horizontal = Space.cardH, vertical = Space.cardV)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .background(C.SecondaryContainer.copy(alpha = 0.75f))
                                .border(1.dp, C.Primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Radio, null, tint = C.Primary, modifier = Modifier.size(16.dp)) }

                        Column(Modifier.weight(1f)) {
                            Text("إذاعة القرآن الكريم", style = T.titleMd, color = C.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${city.displayName} • بث مباشر — اضغط للتشغيل",
                                style = T.labelSm, color = C.OnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(C.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (hub.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل أو إيقاف إذاعة القرآن الكريم",
                                tint = C.OnPrimary, modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // عنوان القسم
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("مواقيت الصلوات", style = T.headlineMd, color = C.OnSurface)
                    Spacer(Modifier.weight(1f))
                    Text("اضغط لتعديل الدقائق", style = T.labelSm, color = C.OnSurfaceVariant)
                }

                // الصلوات الخمس
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    day.forEach { p -> PrayerRow(p, next, now, hm, state, ctx) }
                }
            }
        }
    }
}

/** حبة زجاجية صغيرة (الموقع / نظام الساعة) */
@Composable
private fun RoyalPill(onClick: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.full)
    val base = Modifier
        .heightIn(min = Space.touch)
        .clip(shape)
        .background(C.SurfaceLow.copy(alpha = 0.65f))
        .border(1.dp, C.OutlineVariant.copy(alpha = 0.70f), shape)
        .then(if (onClick != null) Modifier.clickableSafe(onClick) else Modifier)
        .padding(horizontal = Space.md, vertical = Space.xs)
    Row(base, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs), content = content)
}

private fun Modifier.clickableSafe(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)

/** قرص العد التنازلي: إطار المحراب + الحلقة الذهبية */
@Composable
private fun CountdownDial(next: PrayerItem?, remaining: Long, progress: Float, hm: SimpleDateFormat) {
    Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
        // زخرفة الإطار: مربعان متقاطعان + دائرة منقّطة
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension / 200f
            val c = Offset(size.width / 2, size.height / 2)
            val side = 132f * s
            drawRect(
                C.Primary.copy(alpha = 0.30f), topLeft = Offset(c.x - side / 2, c.y - side / 2),
                size = Size(side, side), style = Stroke(0.9f * s)
            )
            rotate(45f, c) {
                drawRect(
                    C.Primary.copy(alpha = 0.30f), topLeft = Offset(c.x - side / 2, c.y - side / 2),
                    size = Size(side, side), style = Stroke(0.9f * s)
                )
            }
            drawCircle(
                C.Primary.copy(alpha = 0.30f), radius = 95f * s, center = c,
                style = Stroke(0.6f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * s, 5f * s)))
            )
        }

        Box(
            Modifier.size(176.dp).clip(CircleShape)
                .background(C.SurfaceLowest.copy(alpha = 0.55f))
                .border(1.dp, C.Primary.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.minDimension / 200f
                val c = Offset(size.width / 2, size.height / 2)
                val r = 88f * s
                val tl = Offset(c.x - r, c.y - r)
                val sz = Size(2 * r, 2 * r)
                drawCircle(C.Track, radius = r, center = c, style = Stroke(6f * s))
                drawCircle(
                    C.OutlineVariant, radius = r, center = c,
                    style = Stroke(1f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 6f * s)))
                )
                drawArc(
                    C.Primary, -90f, 360f * progress, false, topLeft = tl, size = sz,
                    style = Stroke(7f * s, cap = StrokeCap.Round)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier.padding(horizontal = Space.md)
            ) {
                Text("الصلاة القادمة", style = T.labelSm, color = C.OnSurfaceVariant)
                Text(next?.name ?: "-", style = T.headlineLg, color = C.OnSurface, maxLines = 1)
                Text(
                    String.format(Locale.US, "%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60).arabized(),
                    style = T.displayLgMobile, color = C.Primary, maxLines = 1
                )
                Text(if (next != null) hm.format(next.time) else "", style = T.labelSm, color = C.OnSurfaceVariant)
            }
        }
    }
}

/** صف صلاة: أيقونة الصلاة، الاسم، الوقت، وجرس التنبيه */
@Composable
private fun PrayerRow(p: PrayerItem, next: PrayerItem?, now: Long, hm: SimpleDateFormat, state: AppState, ctx: android.content.Context) {
    val isNext = next != null && p.index == next.index && p.time.time == next.time.time
    val past = p.time.time <= now
    val icon = when (p.index) {
        0 -> Icons.Rounded.DarkMode
        1 -> Icons.Rounded.LightMode
        2 -> Icons.Rounded.WbSunny
        3 -> Icons.Rounded.WbTwilight
        else -> Icons.Rounded.Bedtime
    }
    val iconTint = when {
        isNext -> C.Primary
        p.index == 3 -> C.Primary
        past -> C.OnSurfaceVariant
        else -> C.OnSurfaceVariant
    }
    EtSurface(selected = isNext) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Space.row).padding(horizontal = Space.cardH, vertical = Space.cardV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(16.dp))
            Text(
                p.name, style = T.titleMd,
                color = if (past) C.OnSurfaceVariant else C.OnSurface,
                modifier = Modifier.weight(1f)
            )
            if (state.offsets[p.index] != 0) {
                GoldBadge(
                    if (state.offsets[p.index] > 0) "+${state.offsets[p.index].arabized()} د" else "${state.offsets[p.index].arabized()} د"
                )
            }
            Text(
                hm.format(p.time), style = T.titleMd,
                color = if (isNext) C.Primary else if (past) C.OnSurfaceVariant else C.OnSurface
            )
            IconButton(
                onClick = { state.toggle(p.index); AdhanScheduler.scheduleNext(ctx) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    when {
                        !state.enabled[p.index] -> Icons.Rounded.NotificationsOff
                        isNext -> Icons.Rounded.NotificationsActive
                        else -> Icons.Rounded.Notifications
                    },
                    contentDescription = "تنبيه ${p.name}",
                    tint = if (state.enabled[p.index]) C.Primary else C.OnSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
