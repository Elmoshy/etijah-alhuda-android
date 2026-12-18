@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.elmoshy.etijah

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * اتجاه الهدى — Royal Islamic.
 * أخضر زمردي عميق + ذهب عيار ٢٤، خطوط: Reem Kufi للعناوين، Readex Pro للواجهة، Amiri للقرآن والتاريخ الهجري.
 * القيم مأخوذة حرفيًا من نظام التصميم المرفق (royal_islamic.md).
 */
object C {
    // ── الأسطح (dark) ────────────────────────────────────────────────
    var Bg by mutableStateOf(Color(0xFF081611))                 // surface
    var SurfaceLowest by mutableStateOf(Color(0xFF04110C))
    var SurfaceLow by mutableStateOf(Color(0xFF101E19))
    var Surface by mutableStateOf(Color(0xFF14221D))
    var SurfaceHigh by mutableStateOf(Color(0xFF1F2D27))
    var SurfaceHighest by mutableStateOf(Color(0xFF293832))

    // ── الذهب والزمرد ───────────────────────────────────────────────
    var Primary by mutableStateOf(Color(0xFFF2CA50))            // gold
    var OnPrimary by mutableStateOf(Color(0xFF3C2F00))
    var GoldRoyal by mutableStateOf(Color(0xFFD4AF37))
    var Secondary by mutableStateOf(Color(0xFFA2D1B9))
    var SecondaryContainer by mutableStateOf(Color(0xFF234F3C))
    var OnSecondaryContainer by mutableStateOf(Color(0xFF91BFA8))

    // ── النصوص والحدود ──────────────────────────────────────────────
    var OnSurface by mutableStateOf(Color(0xFFD6E6DD))
    var OnSurfaceVariant by mutableStateOf(Color(0xFFD0C5AF))
    var Outline by mutableStateOf(Color(0xFF99907C))
    var OutlineVariant by mutableStateOf(Color(0xFF4D4635))

    // ── أسماء قديمة تستخدمها الشاشات (تُترجم للتوكنات أعلاه) ─────────
    var Tx by mutableStateOf(Color(0xFFD6E6DD))
    var Dim by mutableStateOf(Color(0xFFD0C5AF))
    var Gold by mutableStateOf(Color(0xFFF2CA50))
    var OnGold by mutableStateOf(Color(0xFF3C2F00))
    var S1 by mutableStateOf(Color(0xFF101E19))
    var S2 by mutableStateOf(Color(0xFF234F3C))
    var Edge by mutableStateOf(Color(0xFF4D4635))
    var Track by mutableStateOf(Color(0xFF293832))
    var Good by mutableStateOf(Color(0xFF7BD88F))
    var Blob2 by mutableStateOf(Color(0xFFA2D1B9))
    var Blob3 by mutableStateOf(Color(0xFFD4AF37))
    var Glow by mutableFloatStateOf(0.30f)
}

/** Reem Kufi: عناوين معمارية كوفية */
val ReemKufiFont = FontFamily(
    Font(R.font.reem_kufi, FontWeight.W600, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.reem_kufi, FontWeight.W700, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Readex Pro: نصوص الواجهة والأرقام */
val ReadexProFont = FontFamily(
    Font(R.font.readex_pro, FontWeight.W400, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.readex_pro, FontWeight.W500, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.readex_pro, FontWeight.W600, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)

/** Amiri: نص المصحف والتاريخ الهجري */
val AmiriFont = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold),
)

/** خط المصحف القديم محفوظ لمن كان يستخدمه */
val KoKhalayaFont = FontFamily(
    Font(R.font.ko_khalaya, FontWeight.Normal),
)

val QuranFont = AmiriFont

/** تحويل الأرقام اللاتينية لعربية مشرقة (٠١٢٣) */
fun String.arabized(): String = map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
fun Int.arabized(): String = toString().arabized()

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFF2CA50),
    onPrimary = Color(0xFF3C2F00),
    primaryContainer = Color(0xFFD4AF37),
    onPrimaryContainer = Color(0xFF554300),
    secondary = Color(0xFFA2D1B9),
    onSecondary = Color(0xFF083827),
    secondaryContainer = Color(0xFF234F3C),
    onSecondaryContainer = Color(0xFF91BFA8),
    background = Color(0xFF081611),
    onBackground = Color(0xFFD6E6DD),
    surface = Color(0xFF081611),
    onSurface = Color(0xFFD6E6DD),
    surfaceVariant = Color(0xFF14221D),
    onSurfaceVariant = Color(0xFFD0C5AF),
    outline = Color(0xFF99907C),
    outlineVariant = Color(0xFF4D4635),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF735C00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4AF37),
    onPrimaryContainer = Color(0xFF554300),
    secondary = Color(0xFF3C6753),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBBEAD1),
    onSecondaryContainer = Color(0xFF406B57),
    background = Color(0xFFEDFDF4),
    onBackground = Color(0xFF101E19),
    surface = Color(0xFFEDFDF4),
    onSurface = Color(0xFF101E19),
    surfaceVariant = Color(0xFFE1F2E9),
    onSurfaceVariant = Color(0xFF4D4635),
    outline = Color(0xFF7F7663),
    outlineVariant = Color(0xFFD0C5AF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

/** سلم الخطوط من نظام التصميم */
private fun royalTypography(base: Typography): Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = ReemKufiFont, fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.W700, letterSpacing = (-0.5).sp),
    displayMedium = base.displayMedium.copy(fontFamily = ReemKufiFont, fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.W700),
    displaySmall = base.displaySmall.copy(fontFamily = ReemKufiFont, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.W700),
    headlineLarge = base.headlineLarge.copy(fontFamily = ReemKufiFont, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.W700),
    headlineMedium = base.headlineMedium.copy(fontFamily = ReemKufiFont, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.W600),
    headlineSmall = base.headlineSmall.copy(fontFamily = ReemKufiFont, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.W600),
    titleLarge = base.titleLarge.copy(fontFamily = ReadexProFont, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.W600),
    titleMedium = base.titleMedium.copy(fontFamily = ReadexProFont, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.W600),
    titleSmall = base.titleSmall.copy(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600),
    bodyLarge = base.bodyLarge.copy(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.W400),
    bodyMedium = base.bodyMedium.copy(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.W400),
    bodySmall = base.bodySmall.copy(fontFamily = ReadexProFont, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500),
    labelLarge = base.labelLarge.copy(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600),
    labelMedium = base.labelMedium.copy(fontFamily = ReadexProFont, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500),
    labelSmall = base.labelSmall.copy(fontFamily = ReadexProFont, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500),
)

