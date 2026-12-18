package com.elmoshy.etijah

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

    LazyColumn(
        contentPadding = PaddingValues(start = Space.page, end = Space.page, top = Space.lg, bottom = Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        item {
            RoyalHeader(
                title = "إعدادات الأذان والموقع",
                subtitle = "تخصيص المؤذن والتنبيهات والمواقيت"
            )
        }

        // ── الموقع ونظام الساعة ──────────────────────────────────────────
        item {
            RoyalCard(title = "الموقع ونظام الساعة") {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stacked = maxWidth < 340.dp
                    if (stacked) {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                            CountryField(
                                label = "الدولة",
                                value = selectedCountry?.ar?.ifBlank { selectedCountry.name } ?: state.city.countryName,
                                expanded = countryExpanded,
                                onExpandedChange = { countryExpanded = it },
                                query = countryQuery,
                                onQuery = { countryQuery = it },
                                countries = countries,
                                onPick = { c ->
                                    val first = c.cities.firstOrNull()
                                    if (first != null) state.updateCity(LocationRepo.toCity(c, first))
                                    AdhanScheduler.scheduleNext(ctx)
                                    countryExpanded = false; countryQuery = ""
                                }
                            )
                            CityField(
                                value = state.city.displayName,
                                expanded = cityExpanded,
                                onExpandedChange = { cityExpanded = it },
                                query = cityQuery,
                                onQuery = { cityQuery = it },
                                cities = selectedCountry?.cities ?: emptyList(),
                                onPick = { cl ->
                                    val c = selectedCountry ?: return@CityField
                                    state.updateCity(LocationRepo.toCity(c, cl))
                                    AdhanScheduler.scheduleNext(ctx)
                                    cityExpanded = false; cityQuery = ""
                                }
                            )
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Box(Modifier.weight(1f)) {
                                CountryField(
                                    label = "الدولة",
                                    value = selectedCountry?.ar?.ifBlank { selectedCountry.name } ?: state.city.countryName,
                                    expanded = countryExpanded,
                                    onExpandedChange = { countryExpanded = it },
                                    query = countryQuery,
                                    onQuery = { countryQuery = it },
                                    countries = countries,
                                    onPick = { c ->
                                        val first = c.cities.firstOrNull()
                                        if (first != null) state.updateCity(LocationRepo.toCity(c, first))
                                        AdhanScheduler.scheduleNext(ctx)
                                        countryExpanded = false; countryQuery = ""
                                    }
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                CityField(
                                    value = state.city.displayName,
                                    expanded = cityExpanded,
                                    onExpandedChange = { cityExpanded = it },
                                    query = cityQuery,
                                    onQuery = { cityQuery = it },
                                    cities = selectedCountry?.cities ?: emptyList(),
                                    onPick = { cl ->
                                        val c = selectedCountry ?: return@CityField
                                        state.updateCity(LocationRepo.toCity(c, cl))
                                        AdhanScheduler.scheduleNext(ctx)
                                        cityExpanded = false; cityQuery = ""
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(Space.sm))
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.OutlineVariant.copy(alpha = 0.50f)))
                Row(
                    Modifier.fillMaxWidth().padding(top = Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("استخدام نظام ٢٤ ساعة", style = T.bodyMd, color = C.OnSurface, modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.use24h,
                        onCheckedChange = { state.updateUse24h(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = C.OnPrimary,
                            checkedTrackColor = C.Primary,
                            uncheckedThumbColor = C.OnSurfaceVariant,
                            uncheckedTrackColor = C.SurfaceHigh
                        )
                    )
                }
            }
        }

        // ── التذكير قبل الأذان ───────────────────────────────────────────
        item {
            RoyalCard(title = "التذكير قبل الأذان") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    listOf(0 to "إيقاف", 5 to "٥ د", 10 to "١٠ د", 15 to "١٥ د", 20 to "٢٠ د").forEach { (v, label) ->
                        val on = state.reminderMinutes == v
                        val shape = RoundedCornerShape(Radius.full)
                        Box(
                            Modifier.weight(1f)
                                .clip(shape)
                                .background(if (on) C.SecondaryContainer else C.Surface)
                                .border(1.dp, if (on) C.Primary else C.OutlineVariant, shape)
                                .clickable { state.setReminder(v); AdhanScheduler.scheduleNext(ctx) }
                                .heightIn(min = Space.touch)
                                .padding(vertical = Space.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, style = T.labelSm,
                                color = if (on) C.Primary else C.OnSurfaceVariant, maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ── تعديل المواقيت والتاريخ الهجري ──────────────────────────────
        item {
            RoyalCard(title = "تعديل المواقيت والتاريخ الهجري") {
                PrayerEngine.prayerNames.forEachIndexed { i, name ->
                    OffsetRow(
                        label = name,
                        value = if (state.offsets[i] > 0) "+${state.offsets[i].arabized()} د" else "${state.offsets[i].arabized()} د",
                        onMinus = { state.adjustOffset(i, -1); AdhanScheduler.scheduleNext(ctx) },
                        onPlus = { state.adjustOffset(i, 1); AdhanScheduler.scheduleNext(ctx) }
                    )
                }
                OffsetRow(
                    label = "تعديل الهجري (يوم)",
                    value = if (state.hijriOffset > 0) "+${state.hijriOffset.arabized()}" else state.hijriOffset.arabized(),
                    onMinus = { state.adjustHijri(-1) },
                    onPlus = { state.adjustHijri(1) }
                )
            }
        }

        // ── تحذيرات النظام (حقيقية) ─────────────────────────────────────
        if (!ignoring) item {
            RoyalCard(title = "البطارية قد تمنع الأذان", warning = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Icon(Icons.Rounded.BatteryAlert, null, tint = C.Primary, modifier = Modifier.size(20.dp))
                    Text("اسمح للتطبيق بالعمل في الخلفية ليصل الأذان في وقته.", style = T.labelSm, color = C.OnSurfaceVariant)
                }
                Spacer(Modifier.height(Space.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Button(
                        onClick = { BatteryHelper.request(ctx) },
                        modifier = Modifier.heightIn(min = Space.touch),
                        shape = RoundedCornerShape(Radius.card),
                        colors = ButtonDefaults.buttonColors(containerColor = C.Primary, contentColor = C.OnPrimary)
                    ) { Text("السماح", style = T.labelLg) }
                    OutlinedButton(
                        onClick = { BatteryHelper.appDetails(ctx) },
                        modifier = Modifier.heightIn(min = Space.touch),
                        shape = RoundedCornerShape(Radius.card),
                        border = BorderStroke(1.dp, C.OutlineVariant)
                    ) { Text("إعدادات التطبيق", style = T.labelLg, color = C.Primary) }
                }
            }
        }
        if (!exactAlarm) item {
            RoyalCard(title = "إذن المنبهات الدقيقة مطلوب", warning = true) {
                Text("بدونه قد يتأخر الأذان على بعض الأجهزة.", style = T.labelSm, color = C.OnSurfaceVariant)
                Spacer(Modifier.height(Space.sm))
                Button(
                    onClick = {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                            )
                        }
                    },
                    modifier = Modifier.heightIn(min = Space.touch),
                    shape = RoundedCornerShape(Radius.card),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Primary, contentColor = C.OnPrimary)
                ) { Text("تفعيل المنبهات الدقيقة", style = T.labelLg) }
            }
        }

        // ── معلومات التقويم ─────────────────────────────────────────────
        item {
            val city = state.city
            RoyalCard(title = "التقويم الهجري") {
                InfoRow("طريقة الحساب", city.methodName)
                InfoRow("تاريخ اليوم", Hijri.format(Date(), city, state.hijriOffset))
            }
        }
    }
}

/** بطاقة بعنوان ذهبي */
@Composable
private fun RoyalCard(title: String, warning: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = C.SurfaceLow.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (warning) C.Primary.copy(alpha = 0.50f) else C.OutlineVariant.copy(alpha = 0.70f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(Space.cardH), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(title, style = T.titleMd, color = C.Primary)
            content()
        }
    }
}

/** حقل اختيار على شكل حقل التصميم */
@Composable
private fun FieldBox(label: String, value: String, onClick: () -> Unit) {
    Column {
        Text(label, style = T.labelSm, color = C.OnSurfaceVariant)
        Spacer(Modifier.height(Space.xs))
        Box(
            Modifier.fillMaxWidth().heightIn(min = Space.touch)
                .clip(RoundedCornerShape(Radius.card))
                .background(C.Surface)
                .border(1.dp, C.OutlineVariant, RoundedCornerShape(Radius.card))
                .clickable(onClick = onClick)
                .padding(horizontal = Space.sm, vertical = Space.sm)
        ) {
            Text(value, style = T.bodyMd, color = C.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryField(
    label: String,
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    countries: List<CountryEntry>,
    onPick: (CountryEntry) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        Box(Modifier.menuAnchor()) {
            FieldBox(label = label, value = value, onClick = { onExpandedChange(true) })
        }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            OutlinedTextField(
                value = query, onValueChange = onQuery,
                placeholder = { Text("ابحث عن دولة", style = T.bodyMd, color = C.OnSurfaceVariant) },
                modifier = Modifier.padding(Space.sm).fillMaxWidth(), singleLine = true
            )
            val filtered = countries.filter {
                query.isBlank() || it.ar.contains(query, true) || it.name.contains(query, true) || it.code.contains(query, true)
            }.take(200)
            filtered.forEach { c ->
                DropdownMenuItem(
                    text = { Text(c.ar.ifBlank { c.name }, style = T.bodyMd, color = C.OnSurface) },
                    onClick = { onPick(c) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityField(
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    cities: List<CityLite>,
    onPick: (CityLite) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        Box(Modifier.menuAnchor()) {
            FieldBox(label = "المدينة", value = value, onClick = { onExpandedChange(true) })
        }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            OutlinedTextField(
                value = query, onValueChange = onQuery,
                placeholder = { Text("ابحث عن مدينة", style = T.bodyMd, color = C.OnSurfaceVariant) },
                modifier = Modifier.padding(Space.sm).fillMaxWidth(), singleLine = true
            )
            val list = cities.filter {
                query.isBlank() || it.name.contains(query, true) || it.displayName.contains(query.trim())
            }.take(300)
            list.forEach { cl ->
                DropdownMenuItem(
                    text = { Text(cl.displayName, style = T.bodyMd, color = C.OnSurface) },
                    onClick = { onPick(cl) }
                )
            }
        }
    }
}

/** صف تعديل بالدقائق: ناقص / القيمة / زائد */
@Composable
private fun OffsetRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Space.touch), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = T.bodyMd, color = C.OnSurface, modifier = Modifier.weight(1f))
        RoundStep(Icons.Rounded.Remove, onMinus)
        Text(
            value, style = T.labelLg, color = C.Primary,
            modifier = Modifier.widthIn(min = 44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        RoundStep(Icons.Rounded.Add, onPlus)
    }
}

@Composable
private fun RoundStep(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(32.dp).clip(CircleShape)
            .border(1.dp, C.OutlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = C.Primary, modifier = Modifier.size(14.dp)) }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = T.labelSm, color = C.OnSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = T.labelSm, color = C.Primary)
    }
}
