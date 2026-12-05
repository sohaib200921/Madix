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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.Theme

val CardShape = RoundedCornerShape(24.dp)
val TileShape = RoundedCornerShape(20.dp)
val ChipShape = RoundedCornerShape(50)

/** خلفية الشاشات: كحلي عميق مع توهجين خافتين من ألوان العلامة */
@Composable
fun Backdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Theme.c
    Box(
        modifier
            .fillMaxSize()
            .background(c.bg)
            .drawBehind {
                val glowA = if (c.dark) 0.22f else 0.14f
                drawCircle(
                    Brush.radialGradient(listOf(c.glow.copy(alpha = glowA), Color.Transparent), center = Offset(size.width * 0.92f, size.height * 0.04f), radius = size.width * 0.9f),
                    radius = size.width * 0.9f, center = Offset(size.width * 0.92f, size.height * 0.04f),
                )
                drawCircle(
                    Brush.radialGradient(listOf(c.accent.copy(alpha = glowA * 0.6f), Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.42f), radius = size.width * 0.7f),
                    radius = size.width * 0.7f, center = Offset(size.width * 0.05f, size.height * 0.42f),
                )
            },
        content = content,
    )
}

/** بطاقة زجاجية بحد رفيع ولمعة علوية خفيفة */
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
    val base = tint?.copy(alpha = if (c.dark) 0.12f else 0.08f)
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .then(if (base != null) Modifier.background(base) else Modifier)
            .background(
                Brush.verticalGradient(
                    if (c.dark) listOf(Color.White.copy(alpha = 0.045f), Color.Transparent) else listOf(Color.White, Color.White.copy(alpha = 0f)),
                ),
            )
            .border(1.dp, if (tint != null) tint.copy(alpha = 0.28f) else c.stroke, shape)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** أيقونة داخل هالة ملونة */
@Composable
fun IconOrb(icon: ImageVector, tint: Color, size: Dp = 40.dp, iconSize: Dp = 20.dp, shape: Shape = RoundedCornerShape(size * 0.34f)) {
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.26f), tint.copy(alpha = 0.10f))))
            .border(1.dp, tint.copy(alpha = 0.30f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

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

/** وسم صغير ملون */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, solid: Boolean = false) {
    Row(
        modifier
            .clip(ChipShape)
            .background(if (solid) color else color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (solid) Color.White else color, modifier = Modifier.size(12.dp))
        Text(text, style = Theme.t.label, color = if (solid) Color.White else color, maxLines = 1)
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

/** سطر معلومة: تسمية وقيمة */
@Composable
fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier, mono: Boolean = false, valueColor: Color? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Theme.t.body, color = Theme.c.textDim, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(
            value?.takeIf { it.isNotBlank() } ?: "—",
            style = if (mono) Theme.t.mono else Theme.t.bodyStrong,
            color = valueColor ?: Theme.c.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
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
