package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun DhikrScreen() {
    val cats = remember { AdhkarData.categories }
    var catIndex by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val left = remember(catIndex) { mutableStateListOf(*cats.getOrNull(catIndex)?.items?.map { it.count }?.toTypedArray() ?: emptyArray()) }

    Column(Modifier.fillMaxSize().padding(horizontal = Space.page).padding(top = Space.lg)) {
        // العنوان وعدد الأقسام
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الأذكار", style = T.headlineLg, color = C.Primary)
            Text("${cats.size.arabized()} قسماً", style = T.labelSm, color = C.OnSurfaceVariant)
        }
        Spacer(Modifier.height(Space.md))

        // شرائح الأقسام
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), contentPadding = PaddingValues(bottom = Space.xs)) {
            itemsIndexed(cats) { i, c ->
                val on = i == catIndex
                val shape = RoundedCornerShape(Radius.full)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (on) C.Primary else C.SurfaceLow.copy(alpha = 0.65f))
                        .border(1.dp, if (on) C.Primary else C.OutlineVariant.copy(alpha = 0.70f), shape)
                        .clickable { catIndex = i }
                        .padding(horizontal = Space.md, vertical = Space.sm)
                ) {
                    Text(
                        c.title, style = T.labelSm,
                        color = if (on) C.OnPrimary else C.OnSurfaceVariant, maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(Space.sm))

        val cat = cats.getOrNull(catIndex)
        if (cat == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد أذكار.", style = T.bodyMd, color = C.OnSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = Space.xs, bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                itemsIndexed(cat.items) { i, d ->
                    val remaining = left.getOrElse(i) { d.count }
                    val done = remaining == 0
                    Surface(
                        shape = RoundedCornerShape(Radius.md),
                        color = if (done) C.SecondaryContainer.copy(alpha = 0.65f) else C.SurfaceLow.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (done) C.Primary.copy(alpha = 0.80f) else C.OutlineVariant.copy(alpha = 0.70f)),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (remaining > 0) {
                                left[i] = remaining - 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (remaining - 1 == 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                left[i] = d.count
                            }
                        }
                    ) {
                        Column(Modifier.padding(Space.cardH), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            Text(d.text, style = T.quranMd, color = if (done) C.OnSurfaceVariant else C.OnSurface)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (done) "${d.src} — اضغط لإعادة العداد" else d.src,
                                    style = T.labelSm, color = C.OnSurfaceVariant, modifier = Modifier.weight(1f)
                                )
                                if (done) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = C.Primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(Space.xs))
                                    Text("تم", style = T.labelLg, color = C.Primary)
                                } else {
                                    Text("باقي ${remaining.arabized()} من ${d.count.arabized()}", style = T.labelLg, color = C.Primary)
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(Radius.card),
                        color = C.Primary,
                        modifier = Modifier.fillMaxWidth().clickable {
                            for (i in cat.items.indices) left[i] = cat.items[i].count
                        }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = Space.touch).padding(horizontal = Space.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = C.OnPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(Space.sm))
                            Text("إعادة ضبط القسم", style = T.labelLg, color = C.OnPrimary)
                        }
                    }
                }
            }
        }
    }
}
