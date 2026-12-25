package com.madixnexus.android.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** أخفض عنصر فوق مستوى الزر، بالدرجات، وأوسع ما بين عنصرين */
private const val Lowest = 15f
private const val WidestGap = 34f

/** ما يدوره كل عنصر حول الزر في طريقه إلى مكانه */
private const val Swirl = 74f

/** ما بين العناصر وحافة قبتها */
private val Rim = 9.dp

/** بين خروج عنصر والذي يليه: تُحسّ هزة كل واحد وحدها */
private const val Beat = 72L

/** أماكن الاختصارات: على دائرة مركزها الزر، من جهة بداية السطر إلى نهايته. [above] ما فوق الزر من الشاشة */
internal class QuickArc(count: Int, width: Dp, above: Dp) {
    val circle: Dp = if (width < 380.dp) 48.dp else 54.dp
    private val gap = if (count > 1) minOf(WidestGap, (180f - 2 * Lowest) / (count - 1)) else 0f
    private val first = 90f - gap * (count - 1) / 2f
    val radius: Dp = minOf(width / 2 - 7.dp - Rim - circle / 2, if (count < 4) 142.dp else 178.dp, above - Rim - circle / 2 - 8.dp).coerceAtLeast(100.dp)

    /** ارتفاع وسطه: يعلو قليلاً عن الدائرة على أضيق الهواتف، كي يبقى تحت العنصر الأوسط متسع لاسمه ولزر التخصيص */
    val height: Dp = radius.coerceAtLeast(minOf(142.dp, above - Rim - circle / 2 - 8.dp))

    /** أوسع ما يأخذه اسم العنصر كي لا يبلغ اسم جاره */
    val room: Dp = if (count > 1) minOf(radius * 1.4f * sin(rad(gap / 2)), 62.dp) else 96.dp

    fun angle(i: Int) = first + gap * i
}

/** بُعد مركز الاسم عن مركز دائرته كي يلاصقها أياً كان عرضه واتجاهه: أقرب نقطة منه على بُعد [reach] منها */
private fun hug(angle: Float, halfWidth: Float, halfHeight: Float, reach: Float): Float {
    val x = abs(cos(rad(angle)))
    val y = sin(rad(angle))
    var near = 0f
    var far = reach + halfWidth + halfHeight
    repeat(14) {
        val mid = (near + far) / 2
        if (hypot(maxOf(mid * x - halfWidth, 0f), maxOf(mid * y - halfHeight, 0f)) < reach) near = mid else far = mid
    }
    return far
}

private fun rad(degrees: Float) = degrees * (Math.PI.toFloat() / 180f)

/**
 * الاختصارات تنفتح من الزر كدائرة: يخرج كل عنصر منه دائراً حوله حتى يستقر على قوسها، ومع وصوله هزة كهزة ضغط الزر.
 * الأسماء داخل القوس، وفي وسطه زر تخصيصها. [dockHeight] ارتفاع الشريط بتذييله من أسفل الشاشة.
 */
