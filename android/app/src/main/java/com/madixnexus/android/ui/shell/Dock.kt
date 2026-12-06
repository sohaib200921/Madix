package com.madixnexus.android.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.softShadow
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Tab(val label: String, val icon: ImageVector) {
    Home("الرئيسية", Lucide.House),
    Network("الشبكة", Lucide.Network),
    Cards("الكروت", Lucide.Ticket),
    Subscribers("المشتركون", Lucide.Users),
    Sales("المبيعات", Lucide.ShoppingCart),
    More("المزيد", Lucide.LayoutGrid),
}

data class QuickAction(val label: String, val icon: ImageVector, val tint: Color, val onClick: () -> Unit)

/** ما تتركه شاشات التبويبات أسفل محتواها كي لا يغطي الشريط وتذييله آخر عنصر */
@Composable
fun dockClearance(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 140.dp

/** الشريط العائم: تبويبات مع "نواة" مركزية تفتح الإجراءات السريعة، وفوقه تذييل المنتج */
@Composable
fun Dock(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, orbOpen: Boolean, onOrb: () -> Unit, modifier: Modifier = Modifier) {
    // التذييل يختفي حين تنفتح الإجراءات السريعة كي لا يغطي أقواسها
    val footer by animateFloatAsState(if (orbOpen) 0f else 1f, tween(200), label = "footer")
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DockFooter(Modifier.graphicsLayer { alpha = footer })
        // النواة تعلو الشريط 24dp، فالمسافة تبقيها بعيدة عن التذييل
        Spacer(Modifier.height(30.dp))
        DockBar(tabs, selected, onSelect, orbOpen, onOrb)
    }
}

/** توقيع المنتج فوق الشريط */
@Composable
private fun DockFooter(modifier: Modifier = Modifier) {
    val c = Theme.c
    val shape = RoundedCornerShape(50)
    val text = remember(c) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = c.textFaint)) { append("Products  ") }
            withStyle(SpanStyle(brush = Brush.linearGradient(listOf(Brand.Electric, Brand.Cyan)), fontWeight = FontWeight.Bold)) { append("Madix") }
            withStyle(SpanStyle(color = c.textFaint.copy(alpha = 0.6f))) { append("  |  ") }
            withStyle(SpanStyle(color = c.textDim)) { append("by Sohaib Qudeih") }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .height(24.dp)
                .then(if (c.dark) Modifier else Modifier.softShadow(shape, elevation = 6.dp))
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.stroke, shape)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), maxLines = 1)
        }
    }
}

@Composable
private fun DockBar(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, orbOpen: Boolean, onOrb: () -> Unit) {
    val c = Theme.c
    val dark = c.dark
    val shape = RoundedCornerShape(30.dp)
    val split = (tabs.size + 1) / 2
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    24.dp, shape,
                    ambientColor = if (dark) Color.Black.copy(alpha = 0.4f) else Brand.Royal.copy(alpha = 0.16f),
                    spotColor = c.glow.copy(alpha = if (dark) 0.35f else 0.28f),
                )
                .clip(shape)
                .background(c.surface.copy(alpha = if (dark) 0.94f else 1f))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.05f else 0.6f), Color.Transparent)))
                .border(1.dp, if (dark) SolidColor(c.strokeStrong) else Brush.verticalGradient(listOf(Color.White, c.strokeStrong)), shape)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.take(split).forEach { DockItem(it, it == selected, Modifier.weight(1f)) { onSelect(it) } }
            Spacer(Modifier.width(76.dp))
            tabs.drop(split).forEach { DockItem(it, it == selected, Modifier.weight(1f)) { onSelect(it) } }
        }
        Orb(orbOpen, onOrb, Modifier.align(Alignment.BottomCenter).offset(y = (-22).dp))
    }
}

