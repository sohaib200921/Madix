package com.madixnexus.android.ui.shell

import android.net.Network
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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.core.Launch
import com.madixnexus.android.data.with
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.softShadow
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.theme.Brand
import com.madixnexus.android.ui.theme.Theme
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class Tab(val label: String, val icon: ImageVector) {
    Home("الرئيسية", Lucide.House),
    Network("الشبكة", Lucide.Network),
    Cards("الكروت", Lucide.Ticket),
    Subscribers("المشتركون", Lucide.Users),
    Sales("المبيعات", Lucide.ShoppingCart),
    More("المزيد", Lucide.LayoutGrid),
}

private val FooterGap = 4.dp

private val OrbSize = 70.dp

/** ارتفاع النواة فوق الشريط */
private val OrbLift = 22.dp

/** بُعد مركز النواة عن أعلى الشريط وتذييله (أعلى الشريط بارتفاع النواة) */
private val OrbCenter = OrbSize / 2 - OrbLift

/**
 * ما تتركه شاشات التبويبات أسفل محتواها كي لا يغطي الشريط ونواته وتذييله آخر عنصر.
 * يُحسب من ارتفاع الشريط كما رُسم، فيتسع إن كبّر المستخدم الخط.
 */
@Composable
fun dockClearance(): Dp {
    val measured = LocalDock.current?.height ?: 0.dp
    return if (measured > 0.dp) measured + OrbLift + 12.dp
    else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 160.dp
}

/**
 * الشريط العائم: تبويبات مع "نواة" مركزية تفتح الإجراءات السريعة، وتحته سطر التذييل.
 * مع [menu] يصير تبويب "المزيد" زراً يفتح القائمة الجانبية.
 */
@Composable
fun Dock(
    tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, orbOpen: Boolean, onOrb: () -> Unit,
    modifier: Modifier = Modifier, menu: Boolean = false,
) {
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = FooterGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DockBar(tabs, selected, onSelect, orbOpen, onOrb, menu)
        Spacer(Modifier.height(FooterGap))
        DockFooter()
    }
}

/** تحت الشريط سطر واحد: التوقيع، ورابطا سياسة الخصوصية وشروط الخدمة (يفتحان في المتصفح) */
@Composable
private fun DockFooter(modifier: Modifier = Modifier) {
    val c = Theme.c
    val context = LocalContext.current
    val notice = LocalNotice.current
    val shape = RoundedCornerShape(12.dp)
    fun open(url: String) {
        if (!Launch.web(context, url)) notice.show("تعذّر فتح المتصفح.", NoticeKind.Error)
    }
    val by = remember(c) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = c.textFaint)) { append("by ") }
            withStyle(SpanStyle(color = c.textDim, fontWeight = FontWeight.SemiBold)) { append("Sohaib") }
        }
    }
    // يلتف السطر فقط إن كُبّر الخط كثيراً، بدل أن يُقص
    FlowRow(
        modifier
            .then(if (c.dark) Modifier else Modifier.softShadow(shape, elevation = 6.dp))
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.stroke, shape)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(by, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp))
        FooterDot()
        FooterLink("سياسة الخصوصية") { open(BuildConfig.PRIVACY_URL) }
        FooterDot()
        FooterLink("شروط الخدمة") { open(BuildConfig.TERMS_URL) }
    }
}

@Composable
private fun FooterDot() {
    Text("·", style = Theme.t.caption, color = Theme.c.textFaint)
}

@Composable
private fun FooterLink(label: String, onClick: () -> Unit) {
    Text(
        label, style = Theme.t.caption, color = Theme.c.primary, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
private fun DockBar(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, orbOpen: Boolean, onOrb: () -> Unit, menu: Boolean) {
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
            tabs.take(split).forEach { DockItem(it, it == selected, menu, Modifier.weight(1f)) { onSelect(it) } }
            Spacer(Modifier.width(76.dp))
            tabs.drop(split).forEach { DockItem(it, it == selected, menu, Modifier.weight(1f)) { onSelect(it) } }
        }
        Orb(orbOpen, onOrb, Modifier.align(Alignment.BottomCenter).offset(y = -OrbLift))
    }
}

@Composable
private fun DockItem(tab: Tab, on: Boolean, menu: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val drawer = menu && tab == Tab.More
    val label = if (drawer) "القائمة" else tab.label
    val icon = if (drawer) Lucide.Menu else tab.icon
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
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp).graphicsLayer { translationY = -1.5f * lift })
        }
        Spacer(Modifier.height(3.dp))
        Text(label, style = Theme.t.caption, color = tint, maxLines = 1, textAlign = TextAlign.Center)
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
            .size(OrbSize)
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

