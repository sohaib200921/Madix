package com.madixnexus.android.ui.shell

import android.net.Network
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.unit.sp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.core.Launch
import com.madixnexus.android.data.with
import com.madixnexus.android.ui.components.AppIcon
import com.madixnexus.android.ui.components.BasinRise
import com.madixnexus.android.ui.components.Behind
import com.madixnexus.android.ui.components.ChipShape
import com.madixnexus.android.ui.components.LocalNotice
import com.madixnexus.android.ui.components.LocalOnGlass
import com.madixnexus.android.ui.components.NoticeKind
import com.madixnexus.android.ui.components.Pane
import com.madixnexus.android.ui.components.barGlass
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.sinks
import com.madixnexus.android.ui.components.veil
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** أقسام الشريط، و[filled] أيقونة القسم المفتوح */
enum class Tab(val label: String, val icon: ImageVector, val filled: ImageVector) {
    Home("الرئيسية", Lucide.House, Lucide.HouseFill),
    Network("الشبكة", Lucide.Network, Lucide.NetworkFill),
    Cards("الكروت", Lucide.Ticket, Lucide.TicketFill),
    Subscribers("المشتركون", Lucide.Users, Lucide.UsersFill),
    Sales("المبيعات", Lucide.ShoppingCart, Lucide.ShoppingCartFill),
    More("المزيد", Lucide.LayoutGrid, Lucide.LayoutGridFill),
}

/** الشريط أعرض ما يكون على الشاشات الكبيرة، وفي وسطها */
private val BarWidth = 520.dp
private val BarHeight = 76.dp
private val BarSide = 14.dp
private val FooterGap = 5.dp

internal val OrbSize = 62.dp

/** بُعد أعلى الشريط عن أعلى الزر الطافي فوق قاعه */
private val OrbRise = OrbSize / 2 + BasinRise

/** ما بين جهتي التبويبات، والقاع وسطه */
private val BarMiddle = 104.dp

/**
 * ما تتركه شاشات التبويبات أسفل محتواها كي لا يغطي الشريط وزره وتذييله آخر عنصر.
 * يُحسب من ارتفاع الشريط كما رُسم، فيتسع إن كبّر المستخدم الخط.
 */
@Composable
fun dockClearance(): Dp {
    val measured = LocalDock.current?.height ?: 0.dp
    return if (measured > 0.dp) measured + 14.dp
    else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 160.dp
}

/**
 * الشريط السفلي: زجاج عائم حُفر في وسطه قاع دائري يطفو فوقه زر الإجراءات السريعة، وتحته سطر التذييل.
 * مع [menu] يصير تبويب "المزيد" زراً يفتح القائمة الجانبية. [behind] الصفحة التي تُرى من خلف زجاجه.
 */
@Composable
fun Dock(
    tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit, orbOpen: Boolean, onOrb: () -> Unit,
    modifier: Modifier = Modifier, menu: Boolean = false, behind: Behind? = null,
) {
    val clear by animateFloatAsState(if (orbOpen) 0f else 1f, tween(180), label = "clear")
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = FooterGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.padding(horizontal = BarSide).widthIn(max = BarWidth).fillMaxWidth().height(OrbRise + BarHeight)) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(BarHeight).barGlass(behind) { clear }) {
                CompositionLocalProvider(LocalOnGlass provides true) {
                    val split = (tabs.size + 1) / 2
                    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        DockSide(tabs.take(split), selected, menu, Modifier.weight(1f), onSelect)
                        Spacer(Modifier.width(BarMiddle))
                        DockSide(tabs.drop(split), selected, menu, Modifier.weight(1f), onSelect)
                    }
                }
            }
            Orb(orbOpen, onOrb, Modifier.align(Alignment.TopCenter))
        }
        Spacer(Modifier.height(FooterGap))
        DockFooter()
    }
}

/** ما يذوب من الصفحة خلف الشريط حتى تختفي تحت تذييله: الخلفية نفسها تغطيها */
@Composable
fun BoxScope.DockVeil(dockHeight: Dp) {
    if (dockHeight > 0.dp) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(dockHeight + 6.dp).veil(OrbRise + BarHeight * 0.62f, bottom = true))
}

/** تحت الشريط سطر واحد: التوقيع، ورابطا سياسة الخصوصية وشروط الخدمة (يفتحان في المتصفح) */
@Composable
private fun DockFooter(modifier: Modifier = Modifier) {
    val c = Theme.c
    val context = LocalContext.current
    val notice = LocalNotice.current
    fun open(url: String) {
        if (!Launch.web(context, url)) notice.show("تعذّر فتح المتصفح.", NoticeKind.Error)
    }
    val by = remember {
        buildAnnotatedString {
            append("by ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Sohaib") }
        }
    }
    // يلتف السطر فقط إن كُبّر الخط كثيراً، بدل أن يُقص
    FlowRow(modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(by, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Medium), color = c.footer, maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp))
        FooterDot()
        FooterLink("سياسة الخصوصية") { open(BuildConfig.PRIVACY_URL) }
        FooterDot()
        FooterLink("شروط الخدمة") { open(BuildConfig.TERMS_URL) }
    }
}