@Composable
private fun DockItem(tab: Tab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val tint by animateColorAsState(if (on) c.primary else c.textFaint, label = "tint")
    val lift by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "lift")
    Column(
        modifier.height(60.dp).clip(RoundedCornerShape(20.dp)).pressable(scaleTo = 0.9f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = 46.dp, height = 30.dp)
                    .graphicsLayer { scaleX = 0.5f + 0.5f * lift; alpha = lift }
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.22f), c.accent.copy(alpha = 0.16f)))),
            )
            Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(22.dp).graphicsLayer { translationY = -1.5f * lift })
        }
        Spacer(Modifier.height(3.dp))
        Text(tab.label, style = Theme.t.caption, color = tint, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** النواة: زر دائري متدرّج بحلقة مدارية تدور ببطء */
@Composable
private fun Orb(open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Theme.c
    val haptic = LocalHapticFeedback.current
    val spin = rememberInfiniteTransition(label = "orb")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "angle")
    val turn by animateFloatAsState(if (open) 45f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "turn")
    Box(
        modifier
            .size(70.dp)
            .drawBehind {
                // توهّج خلفي
                drawCircle(Brush.radialGradient(listOf(Brand.Electric.copy(alpha = 0.45f), Color.Transparent)), radius = size.minDimension * 0.78f)
                // الحلقة المدارية
                rotate(angle) {
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, Brand.Cyan, Color.White, Color.Transparent)),
                        startAngle = 0f, sweepAngle = 300f, useCenter = false,
                        style = Stroke(width = 2.2.dp.toPx()),
                    )
                }
            }
            .padding(5.dp)
            .shadow(14.dp, CircleShape, spotColor = Brand.Electric)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF2A4FD8), Brand.Electric, Brand.Cyan), start = Offset.Zero, end = Offset.Infinite))
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.Plus, "إجراءات سريعة", tint = Color.White, modifier = Modifier.size(28.dp).rotate(turn))
    }
}

/** الإجراءات السريعة تنتشر في قوس فوق النواة */
@Composable
fun QuickActions(open: Boolean, actions: List<QuickAction>, onDismiss: () -> Unit) {
    val c = Theme.c
    val p by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 260f), label = "radial")
    if (p <= 0.001f && !open) return
    BackHandler(open, onDismiss)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p.coerceIn(0f, 1f) }
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.55f), c.bg.copy(alpha = 0.92f))))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
        val n = actions.size
        val radius = with(density) { (if (n > 4) 132.dp else 116.dp).toPx() }
        val itemSize = 64.dp
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 50.dp).size(1.dp)) {
            actions.forEachIndexed { i, a ->
                // توزيع على قوس من 200 إلى 340 درجة (فوق النواة)
                val frac = if (n == 1) 0.5f else i.toFloat() / (n - 1)
                val deg = 200f + 140f * frac
                val rad = deg * PI.toFloat() / 180f
                val local = ((p - i * 0.05f) / (1f - (n - 1) * 0.05f).coerceAtLeast(0.2f)).coerceIn(0f, 1.15f)
                val x = cos(rad) * radius * local
                val y = sin(rad) * radius * local
                Column(
                    Modifier
                        .offset { IntOffset((x - with(density) { (itemSize / 2).toPx() }).roundToInt(), (y - with(density) { (itemSize / 2).toPx() }).roundToInt()) }
                        .width(itemSize)
                        .graphicsLayer { alpha = local.coerceIn(0f, 1f); scaleX = 0.4f + 0.6f * local.coerceIn(0f, 1f); scaleY = scaleX },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .shadow(10.dp, CircleShape, spotColor = a.tint)
                            .clip(CircleShape)
                            .background(c.surfaceHigh)
                            .background(Brush.linearGradient(listOf(a.tint.copy(alpha = 0.28f), a.tint.copy(alpha = 0.08f))))
                            .border(1.dp, a.tint.copy(alpha = 0.45f), CircleShape)
                            .pressable(scaleTo = 0.9f) { onDismiss(); a.onClick() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(a.icon, a.label, tint = a.tint, modifier = Modifier.size(23.dp)) }
                    Spacer(Modifier.height(5.dp))
                    Text(a.label, style = Theme.t.caption, color = c.text, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** تحكّم الشاشات بظهور الشريط السفلي (يختفي في وضع التحديد المتعدد مثلاً) */
@Stable
class DockControl {
    var hidden by mutableStateOf(false)
}

val LocalDock = staticCompositionLocalOf<DockControl?> { null }

/** إخفاء الشريط ما دام الشرط قائماً، وإعادته عند مغادرة الشاشة */
@Composable
fun HideDock(hidden: Boolean) {
    val dock = LocalDock.current ?: return
    DisposableEffect(dock, hidden) {
        dock.hidden = hidden
        onDispose { if (hidden) dock.hidden = false }
    }
}