/** الاختصارات تنتشر في قوس فوق النواة، وفوقه زر تخصيصها؛ [dockHeight] ارتفاع الشريط بتذييله من أسفل الشاشة */
@Composable
fun QuickActions(open: Boolean, actions: List<Module>, dockHeight: Dp, onOpen: (Module) -> Unit, onArrange: () -> Unit, onDismiss: () -> Unit) {
    val c = Theme.c
    val p by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 260f), label = "radial")
    if (p <= 0.001f && !open) return
    BackHandler(open, onDismiss)
    val n = actions.size
    // تقدّم كل عنصر: تتتابع العناصر بفارق بسيط، وترتدّ معاً مع ارتداد الحركة فوق نهايتها
    fun local(i: Int) = if (p >= 1f) p else ((p - i * 0.05f) / (1f - (n - 1) * 0.05f).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
    // قبل قياس الشريط (لا يحدث عملياً): تقدير بلا تكبير الخط
    val dock = if (dockHeight > 0.dp) dockHeight else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 120.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // صف منحنٍ فوق النواة: تباعد أفقي ثابت تتسع له الأسماء، وارتفاع على قوس ناقص يعلو وسطه
        val step = if (n > 1) minOf(QuickStep, minOf(QuickReach, maxWidth / 2 - 31.dp) * 2 / (n - 1)) else 120.dp
        val room = maxOf(step - 4.dp, QuickCircle)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p.coerceIn(0f, 1f) }
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.7f), c.bg.copy(alpha = 0.96f))))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
        // كل عنصر يُقاس بحجمه الكامل ويوضع مركز دائرته على نقطته من القوس
        Layout(
            content = {
                actions.forEachIndexed { i, a ->
                    QuickItem(a, room, Modifier.graphicsLayer { val t = local(i).coerceIn(0f, 1f); alpha = t; scaleX = 0.4f + 0.6f * t; scaleY = scaleX }) {
                        onDismiss()
                        onOpen(a)
                    }
                }
                ArrangeChip(Modifier.graphicsLayer { alpha = p.coerceIn(0f, 1f) }, onArrange)
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val chip = measurables.last().measure(Constraints())
            val items = measurables.dropLast(1).map { it.measure(Constraints(maxWidth = room.roundToPx())) }
            val half = constraints.maxWidth / 2f
            val reach = QuickReach.toPx()
            val circle = (QuickCircle / 2).toPx()
            // أخفض العناصر، في الطرفين، يبقى باسمه فوق الشريط ولو كان اسمه سطرين
            val edge = listOfNotNull(items.firstOrNull(), items.lastOrNull()).maxOfOrNull { it.height } ?: 0
            val low = maxOf(80.dp.toPx(), edge - circle + OrbCenter.toPx() + 4.dp.toPx())
            val rise = 80.dp.toPx()
            val cy = constraints.maxHeight - dock.toPx() + OrbCenter.toPx()
            layout(constraints.maxWidth, constraints.maxHeight) {
                var top = cy
                items.forEachIndexed { i, item ->
                    val x = if (n > 1) (i - (n - 1) / 2f) * step.toPx() else 0f
                    val y = -(low + rise * sqrt((1f - (x / reach).pow(2)).coerceAtLeast(0f)))
                    top = minOf(top, cy + y - circle)
                    // العناصر تنطلق من النواة إلى أماكنها
                    val t = local(i)
                    item.placeRelative((half + x * t - item.width / 2f).roundToInt(), (cy + y * t - circle).roundToInt())
                }
                chip.place(((constraints.maxWidth - chip.width) / 2f).roundToInt(), (top - 22.dp.toPx() - chip.height).roundToInt().coerceAtLeast(0))
            }
        }
    }
}

private val QuickCircle = 54.dp
private val QuickStep = 60.dp

/** أبعد عنصر عن منتصف القوس */
private val QuickReach = 150.dp

/** اختصار: دائرته واسمه في سطرين على الأكثر ضمن [room]؛ والكلمة الطويلة يصغر خطها بدل أن تنكسر */
@Composable
private fun QuickItem(m: Module, room: Dp, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val style = Theme.t.caption
    val measurer = rememberTextMeasurer()
    val inside = with(LocalDensity.current) { (room - 6.dp).toPx() }
    val fit = remember(m.label, style, inside) { (inside / m.label.split(' ').maxOf { measurer.measure(it, style).size.width }).coerceIn(0.75f, 1f) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon(m.icon, m.tint, QuickCircle, CircleShape, m.label, onClick)
        Spacer(Modifier.height(5.dp))
        Text(
            m.label, style = if (fit < 1f) style.copy(fontSize = style.fontSize * fit) else style, color = c.text, maxLines = 2, textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.surface.copy(alpha = 0.9f)).padding(horizontal = 3.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun ArrangeChip(modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        modifier.clip(ChipShape).background(c.surface).border(1.dp, c.stroke, ChipShape).pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.SlidersHorizontal, null, tint = c.primary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text("تخصيص", style = Theme.t.label, color = c.text)
    }
}

/** تحكّم الشاشات بظهور الشريط السفلي (يختفي في وضع التحديد المتعدد مثلاً) */
@Stable
class DockControl {
    var hidden by mutableStateOf(false)

    /** ارتفاع الشريط بتذييله من أسفل الشاشة، كما رُسم */
    var height by mutableStateOf(0.dp)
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
