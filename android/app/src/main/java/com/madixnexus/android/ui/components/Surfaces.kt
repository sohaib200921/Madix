package com.madixnexus.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.ui.theme.Theme

val CardShape = RoundedCornerShape(24.dp)
val TileShape = RoundedCornerShape(20.dp)
val ChipShape = RoundedCornerShape(50)

/**
 * خلفية الشاشات: لونها وملمسها من صفحة التصاميم (قسم «خلفية تطبيق الأندرويد»)، في الوضعين الفاتح والداكن.
 */
@Composable
fun Backdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(Theme.c.bg)) {
        PageTexture(Modifier.matchParentSize())
        content()
    }
}

/**
 * بطاقة زجاجية بحد رفيع. الداكن: لمعة علوية خفيفة.
 * الفاتح: ورقة بيضاء تطفو بظل ناعم مائل إلى الأزرق وحد يشتد قليلاً نحو الأسفل.
 */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CardShape,
    padding: PaddingValues = PaddingValues(16.dp),
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Theme.c
    val base = tint?.copy(alpha = if (c.dark) 0.12f else 0.07f)
    val edge: Brush = when {
        tint != null -> SolidColor(tint.copy(alpha = if (c.dark) 0.28f else 0.24f))
        c.dark -> SolidColor(c.stroke)
        else -> Brush.verticalGradient(listOf(c.stroke.copy(alpha = 0.05f), c.strokeStrong))
    }
    Column(
        modifier
            .then(if (c.dark) Modifier else Modifier.softShadow(shape, tint))
            .clip(shape)
            .background(c.surface)
            .then(if (base != null) Modifier.background(base) else Modifier)
            .background(
                Brush.verticalGradient(
                    if (c.dark) listOf(Color.White.copy(alpha = 0.045f), Color.Transparent) else listOf(Color.White, PaperShade),
                ),
            )
            .border(1.dp, edge, shape)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** ظل الوضع الفاتح: ناعم وواسع، مائل إلى لون العلامة (أو لون البطاقة إن كانت ملونة) بدل الرمادي */
fun Modifier.softShadow(shape: Shape, tint: Color? = null, elevation: Dp = 10.dp): Modifier =
    shadow(elevation, shape, ambientColor = ShadowInk.copy(alpha = 0.10f), spotColor = (tint ?: ShadowInk).copy(alpha = 0.20f))

private val ShadowInk = Color(0xFF1E3A8A)
private val PaperShade = Color(0xFFF8FAFF)

/** نقطة حالة؛ النابضة للأجهزة المتصلة */
@Composable
fun StatusDot(color: Color, pulse: Boolean = false, size: Dp = 8.dp) {
    if (!pulse) {
        Box(Modifier.size(size).clip(CircleShape).background(color))
        return
    }
    val t = rememberInfiniteTransition(label = "pulse")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(Modifier.size(size * 2.4f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size * (1f + 1.4f * p))
                .clip(CircleShape)
                .background(color.copy(alpha = 0.35f * (1f - p))),
        )
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

/**
 * وسم صغير ملون؛ بالفاتح يميل نصه إلى الحبر الكحلي كي يُقرأ بوضوح فوق الخلفية الملونة.
 * [onHero] لوسم فوق بطاقة متدرّجة داكنة: يبقى اللون كما هو.
 */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, solid: Boolean = false, onHero: Boolean = false) {
    val c = Theme.c
    val fg = when {
        solid -> Color.White
        c.dark || onHero -> color
        else -> lerp(color, c.text, 0.22f)
    }
    Row(
        modifier
            .clip(ChipShape)
            .background(if (solid) color else color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(12.dp))
        Text(text, style = Theme.t.label, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(Theme.c.brandBrush))
        Spacer(Modifier.width(8.dp))
        Text(title, style = Theme.t.heading, color = Theme.c.text, modifier = Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

/** سطر معلومة: تسمية وقيمة. القيمة تأخذ ما تحتاجه، وحين يضيق السطر تلتفان معاً فلا تُسحق التسمية */
@Composable
fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier, mono: Boolean = false, valueColor: Color? = null, onClick: (() -> Unit)? = null) {
    Layout(
        content = {
            Text(label, style = Theme.t.body, color = Theme.c.textDim)
            Text(
                value?.takeIf { it.isNotBlank() }?.let { Fmt.iso(it) } ?: "—",
                style = if (mono) Theme.t.mono else Theme.t.bodyStrong,
                color = valueColor ?: Theme.c.text,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 9.dp),
    ) { (name, text), space ->
        val room = (space.maxWidth - 12.dp.roundToPx()).coerceAtLeast(0)
        val nameWidth = name.maxIntrinsicWidth(space.maxHeight)
        val textWidth = text.maxIntrinsicWidth(space.maxHeight)
        val left = if (nameWidth + textWidth <= room) nameWidth else maxOf(minOf(nameWidth, room * 2 / 5), room - textWidth)
        val n = name.measure(Constraints(maxWidth = left))
        val t = text.measure(Constraints(maxWidth = room - left))
        val height = maxOf(n.height, t.height)
        layout(space.maxWidth, height) {
            n.placeRelative(0, (height - n.height) / 2)
            t.placeRelative(space.maxWidth - t.width, (height - t.height) / 2)
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Theme.c.stroke))
}

/** شبكة معلومات من عمودين داخل بطاقة */
@Composable
fun InfoCard(rows: List<Pair<String, String?>>, modifier: Modifier = Modifier, title: String? = null) {
    Glass(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
        if (title != null) {
            Text(title, style = Theme.t.heading, color = Theme.c.text, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        }
        rows.forEachIndexed { i, (k, v) ->
            InfoRow(k, v)
            if (i < rows.lastIndex) Hairline()
        }
    }
}
