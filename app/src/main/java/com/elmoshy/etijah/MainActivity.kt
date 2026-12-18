package com.elmoshy.etijah

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdhanScheduler.scheduleNext(this)
        setContent {
            EtijahTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { EtijahApp() }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun EtijahApp() {
    val ctx = LocalContext.current
    val state = remember { AppState(Prefs(ctx), ctx) }
    var tab by remember { mutableIntStateOf(0) }
    val hub = rememberHub()

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) pickNearest(ctx, state)
        Prefs(ctx).locationAsked = true
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)

        val prefs = Prefs(ctx)
        if (!prefs.locationAsked) {
            val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                prefs.locationAsked = true
                pickNearest(ctx, state)
            } else {
                locPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }
        }
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        MihrabBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { RoyalBottomNav(tab) { tab = it } }
        ) { pad: PaddingValues ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (tab) {
                    0 -> HomeScreen(state, hub)
                    1 -> QuranScreen(state, hub)
                    2 -> DhikrScreen()
                    else -> MoreScreen(state)
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun pickNearest(ctx: android.content.Context, state: AppState) {
    try {
        val fused = LocationServices.getFusedLocationProviderClient(ctx)
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { loc ->
                val l = loc ?: return@addOnSuccessListener
                val city = LocationRepo.nearest(ctx, l.latitude, l.longitude)
                state.updateCity(city)
                AdhanScheduler.scheduleNext(ctx)
            }
        fused.lastLocation.addOnSuccessListener { loc ->
            val l = loc ?: return@addOnSuccessListener
            val city = LocationRepo.nearest(ctx, l.latitude, l.longitude)
            state.updateCity(city)
            AdhanScheduler.scheduleNext(ctx)
        }
    } catch (_: Exception) { }
}

/** شريط التنقل السفلي: أربع تبويبات، المختارة داخل حبة زمردية بحد ذهبي */
@Composable
private fun RoyalBottomNav(tab: Int, onTab: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(C.SurfaceLowest)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.OutlineVariant))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.sm, vertical = Space.xs),
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            listOf(
                Triple(Icons.Rounded.Home, "الرئيسية", 0),
                Triple(Icons.Rounded.MenuBook, "القرآن", 1),
                Triple(Icons.Rounded.Favorite, "الأذكار", 2),
                Triple(Icons.Rounded.Apps, "المزيد", 3)
            ).forEach { (icon, label, i) ->
                val selected = tab == i
                val shape = RoundedCornerShape(Radius.card)
                Column(
                    Modifier.weight(1f)
                        .clip(shape)
                        .background(if (selected) C.SecondaryContainer else Color.Transparent)
                        .then(if (selected) Modifier.border(1.dp, C.OutlineVariant, shape) else Modifier)
                        .clickable { onTab(i) }
                        .padding(vertical = Space.xs, horizontal = Space.xxs)
                        .heightIn(min = Space.touch),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        icon, contentDescription = label,
                        tint = if (selected) C.Primary else C.OnSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.height(Space.xxs))
                    Text(
                        label, style = T.labelSm,
                        color = if (selected) C.Primary else C.OnSurfaceVariant, maxLines = 1
                    )
                }
            }
        }
    }
}
