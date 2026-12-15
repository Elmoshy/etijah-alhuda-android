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
            Box {
                OutlinedButton(onClick = { cityMenu = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("المدينة: ${Cities.all[state.cityIndex].name}", color = C.Tx, fontSize = 16.sp)
                }
                DropdownMenu(expanded = cityMenu, onDismissRequest = { cityMenu = false }) {
                    Cities.all.forEachIndexed { i, c ->
                        DropdownMenuItem(text = { Text("${c.name} — ${c.country.name}") }, onClick = { state.selectCity(i); cityMenu = false; AdhanScheduler.scheduleNext(ctx) })
                    }
                }
            }
        }

        item { ReminderCard(state) }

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
