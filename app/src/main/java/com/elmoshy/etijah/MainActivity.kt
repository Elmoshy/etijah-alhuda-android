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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
private fun GlowBackground() {
    val g1 = C.Gold
    val g2 = C.Blob2
    val g3 = C.Blob3
    Canvas(Modifier.fillMaxSize()) {
        val r = size.width * 0.85f
        fun blob(c: Color, x: Float, y: Float) = drawCircle(
            brush = Brush.radialGradient(listOf(c.copy(alpha = 0.40f), Color.Transparent), center = Offset(size.width * x, size.height * y), radius = r),
            radius = r, center = Offset(size.width * x, size.height * y)
        )
        blob(g1, 0.90f, 0.06f)
        blob(g2, 0.05f, 0.45f)
        blob(g3, 0.85f, 0.95f)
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
        GlowBackground()
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                if (tab == 0) {
                    FloatingActionButton(
                        onClick = { hub.toggleRadio() },
                        containerColor = C.Gold,
                        contentColor = C.OnGold,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(
                            if (hub.radioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (hub.radioPlaying) "إيقاف إذاعة القرآن الكريم" else "تشغيل إذاعة القرآن الكريم",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            },
            floatingActionButtonPosition = FabPosition.End, // في RTL = أقصى اليسار فعليًا
            bottomBar = {
                NavigationBar(containerColor = C.S1) {
                    listOf(
                        Icons.Rounded.Home to "الرئيسية",
                        Icons.Rounded.MenuBook to "القرآن",
                        Icons.Rounded.Favorite to "الأذكار",
                        Icons.Rounded.Apps to "المزيد"
                    ).forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = { Icon(icon, label) }, label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = C.Gold, selectedTextColor = C.Gold, indicatorColor = C.S2,
                                unselectedIconColor = C.Dim, unselectedTextColor = C.Dim
                            )
                        )
                    }
                }
            }
        ) { pad: PaddingValues ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (tab) {
                    0 -> HomeScreen(state)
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
