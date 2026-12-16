package com.elmoshy.etijah

import android.content.Intent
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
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

    val countries = remember { LocationRepo.countries(ctx) }
    var countryExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }
    var countryQuery by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
    val selectedCountry = countries.firstOrNull { it.code == state.city.countryCode } ?: countries.firstOrNull()

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("إعدادات الأذان", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold) }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الموقع", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("اختر الدولة ثم المدينة (أو اسمح بالموقع ليتم الاختيار تلقائيًا).", color = C.Dim, fontSize = 13.sp)

                    ExposedDropdownMenuBox(expanded = countryExpanded, onExpandedChange = { countryExpanded = it }) {
                        OutlinedTextField(
                            value = selectedCountry?.ar?.ifBlank { selectedCountry.name } ?: state.city.countryName,
                            onValueChange = {}, readOnly = true, label = { Text("الدولة") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Gold, focusedLabelColor = C.Gold, focusedTextColor = C.Tx, unfocusedTextColor = C.Tx)
                        )
                        ExposedDropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                            OutlinedTextField(
                                value = countryQuery, onValueChange = { countryQuery = it },
                                placeholder = { Text("ابحث عن دولة") }, modifier = Modifier.padding(8.dp).fillMaxWidth(), singleLine = true
                            )
                            val filtered = countries.filter { countryQuery.isBlank() || it.ar.contains(countryQuery, true) || it.name.contains(countryQuery, true) || it.code.contains(countryQuery, true) }.take(200)
                            filtered.forEach { c ->
                                DropdownMenuItem(text = { Text(c.ar.ifBlank { c.name }) }, onClick = {
                                    val first = c.cities.firstOrNull()
                                    if (first != null) state.updateCity(LocationRepo.toCity(c, first))
                                    AdhanScheduler.scheduleNext(ctx)
                                    countryExpanded = false; countryQuery = ""
                                })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(expanded = cityExpanded, onExpandedChange = { cityExpanded = it }) {
                        OutlinedTextField(
                            value = state.city.displayName,
                            onValueChange = {}, readOnly = true, label = { Text("المدينة") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Gold, focusedLabelColor = C.Gold, focusedTextColor = C.Tx, unfocusedTextColor = C.Tx)
                        )
                        ExposedDropdownMenu(expanded = cityExpanded, onDismissRequest = { cityExpanded = false }) {
                            OutlinedTextField(
                                value = cityQuery, onValueChange = { cityQuery = it },
                                placeholder = { Text("ابحث عن مدينة") }, modifier = Modifier.padding(8.dp).fillMaxWidth(), singleLine = true
                            )
                            val list = (selectedCountry?.cities ?: emptyList())
                                .filter { cityQuery.isBlank() || it.name.contains(cityQuery, true) || it.displayName.contains(cityQuery.trim()) }
                                .take(300)
                            list.forEach { cl ->
                                DropdownMenuItem(text = { Text(cl.displayName) }, onClick = {
                                    val c = selectedCountry ?: return@DropdownMenuItem
                                    state.updateCity(LocationRepo.toCity(c, cl))
                                    AdhanScheduler.scheduleNext(ctx)
                                    cityExpanded = false; cityQuery = ""
                                })
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("نظام الوقت", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (state.use24h) "٢٤ ساعة" else "١٢ ساعة", color = C.Dim, fontSize = 13.sp)
                    }
                    Switch(checked = state.use24h, onCheckedChange = { state.updateUse24h(it) }, colors = SwitchDefaults.colors(checkedTrackColor = C.Gold))
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, if (ignoring) C.Edge else C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (ignoring) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryAlert, null, tint = C.Gold, modifier = Modifier.size(28.dp))
                        Column {
                            Text(if (ignoring) "تعمل بدون تقييد بطارية" else "البطارية قد تمنع الأذان", color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (!ignoring) Text("اسمح للتطبيق بالعمل في الخلفية ليصل الأذان في وقته.", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!ignoring) Button(onClick = { BatteryHelper.request(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("السماح") }
                        OutlinedButton(onClick = { BatteryHelper.appDetails(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إعدادات التطبيق", color = C.Gold) }
                    }
                }
            }
        }

        if (!exactAlarm) item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Gold), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("إذن المنبهات الدقيقة مطلوب", color = C.Tx, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("بدونه قد يتأخر الأذان على بعض الأجهزة.", color = C.Dim, fontSize = 13.sp)
                    Button(onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تفعيل المنبهات الدقيقة") }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تذكير قبل الأذان", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0 to "إيقاف", 5 to "٥ د", 10 to "١٠ د", 15 to "١٥ د", 20 to "٢٠ د").forEach { (v, label) ->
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
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تعديل المواقيت (دقائق)", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("قدّم أو أخّر وقت كل صلاة حسب الرؤية المحلية.", color = C.Dim, fontSize = 13.sp)
                    PrayerEngine.prayerNames.forEachIndexed { i, name ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, color = C.Tx, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { state.adjustOffset(i, -1); AdhanScheduler.scheduleNext(ctx) }) { Icon(Icons.Rounded.Remove, "إنقاص", tint = C.Gold) }
                            Text(if (state.offsets[i] > 0) "+${state.offsets[i].arabized()}" else state.offsets[i].arabized(), color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { state.adjustOffset(i, 1); AdhanScheduler.scheduleNext(ctx) }) { Icon(Icons.Rounded.Add, "زيادة", tint = C.Gold) }
                        }
                    }
                }
            }
        }

        item {
            val city = state.city
            Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("التقويم الهجري", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    InfoRow("طريقة الحساب", city.methodName)
                    InfoRow("تاريخ اليوم", Hijri.format(Date(), city, state.hijriOffset))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تعديل الهجري (أيام)", color = C.Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { state.adjustHijri(-1) }, enabled = state.hijriOffset > -2) { Icon(Icons.Rounded.Remove, "يوم أقل", tint = C.Gold) }
                        Text(if (state.hijriOffset > 0) "+${state.hijriOffset.arabized()}" else state.hijriOffset.arabized(), color = C.Tx, fontSize = 15.sp)
                        IconButton(onClick = { state.adjustHijri(1) }, enabled = state.hijriOffset < 2) { Icon(Icons.Rounded.Add, "يوم أكثر", tint = C.Gold) }
                    }
                }
            }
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
