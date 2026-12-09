package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DhikrScreen() {
    var catIdx by remember { mutableIntStateOf(0) }
    val counts = remember { mutableStateMapOf<String, Int>() }
    val haptic = LocalHapticFeedback.current
    val cat = AdhkarData.categories[catIdx]

    Column(Modifier.fillMaxSize()) {
        Text("الأذكار", color = C.Tx, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp, 8.dp, 20.dp, 4.dp))
        Text("اضغط على الذكر للعدّ — اضغط تاني بعد اكتماله لإعادته", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(AdhkarData.categories) { i, c ->
                val on = i == catIdx
                Button(
                    onClick = { catIdx = i }, shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                ) { Text(c.title, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(cat.items) { itemIdx, item ->
                val key = "$catIdx:$itemIdx"
                val remaining = counts[key] ?: item.count
                val done = remaining <= 0
                Surface(
                    shape = RoundedCornerShape(18.dp), color = if (done) C.S2 else C.S1,
                    border = BorderStroke(1.dp, if (done) C.Gold else Color(0x10FFFFFF)),
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (done) {
                            counts[key] = item.count
                        } else {
                            val v = remaining - 1
                            counts[key] = v
                            if (v == 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.text, color = C.Tx, fontSize = 18.sp, lineHeight = 30.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (item.src.isNotBlank()) {
                                Text(item.src, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (done) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = C.Gold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تم", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Box(
                                    Modifier.size(48.dp).clip(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(shape = CircleShape, color = C.S2, modifier = Modifier.size(48.dp)) {}
                                    Text("$remaining", color = C.Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { counts[key] = item.count }) {
                                    Icon(Icons.Rounded.Refresh, "إعادة", tint = C.Dim, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        if (item.count > 1 && !done) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (item.count - remaining).toFloat() / item.count },
                                color = C.Gold, trackColor = C.S2, modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
