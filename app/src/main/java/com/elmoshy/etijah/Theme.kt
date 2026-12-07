package com.elmoshy.etijah

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object C {
    val Bg = Color(0xFF0B1020)
    val S1 = Color(0xFF141B33)
    val S2 = Color(0xFF1B2445)
    val Tx = Color(0xFFF4EFE3)
    val Dim = Color(0xFFA9B0C7)
    val Gold = Color(0xFFD9B66B)
    val OnGold = Color(0xFF1A1405)
}

@Composable
fun EtijahTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = C.Gold, onPrimary = C.OnGold, background = C.Bg, onBackground = C.Tx,
        surface = C.S1, onSurface = C.Tx, secondary = C.Gold, onSecondary = C.OnGold
    ),
    content = content
)