/** السطر تحت الشريط مكتوب على الخلفية نفسها، فوق أغمق موجاتها في الفاتح */
private val Palette.footer get() = if (dark) textDim else text

@Composable
private fun FooterDot() {
    Text("·", style = Theme.t.caption, color = Theme.c.footer)
}

@Composable
private fun FooterLink(label: String, onClick: () -> Unit) {
    Text(
        label, style = Theme.t.caption.copy(fontWeight = FontWeight.Medium), color = Theme.c.footer, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

/** تبويبات جهة من الشريط: قطعة زجاج أفتح تنزلق إلى المختار، وتختفي هنا لتظهر في الجهة الأخرى فلا تعبر القاع */
@Composable
private fun DockSide(tabs: List<Tab>, selected: Tab, menu: Boolean, modifier: Modifier, onSelect: (Tab) -> Unit) {
    if (tabs.isEmpty()) {
        Spacer(modifier)
        return
    }
    val c = Theme.c
    val at = tabs.indexOf(selected)
    val here by animateFloatAsState(if (at >= 0) 1f else 0f, tween(200), label = "here")
    val spot = remember { Animatable(at.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(at) {
        if (at < 0) return@LaunchedEffect
        if (here < 0.02f) spot.snapTo(at.toFloat()) else spot.animateTo(at.toFloat(), spring(dampingRatio = 0.78f, stiffness = 420f))
    }
    Box(modifier.fillMaxHeight()) {
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val cell = constraints.maxWidth.toFloat() / tabs.size
                    val pill = measurable.measure(Constraints.fixed(minOf(cell, 66.dp.toPx()).roundToInt(), 58.dp.roundToPx()))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        pill.placeRelative(((spot.value + 0.5f) * cell - pill.width / 2f).roundToInt(), (constraints.maxHeight - pill.height) / 2)
                    }
                }
                .graphicsLayer { alpha = here; scaleX = 0.8f + 0.2f * here; scaleY = scaleX }
                // في الداكن قطعة زرقاء: الأبيض فوق المحتوى المارّ يبتلع لون اسمها
                .glass(ChipShape, Pane.Lit, tint = if (c.dark) c.primary else Color.Unspecified),
        )
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { DockItem(it, it == selected, menu, Modifier.weight(1f)) { onSelect(it) } }
        }
    }
}

@Composable
private fun DockItem(tab: Tab, on: Boolean, menu: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val drawer = menu && tab == Tab.More
    val label = if (drawer) "القائمة" else tab.label
    val icon = if (drawer) Lucide.Menu else if (on) tab.filled else tab.icon
    val tint by animateColorAsState(if (!on) c.textDim else if (c.dark) lerp(c.primary, Color.White, 0.4f) else c.primaryDeep, label = "tint")
    val style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold)
    Column(
        modifier
            .height(58.dp)
            .clip(ChipShape)
            .pressable(scaleTo = 0.92f, onClick = onClick)
            .semantics {
                selected = on
                role = Role.Tab
            }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, style = style, color = tint, maxLines = 1, textAlign = TextAlign.Center, autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp))
    }
}

/** زر الإجراءات السريعة: كرة لامعة بلون التصميم تطفو فوق القاع */
@Composable
private fun Orb(open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val press = remember { MutableInteractionSource() }
    val turn by animateFloatAsState(if (open) 45f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "turn")
    val ink = Theme.c.skin.orb
    Box(
        modifier
            .size(OrbSize)
            .sinks(press, scaleTo = 0.93f)
            .dropShadow(CircleShape) {
                radius = 22.dp.toPx()
                spread = -9.dp.toPx()
                offset = Offset(0f, 16.dp.toPx())
                color = ink.far
                alpha = 0.72f
            }
            .dropShadow(CircleShape) {
                radius = 8.dp.toPx()
                spread = -2.dp.toPx()
                offset = Offset(0f, 4.dp.toPx())
                color = ink.near
                alpha = 0.3f
            }
            .drawWithCache {
                val r = size.minDimension / 2
                val body = Brush.linearGradient(0f to ink.top, 0.78f to ink.bottom, start = Offset(size.width * 0.6f, 0f), end = Offset(size.width * 0.4f, size.height))
                val shine = Brush.radialGradient(0f to ink.shine, 0.62f to ink.shine.copy(alpha = 0f), center = Offset(r, r * 0.12f), radius = r * 1.6f)
                val rim = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.9f), 0.4f to Color.White.copy(alpha = 0.28f), 0.7f to Color.White.copy(alpha = 0.3f), 1f to ink.rim.copy(alpha = 0.95f))
                val line = 1.2.dp.toPx()
                onDrawBehind {
                    drawCircle(body)
                    drawCircle(shine)
                    drawCircle(rim, radius = r - line / 2, style = Stroke(line))
                }
            }
            .clip(CircleShape)
            .clickable(press, null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.Plus, "إجراءات سريعة", tint = Color.White, modifier = Modifier.size(28.dp).rotate(turn))
    }
}

/** تحكّم الشاشات بظهور الشريط السفلي (يختفي في وضع التحديد المتعدد مثلاً) */
@Stable
class DockControl {
    var hidden by mutableStateOf(false)

    /** ارتفاع الشريط بزره وتذييله من أسفل الشاشة، كما رُسم */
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
