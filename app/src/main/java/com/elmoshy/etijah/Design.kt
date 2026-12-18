package com.elmoshy.etijah

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * مقياس المسافات من نظام التصميم: 4/8/12/16/24/32، وحافة صفحة 16.
 */
object Space {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val section = 32.dp

    /** حافة الصفحة */
    val page = 16.dp

    /** حشو داخل البطاقة (px-gutter-md py-gutter-sm) */
    val cardH = 12.dp
    val cardV = 8.dp

    /** أدنى مساحة لمس مريحة */
    val touch = 48.dp

    val row = 48.dp
    val list = 4.dp
}

/** أنصاف الأقطار: 6 / 12 (افتراضي) / 16 / 24 / دائري */
object Radius {
    val sm = 6.dp
    val card = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val full = 100.dp
}

/**
 * سلم الخطوط من royal_islamic.md — كل نص في التطبيق على هذه الدرجات.
 */
object T {
    /** Reem Kufi — عناوين */
    val displayLg = TextStyle(fontFamily = ReemKufiFont, fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.W700)
    val displayLgMobile = TextStyle(fontFamily = ReemKufiFont, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.W700)
    val headlineLg = TextStyle(fontFamily = ReemKufiFont, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.W700)
    val headlineMd = TextStyle(fontFamily = ReemKufiFont, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.W600)

    /** Readex Pro — واجهة */
    val titleMd = TextStyle(fontFamily = ReadexProFont, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.W600)
    val bodyMd = TextStyle(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.W400)
    val labelLg = TextStyle(fontFamily = ReadexProFont, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600)
    val labelSm = TextStyle(fontFamily = ReadexProFont, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500)

    /** Amiri — قرآن وتاريخ هجري */
    val quranMd = TextStyle(fontFamily = AmiriFont, fontSize = 20.sp, lineHeight = 36.sp, fontWeight = FontWeight.W700)

    // أسماء قديمة تستخدمها بقية الشاشات
    val hero = displayLgMobile
    val h1 = headlineLg
    val h2 = headlineMd
    val h3 = titleMd
    val bodyLg = TextStyle(fontFamily = ReadexProFont, fontSize = 18.sp, lineHeight = 32.sp, fontWeight = FontWeight.W400)
    val body = bodyMd
    val label = labelLg
    val caption = labelSm
    val micro = labelSm
    val numLg = titleMd
    val num = titleMd
    val count = displayLg
}

/** سطح البطاقة الملكية: نفس الشكل والحد في كل التطبيق */
@Composable
fun EtSurface(
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Radius.card),
    content: @Composable () -> Unit
) {
    val m = if (onClick != null) modifier.fillMaxWidth().clickable(onClick = onClick) else modifier.fillMaxWidth()
    Surface(
        shape = shape,
        color = if (selected) C.SecondaryContainer.copy(alpha = 0.75f) else C.SurfaceLow.copy(alpha = 0.60f),
        border = BorderStroke(1.dp, if (selected) C.Primary else C.OutlineVariant.copy(alpha = 0.65f)),
        modifier = m
    ) { content() }
}

/** بطاقة بمحتوى عمودي */
@Composable
fun EtCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = Space.cardH, vertical = Space.cardV),
    content: @Composable ColumnScope.() -> Unit
) {
    EtSurface(selected, onClick, modifier) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** بطاقة على شكل صف واحد */
@Composable
fun EtRowCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    minHeight: Dp = Space.row,
    content: @Composable RowScope.() -> Unit
) {
    EtSurface(selected, onClick, modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = Space.cardH, vertical = Space.cardV),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/** عنوان شاشة */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = T.headlineLg, color = C.OnSurface, modifier = modifier)
}

/** عنوان قسم فوق مجموعة بطاقات */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = T.labelSm, color = C.OnSurfaceVariant, modifier = modifier)
}

/** شارة ذهبية صغيرة (مثل +٢ د) */
@Composable
fun GoldBadge(text: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(Radius.full), color = C.Primary, modifier = modifier) {
        Text(
            text, style = T.labelSm, color = C.OnPrimary,
            modifier = Modifier.padding(horizontal = Space.sm, vertical = 1.dp)
        )
    }
}

/**
 * خلفية المحراب: صورة الزخرفة الزمردية بشفافية ٣٥٪ فوقها تدرّج داكن،
 * كما في التصميم (نفس الصورة في كل الشاشات).
 */
@Composable
fun MihrabBackdrop() {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.mihrab_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            alpha = 0.35f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        C.SurfaceLowest.copy(alpha = 0.60f),
                        C.Bg.copy(alpha = 0.80f),
                        C.SurfaceLowest.copy(alpha = 0.90f)
                    )
                )
            )
        )
    }
}

/** خط ذهبي رفيع يفصل الأقسام */
@Composable
fun GoldHairline(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 1.dp).background(
            Brush.horizontalGradient(
                listOf(Color.Transparent, C.Primary.copy(alpha = 0.60f), Color.Transparent)
            )
        )
    )
}

/** ترويسة شاشة داخلية: عنوان + وصف + عنصر في الطرف */
@Composable
fun RoyalHeader(title: String, subtitle: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = T.headlineMd, color = C.Primary)
            if (subtitle != null) Text(subtitle, style = T.labelSm, color = C.OnSurfaceVariant)
        }
        if (trailing != null) {
            Spacer(Modifier.width(Space.sm))
            trailing()
        }
    }
}

/** زر على شكل حبة زجاجية */
@Composable
fun RoyalPillButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.full)
    Row(
        Modifier
            .clip(shape)
            .background(C.SurfaceLow.copy(alpha = 0.65f))
            .border(1.dp, C.OutlineVariant.copy(alpha = 0.70f), shape)
            .clickable(onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = Space.md, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        content = content
    )
}
