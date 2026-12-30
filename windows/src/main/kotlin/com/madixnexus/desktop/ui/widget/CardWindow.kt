package com.madixnexus.desktop.ui.widget

import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import com.madixnexus.desktop.AppContainer
import com.madixnexus.desktop.data.with
import com.madixnexus.desktop.gfx.bounds
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.paint
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.notify.Notices
import com.madixnexus.desktop.ui.theme.MadixTheme
import com.madixnexus.desktop.ui.theme.Theme
import com.madixnexus.desktop.ui.theme.dayDesign
import com.madixnexus.desktop.ui.theme.nightDesign
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Point

/** مقاس البطاقة على سطح المكتب */
internal fun sizeOf(kind: WidgetKind, large: Boolean): DpSize = when (kind) {
    WidgetKind.Network -> if (large) DpSize(380.dp, 312.dp) else DpSize(350.dp, 184.dp)
    else -> if (large) DpSize(272.dp, 236.dp) else DpSize(190.dp, 190.dp)
}

/** ما يفتحه الضغط على [at] في بطاقة بمقاس [size]: مناطقها كما تُرسم في [WidgetPainter] */
internal fun pageAt(kind: WidgetKind, state: WidgetState, size: DpSize, at: DpOffset): String? {
    val d = state.data ?: return null
    if (kind != WidgetKind.Network) return pageOf(kind, state)
    val tiles = listOfNotNull(d.sales?.let { Notices.PAGE_SALES }, d.devices?.let { Notices.PAGE_ROUTERS })
    if (tiles.isEmpty() || at.y < HeadHeight) return pageOf(kind, state)
    return when {
        shapeOf(size) == Shape3.Tall -> if (at.y < size.height - FootHeight) pageOf(kind, state) else tiles[((size.width - at.x) / size.width * tiles.size).toInt().coerceIn(tiles.indices)]
        shapeOf(size) == Shape3.Flat -> if (d.people != null && at.x > size.width * SIDE) pageOf(kind, state)
        else tiles[((at.y - HeadHeight) / (size.height - HeadHeight) * tiles.size).toInt().coerceIn(tiles.indices)]
        else -> pageOf(kind, state)
    }
}

/** بطاقات سطح المكتب المضافة، كل واحدة نافذة صغيرة شفافة بلا إطار ولا زر في شريط المهام */
@Composable
internal fun CardWindows(app: AppContainer, onOpen: (String?) -> Unit) {
    val placed by app.widgets.placed.collectAsState()
    val s by app.session.state.collectAsState()
    if (!s.loaded) return
    placed.forEachIndexed { i, p -> key(p.kind) { CardWindow(app, p, i, onOpen) } }
}

/** مكان بطاقة لم تُحرَّك بعد: على طرف الشاشة الأيسر، تحت التي قبلها */
private fun firstPlace(order: Int, size: DpSize): Point {
    val area = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    return Point(area.x + 28, (area.y + 28 + order * 210).coerceAtMost(area.y + area.height - size.height.value.toInt() - 20).coerceAtLeast(area.y))
}

/** البطاقة على شاشة فُصلت: تعود إلى الظاهرة */
private fun visible(x: Float, y: Float): Boolean = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any {
    val b = it.defaultConfiguration.bounds
    x + 60 > b.x && x < b.x + b.width - 60 && y > b.y - 10 && y < b.y + b.height - 40
}

