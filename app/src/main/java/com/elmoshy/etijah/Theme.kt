package com.elmoshy.etijah

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

object C {
    var Bg by mutableStateOf(Color(0xFF0B1020))
    var S1 by mutableStateOf(Color(0x66141B33))
    var S2 by mutableStateOf(Color(0x991B2445))
    var Edge by mutableStateOf(Color(0x26FFFFFF))
    var Tx by mutableStateOf(Color(0xFFF4EFE3))
    var Dim by mutableStateOf(Color(0xFFA9B0C7))
    var Gold by mutableStateOf(Color(0xFFD9B66B))
    var OnGold by mutableStateOf(Color(0xFF1A1405))
    var Blob2 by mutableStateOf(Color(0xFF5FB3A1))
    var Blob3 by mutableStateOf(Color(0xFF7B8CDE))
}

val CairoFont = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

@Composable
fun EtijahTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = Color(0xFFD9B66B), onPrimary = Color(0xFF1A1405), background = Color(0xFF0B1020), surface = Color(0xFF141B33), primaryContainer = Color(0xFF3A3050))
        else -> lightColorScheme(primary = Color(0xFF7A5C14), onPrimary = Color.White, background = Color(0xFFFBF5E8), surface = Color(0xFFFFFFFF), primaryContainer = Color(0xFFF1DFB0))
    }
    remember(scheme) {
        C.Bg = scheme.background
        C.S1 = scheme.surface.copy(alpha = if (dark) 0.45f else 0.6f)
        C.S2 = scheme.primaryContainer.copy(alpha = 0.7f)
        C.Edge = scheme.onSurfaceVariant.copy(alpha = 0.16f)
        C.Tx = scheme.onBackground
        C.Dim = scheme.onSurfaceVariant
        C.Gold = scheme.primary
        C.OnGold = scheme.onPrimary
        C.Blob2 = scheme.tertiary
        C.Blob3 = scheme.secondary
        0
    }
    val base = Typography()
    val typo = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = CairoFont),
        displayMedium = base.displayMedium.copy(fontFamily = CairoFont),
        displaySmall = base.displaySmall.copy(fontFamily = CairoFont),
        headlineLarge = base.headlineLarge.copy(fontFamily = CairoFont),
        headlineMedium = base.headlineMedium.copy(fontFamily = CairoFont),
        headlineSmall = base.headlineSmall.copy(fontFamily = CairoFont),
        titleLarge = base.titleLarge.copy(fontFamily = CairoFont),
        titleMedium = base.titleMedium.copy(fontFamily = CairoFont),
        titleSmall = base.titleSmall.copy(fontFamily = CairoFont),
        bodyLarge = base.bodyLarge.copy(fontFamily = CairoFont),
        bodyMedium = base.bodyMedium.copy(fontFamily = CairoFont),
        bodySmall = base.bodySmall.copy(fontFamily = CairoFont),
        labelLarge = base.labelLarge.copy(fontFamily = CairoFont),
        labelMedium = base.labelMedium.copy(fontFamily = CairoFont),
        labelSmall = base.labelSmall.copy(fontFamily = CairoFont),
    )
    MaterialTheme(colorScheme = scheme, typography = typo, content = content)
}
