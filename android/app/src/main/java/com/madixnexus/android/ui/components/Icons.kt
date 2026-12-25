package com.madixnexus.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// حاويات الأيقونات: قطعة زجاج صغيرة والأيقونة بلونها، شكل واحد ونِسب واحدة في كل التطبيق.
//   AppIcon    للقوائم التي تفتح الأقسام، بلمعة أوضح.
//   IconOrb    داخل البطاقات والصفوف والعناوين.
//   MiniAction زر صغير بجانب الصف.
// مقاسات الحاويات: 28 و32 و36 و40 و44 و52 و64، والأيقونة نصف حاويتها.
// مقاسات الأيقونة بلا حاوية: 12 و14 و16 و18 و20 و22 و24 و28.
// ---------------------------------------------------------------------

/** زوايا الحاوية بنسبة من حجمها، فتبقى متشابهة في كل المقاسات */
fun iconShape(size: Dp): Shape = RoundedCornerShape(size * 0.32f)

/** قطعة زجاج بيضاء فيها مسحة من لون الأيقونة، ولمعة على حافتها العليا */
fun Modifier.iconPlate(tint: Color, shape: Shape, strength: Float = 1f): Modifier = composed {
    val c = Theme.c
    val dark = c.dark
    if (c.skin.solid != null) return@composed clip(shape).background(c.wash(tint, chip = true).let { it.copy(alpha = it.alpha * strength) })
    val wash = c.wash(tint, chip = dark)
    clip(shape)
        .background(
            Brush.verticalGradient(
                if (dark) listOf(Color.White.copy(alpha = 0.15f * strength), Color.White.copy(alpha = 0.07f * strength))
                else listOf(Color.White.copy(alpha = 0.78f * strength), Color.White.copy(alpha = 0.46f * strength)),
            ),
        )
        .background(wash.copy(alpha = wash.alpha * strength))
        .border(
            1.dp,
            Brush.verticalGradient(
                if (dark) listOf(Color.White.copy(alpha = 0.26f * strength), Color.White.copy(alpha = 0.05f * strength))
                else listOf(Color.White.copy(alpha = strength), Color.White.copy(alpha = 0.30f * strength)),
            ),
            shape,
        )
}

/** أيقونة في حاوية هادئة؛ [dim] لعنصر موقوف أو غير متاح */
@Composable
fun IconOrb(icon: ImageVector, tint: Color, size: Dp = 40.dp, shape: Shape = iconShape(size), dim: Boolean = false) {
    val color = if (dim) Theme.c.textFaint else tint
    Box(Modifier.size(size).iconPlate(color, shape, if (dim) 0.6f else 1f), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Theme.c.ink(color, 3.2f), modifier = Modifier.size(size * 0.5f))
    }
}

/** أيقونة قسم: قطعة زجاج أعرض لمعة وظلها خفيف تحتها */
@Composable
fun AppIcon(icon: ImageVector, tint: Color, size: Dp, shape: Shape = iconShape(size), label: String? = null, onClick: (() -> Unit)? = null) {
    Box(
        Modifier
            .size(size)
            .glass(shape, Pane.Lit, tint = tint)
            .clip(shape)
            .then(if (onClick != null) Modifier.pressable(scaleTo = 0.9f, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

/** زر إجراء صغير بلونه بجانب الصف */
@Composable
fun MiniAction(icon: ImageVector, label: String?, tint: Color, enabled: Boolean = true, size: Dp = 38.dp, onClick: () -> Unit) {
    val color = if (enabled) tint else Theme.c.textFaint
    Box(
        Modifier
            .size(size)
            .iconPlate(color, iconShape(size), if (enabled) 1f else 0.5f)
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Theme.c.ink(color, 3.2f), modifier = Modifier.size(18.dp)) }
}

/** المستخدم: أول حرف من اسمه على كرة زجاج زرقاء */
@Composable
fun Initial(name: String, size: Dp, modifier: Modifier = Modifier) {
    val letter = with(LocalDensity.current) { (size * 0.46f).toSp() }
    Box(
        modifier
            .size(size)
            .gleam(CircleShape, glow = size * 0.12f),
        contentAlignment = Alignment.Center,
    ) {
        // على رأس ملوّن قد تكون كرته فاتحة، فحرفها بلون الرأس
        val ink = Theme.c.run { if (skin.action.last().luminance() > 0.35f) raised else Color.White }
        Text(name.trim().take(1).uppercase(), style = Theme.t.title.copy(fontSize = letter, lineHeight = letter * 1.3f), color = ink)
    }
}
