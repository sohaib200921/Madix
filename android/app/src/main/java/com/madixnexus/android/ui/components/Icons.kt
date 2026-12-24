package com.madixnexus.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.theme.LightPalette
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// حاويات الأيقونات: شكل واحد ونِسب واحدة في كل التطبيق.
//   AppIcon    ممتلئة بلون القسم وأيقونتها بيضاء: للقوائم التي تفتح الأقسام.
//   IconOrb    هادئة بلون الأيقونة: داخل البطاقات والصفوف والعناوين.
//   MiniAction زر صغير هادئ بجانب الصف.
// مقاسات الحاويات: 28 و32 و36 و40 و44 و52 و64، والأيقونة نصف حاويتها.
// مقاسات الأيقونة بلا حاوية: 12 و14 و16 و18 و20 و22 و24 و28.
// ---------------------------------------------------------------------

/** زوايا الحاوية بنسبة من حجمها، فتبقى متشابهة في كل المقاسات */
fun iconShape(size: Dp): Shape = RoundedCornerShape(size * 0.32f)

/** خلفية هادئة بلون الأيقونة، أوضح قليلاً من أعلاها */
fun iconPlate(tint: Color, dark: Boolean, strength: Float = 1f): Brush = Brush.verticalGradient(
    listOf(tint.copy(alpha = (if (dark) 0.27f else 0.16f) * strength), tint.copy(alpha = (if (dark) 0.17f else 0.09f) * strength)),
)

/** أيقونة في حاوية هادئة؛ [dim] لعنصر موقوف أو غير متاح */
@Composable
fun IconOrb(icon: ImageVector, tint: Color, size: Dp = 40.dp, shape: Shape = iconShape(size), dim: Boolean = false) {
    val c = Theme.c
    Box(
        Modifier.size(size).clip(shape).background(iconPlate(if (dim) c.textFaint else tint, c.dark, if (dim) 0.6f else 1f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (dim) c.textFaint else tint, modifier = Modifier.size(size * 0.5f)) }
}

/** أيقونة قسم: حاوية ممتلئة بلونه وأيقونتها بيضاء */
@Composable
fun AppIcon(icon: ImageVector, tint: Color, size: Dp, shape: Shape = iconShape(size), label: String? = null, onClick: (() -> Unit)? = null) {
    val base = solidTint(Theme.c, tint)
    Box(
        Modifier
            .size(size)
            .shadow(size * 0.16f, shape, ambientColor = base.copy(alpha = 0.25f), spotColor = base.copy(alpha = 0.75f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.2f), base, lerp(base, DeepInk, 0.16f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.04f))), shape)
            .then(if (onClick != null) Modifier.pressable(scaleTo = 0.9f, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(size * 0.5f)) }
}

/** زر إجراء صغير بلونه بجانب الصف */
@Composable
fun MiniAction(icon: ImageVector, label: String?, tint: Color, enabled: Boolean = true, size: Dp = 38.dp, onClick: () -> Unit) {
    val c = Theme.c
    Box(
        Modifier
            .size(size)
            .clip(iconShape(size))
            .background(iconPlate(tint, c.dark, if (enabled) 0.85f else 0.4f))
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (enabled) tint else c.textFaint, modifier = Modifier.size(18.dp)) }
}

private val DeepInk = Color(0xFF0B1B4D)

/** ألوان الوضع الداكن فاتحة فلا تظهر فوقها أيقونة بيضاء، فيؤخذ مقابلها من الوضع الفاتح */
private fun solidTint(c: Palette, tint: Color): Color = if (!c.dark) tint else when (tint) {
    c.primary -> LightPalette.primary
    c.accent -> LightPalette.accent
    c.success -> LightPalette.success
    c.warning -> LightPalette.warning
    c.danger -> LightPalette.danger
    c.info -> LightPalette.info
    c.violet -> LightPalette.violet
    else -> lerp(tint, Color.Black, 0.3f)
}
