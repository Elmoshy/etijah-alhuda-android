package com.elmoshy.etijah

import android.Manifest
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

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

/** خلفية بتوهّجات ملونة ناعمة — اللي بيدّي تأثير الزجاج المصنفر للكروت اللي فوقها */
@Composable
private fun GlowBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val r = size.width * 0.85f
        fun blob(c: Color, x: Float, y: Float) = drawCircle(
            brush = Brush.radialGradient(listOf(c.copy(alpha = 0.40f), Color.Transparent), center = Offset(size.width * x, size.height * y), radius = r),
            radius = r, center = Offset(size.width * x, size.height * y)
        )
        blob(C.Gold, 0.90f, 0.06f)
        blob(C.Blob2, 0.05f, 0.45f)
        blob(C.Blob3, 0.85f, 0.95f)
    }
}

@Composable
fun EtijahApp() {
    val ctx = LocalContext.current
    val state = remember { AppState(Prefs(ctx)) }
    var tab by remember { mutableIntStateOf(0) }
    val radio = rememberRadio()

    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        GlowBackground()
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { radio.toggle() }, containerColor = C.Gold, contentColor = C.OnGold,
                    icon = { Icon(if (radio.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null) },
                    text = { Text(if (radio.playing) "إيقاف الإذاعة" else "إذاعة القرآن الكريم — القاهرة", fontSize = 13.sp) }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = C.S1) {
                    listOf(
                        Icons.Rounded.Home to "الرئيسية",
                        Icons.Rounded.MenuBook to "القرآن",
                        Icons.Rounded.Favorite to "الأذكار",
                        Icons.Rounded.Radio to "الراديو",
                        Icons.Rounded.Apps to "المزيد"
                    ).forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = { Icon(icon, label) }, label = { Text(label, fontSize = 11.sp, maxLines = 1) },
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
                    0 -> HomeScreen(state) { tab = 2 }
                    1 -> QuranScreen(state)
                    2 -> DhikrScreen()
                    3 -> RadioScreen(state)
                    else -> MoreScreen(state)
                }
            }
        }
    }
}