@Composable
fun QuickActions(open: Boolean, actions: List<Module>, dockHeight: Dp, onOpen: (Module) -> Unit, onArrange: () -> Unit, onDismiss: () -> Unit) {
    val n = actions.size
    val arms = remember(n) { List(n) { Animatable(0f) } }
    val dome = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(open, arms) {
        launch { if (open) dome.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 210f)) else if (dome.value > 0f) dome.animateTo(0f, tween(220)) }
        arms.forEachIndexed { i, arm ->
            launch {
                if (!open) {
                    if (arm.value > 0f) {
                        delay((n - 1 - i) * 16L)
                        arm.animateTo(0f, tween(160, easing = FastOutLinearInEasing))
                    }
                    return@launch
                }
                delay(40 + i * Beat)
                var felt = false
                arm.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 300f)) {
                    if (!felt && value > 0.88f) {
                        felt = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        }
    }
    val shown by remember(arms) { derivedStateOf { dome.value > 0.001f || arms.any { it.value > 0.001f } } }
    if (!open && !shown) return
    BackHandler(open, onDismiss)
    // قبل قياس الشريط (لا يحدث عملياً): تقدير بلا تكبير الخط
    val dock = if (dockHeight > 0.dp) dockHeight else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 120.dp
    val c = Theme.c
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val above = maxHeight - dock + OrbSize / 2
        val arc = remember(n, maxWidth, above) { QuickArc(n, maxWidth, above) }
        // الصفحة خلفها مموّهة (في MainShell)، ولمسها يغلقها
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
        val density = LocalDensity.current
        val rx = with(density) { arc.radius.toPx() }
        val ry = with(density) { arc.height.toPx() }
        // مركز نقطة من القوس نسبة إلى الزر، و[out] ما قطعته منه
        fun spot(angle: Float, out: Float = 1f) = Offset(side * rx * out * cos(rad(angle)), -ry * out * sin(rad(angle)))
        Layout(
            content = {
                actions.forEachIndexed { i, a ->
                    val go = {
                        onDismiss()
                        onOpen(a)
                    }
                    Box(
                        Modifier.graphicsLayer {
                            val t = arms[i].value
                            val end = spot(arc.angle(i))
                            val now = spot(arc.angle(i) - Swirl * (1 - t), t)
                            translationX = now.x - end.x
                            translationY = now.y - end.y
                            alpha = (t * 2.4f).coerceIn(0f, 1f)
                            scaleX = 0.3f + 0.7f * t
                            scaleY = scaleX
                        },
                    ) { AppIcon(a.icon, a.tint, arc.circle, CircleShape, a.label, go) }
                    // الاسم يظهر حين يصل عنصره
                    QuickName(
                        a.label, arc.room,
                        Modifier.graphicsLayer { alpha = ((arms[i].value - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = go),
                    )
                }
                Box(
                    Modifier.graphicsLayer {
                        alpha = ((dome.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
                        scaleX = 0.6f + 0.4f * dome.value
                        scaleY = scaleX
                    },
                ) { AppIcon(Lucide.SlidersHorizontal, c.primary, 38.dp, CircleShape, "تخصيص", onArrange) }
            },
            modifier = Modifier.fillMaxSize().drawBehind {
                // قبة الدائرة: تكبر من الزر وراء العناصر، ويذوب طرفاها عند الشريط
                val d = dome.value
                val grown = 0.4f + 0.6f * d
                val edge = (arc.circle / 2 + Rim).toPx()
                val wide = (rx + edge) * grown
                val tall = (ry + edge) * grown
                val y = above.toPx()
                val box = Offset(size.width / 2 - wide, y - tall)
                val oval = Size(wide * 2, tall * 2)
                fun fade(top: Color) = Brush.verticalGradient(0f to top, 0.45f to top.copy(alpha = top.alpha * 0.55f), 1f to top.copy(alpha = 0f), startY = y - tall, endY = y)
                val seen = d.coerceIn(0f, 1f)
                drawArc(fade(Color.White.copy(alpha = if (c.dark) 0.07f else 0.34f)), 180f, 180f, true, box, oval, alpha = seen)
                drawArc(fade(Color.White.copy(alpha = if (c.dark) 0.30f else 0.95f)), 180f, 180f, false, box, oval, alpha = seen, style = Stroke(1.3.dp.toPx()))
            },
        ) { measurables, constraints ->
            val free = Constraints()
            val arrange = measurables.last().measure(free)
            val icons = List(n) { measurables[it * 2].measure(free) }
            val names = List(n) { measurables[it * 2 + 1].measure(Constraints(maxWidth = arc.room.roundToPx())) }
            val cx = constraints.maxWidth / 2f
            val cy = above.toPx()
            layout(constraints.maxWidth, constraints.maxHeight) {
                repeat(n) { i ->
                    val at = spot(arc.angle(i))
                    icons[i].place((cx + at.x - icons[i].width / 2f).roundToInt(), (cy + at.y - icons[i].height / 2f).roundToInt())
                    // الاسم من جهة المركز
                    val name = names[i]
                    val away = hug(arc.angle(i), name.width / 2f, name.height / 2f, (arc.circle / 2 + 5.dp).toPx())
                    val a = rad(arc.angle(i))
                    name.place((cx + at.x - side * away * cos(a) - name.width / 2f).roundToInt(), (cy + at.y + away * sin(a) - name.height / 2f).roundToInt())
                }
                arrange.place((cx - arrange.width / 2f).roundToInt(), (cy - (OrbSize / 2 + 7.dp).toPx() - arrange.height).roundToInt())
            }
        }
    }
}

/** اسم الاختصار في سطرين على الأكثر ضمن [room]؛ والكلمة الطويلة يصغر خطها بدل أن تنكسر */
@Composable
private fun QuickName(label: String, room: Dp, modifier: Modifier) {
    val style = Theme.t.caption.copy(fontWeight = FontWeight.Medium)
    val measurer = rememberTextMeasurer()
    val inside = with(LocalDensity.current) { (room - 2.dp).toPx() }
    val fit = remember(label, style, inside) { (inside / label.split(' ').maxOf { measurer.measure(it, style).size.width }).coerceIn(0.75f, 1f) }
    Text(
        label, style = if (fit < 1f) style.copy(fontSize = style.fontSize * fit, lineHeight = style.lineHeight * fit) else style,
        color = Theme.c.text, maxLines = 2, textAlign = TextAlign.Center,
        // دائرته تحمل الاسم نفسه لقارئ الشاشة
        modifier = modifier.semantics { hideFromAccessibility() },
    )
}
