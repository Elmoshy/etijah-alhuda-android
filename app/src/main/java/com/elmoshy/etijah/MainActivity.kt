package com.elmoshy.etijah

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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

@Composable
fun EtijahApp() {
    val ctx = LocalContext.current
    val state = remember { AppState(Prefs(ctx)) }
    var tab by remember { mutableIntStateOf(0) }

    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            NavigationBar(containerColor = C.S1) {
                listOf(
                    Icons.Rounded.Home to "الرئيسية",
                    Icons.Rounded.MenuBook to "القرآن",
                    Icons.Rounded.Favorite to "الأذكار",
                    Icons.Rounded.Radio to "الراديو",
                    Icons.Rounded.Explore to "أدوات",
                    Icons.Rounded.Settings to "الإعدادات"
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
                4 -> ToolsScreen(state)
                else -> SettingsScreen(state)
            }
        }
    }
}