@Composable
private fun CardWindow(app: AppContainer, placed: Placed, order: Int, onOpen: (String?) -> Unit) {
    val size = sizeOf(placed.kind, placed.large)
    Window(
        visible = true,
        create = {
            ComposeWindow().apply {
                type = java.awt.Window.Type.UTILITY
                isUndecorated = true
                isTransparent = true
                isResizable = false
                title = placed.kind.title
                location = if (placed.fresh || !visible(placed.x, placed.y)) firstPlace(order, size) else Point(placed.x.toInt(), placed.y.toInt())
            }
        },
        dispose = ComposeWindow::dispose,
        update = {
            it.isAlwaysOnTop = placed.top
            it.size = Dimension(size.width.value.toInt(), size.height.value.toInt())
        },
    ) {
        val session by app.session.state.collectAsState()
        CompositionLocalProvider(LocalApp provides app) {
            MadixTheme(session.theme, session.network, session.dayDesign, session.nightDesign) {
                CardFace(app, placed, size, session.widgetClear, Modifier.pointerInput(Unit) { drags(window) { x, y -> app.widgets.change(placed.kind) { it.copy(x = x, y = y) } } }, onOpen)
            }
        }
    }
}

/** النافذة تتبع الفأرة على الشاشة نفسها، فلا ترتجف وهي تتحرك */
private suspend fun PointerInputScope.drags(window: java.awt.Window, onEnd: (Float, Float) -> Unit) {
    var grip: Point? = null
    fun mouse(): Point? = MouseInfo.getPointerInfo()?.location
    detectDragGestures(
        onDragStart = { grip = mouse()?.let { Point(it.x - window.x, it.y - window.y) } },
        onDragEnd = { if (grip != null) onEnd(window.x.toFloat(), window.y.toFloat()) },
    ) { change, _ ->
        change.consume()
        val g = grip ?: return@detectDragGestures
        mouse()?.let { window.setLocation(it.x - g.x, it.y - g.y) }
    }
}

/** وجه البطاقة، وفوقه حين تمر الفأرة أزرارها: تحديث، ومقاس، وتثبيت فوق النوافذ، وإزالة */
@Composable
internal fun CardFace(app: AppContainer, placed: Placed, size: DpSize, clear: Boolean, drag: Modifier, onOpen: (String?) -> Unit, controls: Boolean = false) {
    val state by app.widgets.state.collectAsState()
    val busy by app.widgets.busy.collectAsState()
    val c = Theme.c
    val design = Theme.design
    val painter = remember(design, c, clear) { WidgetPainter(design, c, clear) }
    val press = remember { MutableInteractionSource() }
    val over by press.collectIsHoveredAsState()
    val seen by animateFloatAsState(if (over || controls) 1f else 0f, tween(160), label = "controls")
    val density = LocalDensity.current
    Box(Modifier.size(size).hoverable(press).semantics { contentDescription = spoken(placed.kind, state) }) {
        Canvas(
            Modifier.fillMaxSize().then(drag).pointerInput(state, size) {
                detectTapGestures { at -> onOpen(pageAt(placed.kind, state, size, with(density) { DpOffset(at.x.toDp(), at.y.toDp()) })) }
            },
        ) { painter.run { paint(placed.kind, state) } }
        if (seen > 0f) Row(
            Modifier.align(AbsoluteAlignment.TopLeft).padding(9.dp).alpha(seen).clip(ChipShape).background(c.raised).border(1.dp, c.stroke, ChipShape).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Tool(Lucide.X, "إزالة") { app.widgets.remove(placed.kind) }
            Tool(Lucide.Pin, "فوق النوافذ", on = placed.top) { app.widgets.change(placed.kind) { it.copy(top = !it.top) } }
            Tool(if (placed.large) Lucide.Minimize2 else Lucide.Maximize2, if (placed.large) "تصغير" else "تكبير") { app.widgets.change(placed.kind) { it.copy(large = !it.large) } }
            Tool(Lucide.RefreshCw, "تحديث", spin = busy) { app.widgets.tapped() }
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, on: Boolean = false, spin: Boolean = false, onClick: () -> Unit) {
    val c = Theme.c
    val turn = if (!spin) 0f else rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "spin").value
    Box(
        Modifier.size(28.dp).clip(CircleShape).background(if (on) c.soft(0.18f) else Color.Transparent).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (on) c.primary else c.text, modifier = Modifier.size(15.dp).rotate(turn)) }
}
