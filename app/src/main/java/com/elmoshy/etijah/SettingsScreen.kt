package com.elmoshy.etijah

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.util.Date

@Composable
fun SettingsScreen(state: AppState) {
    val ctx = LocalContext.current
    var ignoring by remember { mutableStateOf(BatteryHelper.isIgnoring(ctx)) }
    var exactAlarm by remember { mutableStateOf(AdhanScheduler.canSchedule(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                ignoring = BatteryHelper.isIgnoring(ctx)
                exactAlarm = AdhanScheduler.canSchedule(ctx)
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    var group by remember { mutableStateOf("eg") }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { player?.release() } }
    var cityMenu by remember { mutableStateOf(false) }
    var cityQuery by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("إعدادات الأذان", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold) }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, if (ignoring) Color(0x10FFFFFF) else C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (ignoring) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryAlert, null, tint = C.Gold, modifier = Modifier.size(28.dp))
                        Column {
                            Text(if (ignoring) "توفير البطارية متعطل للتطبيق" else "توفير البطارية ممكن يأخّر الأذان", color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (!ignoring) Text("عطّله للتطبيق عشان الأذان يتنبه في وقته بالظبط", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!ignoring) Button(onClick = { BatteryHelper.request(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تعطيل توفير البطارية") }
                        OutlinedButton(onClick = { BatteryHelper.appDetails(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إعدادات التطبيق", color = C.Gold) }
                    }
                }
            }
        }

        if (!exactAlarm) item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("المنبهات الدقيقة مقفولة", color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("فعّلها عشان الأذان يتنبه في وقته بالظبط", color = C.Dim, fontSize = 13.sp)
                    Button(
                        onClick = {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("تفعيل المنبهات الدقيقة") }
                }
            }
        }

        item {
            OutlinedButton(onClick = { cityMenu = true; cityQuery = "" }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("المدينة: ${Cities.all[state.cityIndex].name} — ${Cities.all[state.cityIndex].country.name}", color = C.Tx, fontSize = 16.sp)
            }
            if (cityMenu) {
                AlertDialog(
                    onDismissRequest = { cityMenu = false },
                    confirmButton = { TextButton(onClick = { cityMenu = false }) { Text("إغلاق", color = C.Gold) } },
                    containerColor = C.S1,
                    title = { Text("اختر المدينة", color = C.Tx) },
                    text = {
                        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                            OutlinedTextField(
                                value = cityQuery, onValueChange = { cityQuery = it },
                                placeholder = { Text("ابحث عن مدينة أو دولة", color = C.Dim) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = C.Tx, unfocusedTextColor = C.Tx,
                                    focusedBorderColor = C.Gold, unfocusedBorderColor = Color(0x20FFFFFF)
                                ),
                                singleLine = true
                            )
                            Spacer(Modifier.height(8.dp))
                            val filtered = Cities.all.withIndex().filter { (_, c) ->
                                cityQuery.isBlank() || c.name.contains(cityQuery.trim()) || c.country.name.contains(cityQuery.trim())
                            }
                            LazyColumn {
                                items(filtered) { (i, c) ->
                                    val selected = i == state.cityIndex
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable { state.selectCity(i); cityMenu = false; AdhanScheduler.scheduleNext(ctx) }
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${c.name} — ${c.country.name}",
                                            color = if (selected) C.Gold else C.Tx, fontSize = 16.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, Color(0x10FFFFFF)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تذكير قبل الصلاة", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("إشعار بيوصلك قبل الأذان بالدقائق اللي تختارها", color = C.Dim, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0 to "مقفول", 5 to "5د", 10 to "10د", 15 to "15د", 20 to "20د").forEach { (v, label) ->
                            val on = state.reminderMinutes == v
                            Button(
                                onClick = { state.setReminder(v); AdhanScheduler.scheduleNext(ctx) },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S2, contentColor = if (on) C.OnGold else C.Dim)
                            ) { Text(label, fontSize = 13.sp) }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, Color(0x10FFFFFF)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("إزاحة المواقيت (دقائق)", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("زوّد أو قلّل وقت كل صلاة عن الحساب لو مدينتك بتفرق بدقايق", color = C.Dim, fontSize = 13.sp)
                    PrayerEngine.prayerNames.forEachIndexed { i, name ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, color = C.Tx, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { state.adjustOffset(i, -1); AdhanScheduler.scheduleNext(ctx) }) {
                                Icon(Icons.Rounded.Remove, "دقيقة أقل", tint = C.Gold)
                            }
                            Text(
                                if (state.offsets[i] > 0) "+${state.offsets[i]}" else "${state.offsets[i]}",
                                color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { state.adjustOffset(i, 1); AdhanScheduler.scheduleNext(ctx) }) {
                                Icon(Icons.Rounded.Add, "دقيقة أكثر", tint = C.Gold)
                            }
                        }
                    }
                }
            }
        }

        item {
            val country = Cities.all[state.cityIndex].country
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, Color(0x10FFFFFF)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الحساب والتقويم", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    InfoRow("طريقة المواقيت", country.methodName)
                    InfoRow("التقويم الهجري", country.hijriName)
                    InfoRow("تاريخ اليوم", Hijri.format(Date(), country, state.hijriOffset))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تعديل التاريخ", color = C.Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { state.adjustHijri(-1) }, enabled = state.hijriOffset > -2) {
                            Icon(Icons.Rounded.Remove, "يوم أقل", tint = C.Gold)
                        }
                        Text(if (state.hijriOffset > 0) "+${state.hijriOffset}" else "${state.hijriOffset}", color = C.Tx, fontSize = 15.sp)
                        IconButton(onClick = { state.adjustHijri(1) }, enabled = state.hijriOffset < 2) {
                            Icon(Icons.Rounded.Add, "يوم أكثر", tint = C.Gold)
                        }
                    }
                }
            }
        }

        item {
            Text("صوت الأذان", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("eg" to "مصر", "sa" to "السعودية").forEach { (g, label) ->
                    val on = group == g
                    Button(
                        onClick = { group = g }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                    ) { Text(label) }
                }
            }
        }

        items(Voices.all.filter { it.group == group }) { v ->
            val res = Voices.resId(ctx, v.id)
            val available = res != 0
            val selected = state.voice == v.id
            Surface(
                shape = RoundedCornerShape(16.dp), color = if (selected) C.S2 else C.S1,
                border = BorderStroke(1.dp, if (selected) C.Gold else Color(0x10FFFFFF)),
                modifier = Modifier.fillMaxWidth().clickable(enabled = available) { state.selectVoice(v.id) }
            ) {
                Row(Modifier.padding(horizontal = 6.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = null, enabled = available, colors = RadioButtonDefaults.colors(selectedColor = C.Gold), modifier = Modifier.padding(horizontal = 8.dp))
                    Text(v.name, color = if (available) C.Tx else C.Dim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (available) {
                        IconButton(onClick = {
                            player?.release()
                            player = MediaPlayer.create(ctx, res)?.also { it.start() }
                        }) { Icon(Icons.Rounded.PlayArrow, "سماع", tint = C.Tx) }
                    } else Text("غير مرفوع", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(end = 12.dp))
                }
            }
        }

        item {
            Button(
                onClick = { ContextCompat.startForegroundService(ctx, Intent(ctx, AdhanService::class.java)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text("اختبار الأذان", fontSize = 16.sp) }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