@Composable
fun EtijahTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) DarkScheme else LightScheme
    remember(scheme) {
        if (dark) {
            C.Bg = Color(0xFF081611)
            C.SurfaceLowest = Color(0xFF04110C)
            C.SurfaceLow = Color(0xFF101E19)
            C.Surface = Color(0xFF14221D)
            C.SurfaceHigh = Color(0xFF1F2D27)
            C.SurfaceHighest = Color(0xFF293832)
            C.Primary = Color(0xFFF2CA50)
            C.OnPrimary = Color(0xFF3C2F00)
            C.GoldRoyal = Color(0xFFD4AF37)
            C.Secondary = Color(0xFFA2D1B9)
            C.SecondaryContainer = Color(0xFF234F3C)
            C.OnSecondaryContainer = Color(0xFF91BFA8)
            C.OnSurface = Color(0xFFD6E6DD)
            C.OnSurfaceVariant = Color(0xFFD0C5AF)
            C.Outline = Color(0xFF99907C)
            C.OutlineVariant = Color(0xFF4D4635)
            C.Tx = C.OnSurface
            C.Dim = C.OnSurfaceVariant
            C.Gold = C.Primary
            C.OnGold = C.OnPrimary
            C.S1 = C.SurfaceLow
            C.S2 = C.SecondaryContainer
            C.Edge = C.OutlineVariant
            C.Track = C.SurfaceHighest
            C.Good = Color(0xFF7BD88F)
            C.Blob2 = Color(0xFFA2D1B9)
            C.Blob3 = Color(0xFFD4AF37)
            C.Glow = 0.30f
        } else {
            C.Bg = Color(0xFFEDFDF4)
            C.SurfaceLowest = Color(0xFFFFFFFF)
            C.SurfaceLow = Color(0xFFE7F8EE)
            C.Surface = Color(0xFFE1F2E9)
            C.SurfaceHigh = Color(0xFFD8EAE0)
            C.SurfaceHighest = Color(0xFFCFE3D8)
            C.Primary = Color(0xFF735C00)
            C.OnPrimary = Color(0xFFFFFFFF)
            C.GoldRoyal = Color(0xFFD4AF37)
            C.Secondary = Color(0xFF3C6753)
            C.SecondaryContainer = Color(0xFFBBEAD1)
            C.OnSecondaryContainer = Color(0xFF406B57)
            C.OnSurface = Color(0xFF101E19)
            C.OnSurfaceVariant = Color(0xFF4D4635)
            C.Outline = Color(0xFF7F7663)
            C.OutlineVariant = Color(0xFFD0C5AF)
            C.Tx = C.OnSurface
            C.Dim = C.OnSurfaceVariant
            C.Gold = C.Primary
            C.OnGold = C.OnPrimary
            C.S1 = C.SurfaceLow
            C.S2 = C.SecondaryContainer
            C.Edge = C.OutlineVariant
            C.Track = C.SurfaceHighest
            C.Good = Color(0xFF1E7A3C)
            C.Blob2 = Color(0xFF3C6753)
            C.Blob3 = Color(0xFFD4AF37)
            C.Glow = 0.10f
        }
        0
    }
    MaterialTheme(colorScheme = scheme, typography = royalTypography(Typography()), content = content)
}
