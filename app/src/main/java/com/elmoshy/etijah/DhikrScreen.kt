package com.elmoshy.etijah

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DhikrScreen() {
    val ctx = LocalContext.current
    val cats = remember { AdhkarData.categories }
    var catIndex by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val left = remember(catIndex) { mutableStateListOf(*cats.getOrNull(catIndex)?.items?.map { it.count }?.toTypedArray() ?: emptyArray()) }

    Column(Modifier.fillMaxSize()) {
        Text("الأذكار", color = C.Tx, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        ScrollableTabRow(selectedTabIndex = catIndex, containerColor = ColorTransparent(), contentColor = C.Gold, edgePadding = 12.dp, divider = {}) {
            cats.forEachIndexed { i, c ->
                Tab(selected = i == catIndex, onClick = { catIndex = i }, text = { Text(c.title, maxLines = 1, color = if (i == catIndex) C.Gold else C.Dim) })
            }
        }
        val cat = cats.getOrNull(catIndex)
        if (cat == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("لا توجد أذكار.", color = C.Dim) }
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp, 14.dp, 20.dp, 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(cat.items) { i, d ->
                    val remaining = left.getOrElse(i) { d.count }
                    val done = remaining == 0
                    Surface(shape = RoundedCornerShape(18.dp), color = if (done) C.S2 else C.S1, border = BorderStroke(1.dp, if (done) C.Gold else C.Edge),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (remaining > 0) {
                                left[i] = remaining - 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (remaining - 1 == 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                left[i] = d.count
                            }
                        }) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(d.text, color = if (done) C.Dim else C.Tx, fontSize = 18.sp, lineHeight = 32.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (done) "${d.src} — اضغط لإعادة العداد" else d.src, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                if (done) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تم", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("باقي ${remaining.arabized()} من ${d.count.arabized()}", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(onClick = { for (i in cat.items.indices) left[i] = cat.items[i].count }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Refresh, null, tint = C.Gold); Spacer(Modifier.width(8.dp)); Text("إعادة ضبط القسم", color = C.Gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorTransparent() = androidx.compose.ui.graphics.Color.Transparent
