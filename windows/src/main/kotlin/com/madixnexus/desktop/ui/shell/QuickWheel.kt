package com.madixnexus.desktop.ui.shell

import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.input.key.key
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.compat.BackHandler
import com.madixnexus.desktop.ui.components.AppIcon
import com.madixnexus.desktop.ui.components.ChipShape
import com.madixnexus.desktop.ui.components.Pane
import com.madixnexus.desktop.ui.components.glass
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** أسرع ما تدور، بالعناصر في الثانية */
private const val Fastest = 18f

/** تدور قليلاً وهي تنفتح، فيُعرف أنها عجلة */
private const val RollIn = 1.5f

/** نصف قطر العجلة، ومقاس دائرة العنصر، بحجمهما الكامل */
private val Reach = 236.dp
private val Bubble = 62.dp

/** ما بين العناصر وحافة العجلة، وفيه علاماتها وأسماء العناصر السفلى */
private val Rim = 36.dp
private val Hub = 84.dp

/** علامات الحافة بين عنصر والذي يليه */
private const val Notches = 5

private fun rad(degrees: Float) = degrees * (Math.PI.toFloat() / 180f)

private fun ramp(from: Float, to: Float, at: Float): Float = ((at - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** نسبة مقاسات العجلة إلى الكاملة في نافذة بهذا الحجم: أسماء العناصر السفلى تبقى داخلها */
internal fun wheelScale(width: Dp, height: Dp): Float = minOf(1f, (width / 2 - 24.dp) / (Reach + 72.dp), (height / 2 - 14.dp) / (Reach + 92.dp)).coerceAtLeast(0.5f)

/** دوران العجلة: [turn] رقم العنصر الذي في أعلاها، وكسره ما بينه وبين التالي. لا أول لها ولا آخر */
@Stable
internal class Wheel(val count: Int, private val scope: CoroutineScope) {
    private var job: Job? = null
    private var pace = 0f
    private var goal = 0f

    /** بين عنصر والذي يليه، بالدرجات */
    val gap = 360f / count

    var turn by mutableFloatStateOf(0f)
        private set

    val focus: Int get() = turn.roundToInt().mod(count)

    /** بُعد العنصر [i] عن أعلى العجلة، بعدد العناصر: السالب ما مضى والموجب ما يأتي */
    fun offset(i: Int): Float {
        val half = count / 2f
        return (i - turn + half).mod(count.toFloat()) - half
    }

    /** اللمس يوقفها؛ ويعيد إن كانت تدور دوراناً يُرى */
    fun grab(): Boolean {
        val moving = job?.isActive == true && abs(pace) > 0.8f
        job?.cancel()
        pace = 0f
        goal = turn
        return moving
    }

    fun drag(items: Float) {
        turn += items
        goal = turn
    }

    /** تُترك بسرعة [speed] عنصراً في الثانية: تكمل دورانها وتقف على عنصر */
    fun release(speed: Float = 0f) {
        val fast = speed.coerceIn(-Fastest, Fastest)
        to((turn + fast * 0.24f).roundToInt(), fast)
    }

    fun show(i: Int) = to((turn + offset(i)).roundToInt())

    /** عجلة الفأرة وأسهم لوحة المفاتيح: خطوات تتراكم وهي تدور */
    fun step(items: Int) = to(goal.roundToInt() + items, pace)

    fun rollIn() {
        job?.cancel()
        turn = -RollIn
        goal = 0f
        run(0f, 0f, 110f)
    }

    private fun to(slot: Int, speed: Float = 0f) {
        job?.cancel()
        goal = slot.toFloat()
        run(goal, speed, if (abs(goal - turn) > 1f) 170f else 340f)
    }

    private fun run(end: Float, speed: Float, stiffness: Float) {
        job = scope.launch {
            animate(turn, end, speed, spring(dampingRatio = 0.82f, stiffness = stiffness)) { v, now ->
                turn = v
                pace = now
            }
        }
    }
}

/**
 * الاختصارات على عجلة كاملة في وسط النافذة، تخرج من زرها [from] في القائمة الجانبية: تدور بعجلة الفأرة أو بسحبها أو بالأسهم،
 * والضغط على أي عنصر يفتحه، وEnter يفتح الأعلى. وسطها الزر نفسه يغلقها، وتحته تخصيص ما عليها.
 */
@Composable
fun QuickActions(open: Boolean, actions: List<Module>, from: Offset, onOpen: (Module) -> Unit, onArrange: () -> Unit, onDismiss: () -> Unit) {
    if (actions.isEmpty()) return
    val scope = rememberCoroutineScope()
    val wheel = remember(actions.size) { Wheel(actions.size, scope) }
    val out = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) out.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 210f)) else if (out.value > 0f) out.animateTo(0f, tween(220))
    }
    LaunchedEffect(open, wheel) { if (open) wheel.rollIn() }
    val shown by remember { derivedStateOf { out.value > 0.001f } }
    if (!open && !shown) return
    BackHandler(open, onDismiss)
    val c = Theme.c
    val density = LocalDensity.current
    // ما يأتي من جهة نهاية السطر
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val keys = remember { FocusRequester() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // من داخلها: محتواها يُركَّب متأخراً عن خارجها، وقبله لا شيء يستقبل المفاتيح
        LaunchedEffect(open) { if (open) keys.requestFocus() }
        val k = wheelScale(maxWidth, maxHeight)
        val reach = with(density) { (Reach * k).toPx() }
        val middle = with(density) { Offset(maxWidth.toPx() / 2, maxHeight.toPx() / 2 - 10.dp.toPx()) }
        val bubble = Bubble * k
        fun center(): Offset = lerp(if (from.isSpecified) from else middle, middle, FastOutSlowInEasing.transform(out.value.coerceIn(0f, 1f)))
        fun angle(i: Int) = wheel.offset(i) * wheel.gap
        fun big(i: Int) = 1f + 0.22f * ramp(wheel.gap, 0f, abs(angle(i)))
        fun spot(i: Int): Offset {
            val a = rad(angle(i))
            val far = reach * (0.15f + 0.85f * out.value)
            return center() + Offset(side * far * sin(a), -far * cos(a))
        }
        val go = { i: Int ->
            onDismiss()
            onOpen(actions[i])
        }
        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(keys)
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown || !open) return@onPreviewKeyEvent false
                    when (e.key) {
                        // السهم يأتي بالعنصر الذي في جهته إلى الأعلى، والأسفل هو التالي كعجلة الفأرة
                        Key.DirectionLeft -> wheel.step(if (side < 0) 1 else -1)
                        Key.DirectionRight -> wheel.step(if (side < 0) -1 else 1)
                        Key.DirectionDown -> wheel.step(1)
                        Key.DirectionUp -> wheel.step(-1)
                        Key.Enter, Key.NumPadEnter -> go(wheel.focus)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }
                .focusTarget()
                .semantics {
                    contentDescription = "الاختصارات"
                    stateDescription = actions[wheel.focus].label
                }
                .onPointerEvent(PointerEventType.Scroll) { e ->
                    val by = e.changes.sumOf { (it.scrollDelta.y + it.scrollDelta.x).toDouble() }
                    if (by != 0.0) wheel.step(if (by > 0) 1 else -1)
                }
                .pointerInput(wheel, middle, reach, side) { turns(wheel, middle, reach, side) }
                .drawBehind { disc(wheel, out.value, center(), reach, (bubble / 2 + Rim * k).toPx(), side, c.dark, c.primary) },
        ) {
            // الصفحة خلفها مموّهة، والضغط عليها يغلقها
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
            actions.forEachIndexed { i, a ->
                key(a.label) {
                    val press = remember { MutableInteractionSource() }
                    val over by press.collectIsHoveredAsState()
                    val lift by animateFloatAsState(if (over) 1.1f else 1f, spring(dampingRatio = 0.6f, stiffness = 480f), label = "lift")
                    Box(
                        Modifier.align(AbsoluteAlignment.TopLeft).centered {
                            val at = spot(i)
                            translationX = at.x
                            translationY = at.y
                            alpha = ramp(0.1f, 0.7f, out.value)
                            scaleX = big(i) * lift * (0.35f + 0.65f * out.value)
                            scaleY = scaleX
                        }.hoverable(press),
                    ) { AppIcon(a.icon, a.tint, bubble, CircleShape, a.label) { go(i) } }
                    QuickName(
                        a.label, 104.dp * k.coerceAtLeast(0.8f),
                        Modifier.align(AbsoluteAlignment.TopLeft).centered {
                            val at = spot(i)
                            translationX = at.x
                            translationY = at.y + bubble.toPx() / 2 * big(i) * lift + 6.dp.toPx() + this.size.height / 2
                            alpha = ramp(0.6f, 1f, out.value)
                        }.clickable(remember { MutableInteractionSource() }, indication = null) { go(i) },
                    )
                }
            }
            Box(
                Modifier.align(AbsoluteAlignment.TopLeft).centered {
                    val at = center()
                    translationX = at.x
                    translationY = at.y - 14.dp.toPx() * out.value
                },
            ) { Orb(open, onDismiss, side = Hub * (OrbSize / Hub + (1f - OrbSize / Hub) * out.value.coerceIn(0f, 1f))) }
            Box(
                Modifier.align(AbsoluteAlignment.TopLeft).centered {
                    val at = center()
                    translationX = at.x
                    translationY = at.y + (Hub / 2 + 26.dp).toPx()
                    alpha = ramp(0.5f, 1f, out.value)
                },
            ) { SmallAction("تخصيص", Lucide.SlidersHorizontal, onArrange) }
        }
    }
}

/** وسط العنصر على موضع [layer]، بلا إعادة ترتيب وهو يتحرك */
private fun Modifier.centered(layer: GraphicsLayerScope.() -> Unit) = layout { measurable, _ ->
    val p = measurable.measure(Constraints())
    layout(p.width, p.height) { p.placeWithLayer(-p.width / 2, -p.height / 2, layerBlock = layer) }
}

@Composable
private fun SmallAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier.glass(ChipShape, Pane.Round).clip(ChipShape).pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = c.text, maxLines = 1)
    }
}

/** السحب يلفّ العجلة من أي مكان: ما يُحسب من حركة الفأرة ما دار منها حول الوسط */
private suspend fun PointerInputScope.turns(wheel: Wheel, center: Offset, reach: Float, side: Float) {
    val track = VelocityTracker()
    fun items(at: Offset, move: Offset): Float {
        val p = at - center
        val away = hypot(p.x, p.y).coerceAtLeast(1f)
        val along = (p.x * move.y - p.y * move.x) / away
        return -side * along / away.coerceIn(reach * 0.6f, reach * 1.4f) / rad(wheel.gap)
    }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        track.resetTracking()
        track.addPointerInputChange(down)
        var last = down.position
        var moved = Offset.Zero
        var turning = false
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (turning) change.consume()
                break
            }
            val move = change.positionChange()
            track.addPointerInputChange(change)
            last = change.position
            moved += move
            if (!turning && moved.getDistance() > viewConfiguration.touchSlop) {
                turning = true
                val _ = wheel.grab()
            }
            if (turning) {
                wheel.drag(items(change.position, move))
                change.consume()
            }
        }
        if (turning) {
            val speed = track.calculateVelocity()
            wheel.release(items(last, Offset(speed.x, speed.y)))
        }
    }
}

/** جسم العجلة: حلقة زجاج تكبر من الزر، وعلاماتها تدور معها، وفي أعلاها مؤشر ثابت */
private fun DrawScope.disc(wheel: Wheel, out: Float, center: Offset, reach: Float, edge: Float, side: Float, dark: Boolean, accent: Color) {
    val seen = ramp(0.05f, 0.8f, out)
    val r = reach * (0.15f + 0.85f * out) + edge
    val white = Color.White
    drawCircle(
        Brush.radialGradient(
            0f to white.copy(alpha = if (dark) 0.03f else 0.16f), 0.55f to white.copy(alpha = if (dark) 0.05f else 0.26f), 1f to white.copy(alpha = if (dark) 0.09f else 0.42f),
            center = center, radius = r,
        ),
        r, center, alpha = seen,
    )
    drawCircle(
        Brush.verticalGradient(0f to white.copy(alpha = if (dark) 0.36f else 1f), 0.5f to white.copy(alpha = if (dark) 0.10f else 0.45f), 1f to white.copy(alpha = if (dark) 0.22f else 0.85f), startY = center.y - r, endY = center.y + r),
        r, center, alpha = seen, style = Stroke(1.3.dp.toPx()),
    )
    val step = wheel.gap / Notches
    val shift = (floor(wheel.turn) - wheel.turn) * wheel.gap
    val from = 4.dp.toPx()
    for (n in 0 until wheel.count * Notches) {
        val a = rad(shift + n * step)
        val main = n % Notches == 0
        val ray = Offset(side * sin(a), -cos(a))
        val to = from + (if (main) 6.dp else 3.dp).toPx()
        drawLine(accent, center + ray * (r - from), center + ray * (r - to), 1.4.dp.toPx(), StrokeCap.Round, alpha = seen * if (main) 0.55f else 0.24f)
    }
    drawArc(accent, 270f - 4.5f, 9f, false, center - Offset(r, r), Size(r * 2, r * 2), alpha = seen, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
}

/** اسم الاختصار في سطرين على الأكثر ضمن [room] */
@Composable
private fun QuickName(label: String, room: Dp, modifier: Modifier) {
    Text(
        label, style = Theme.t.label.copy(fontWeight = FontWeight.SemiBold), color = Theme.c.text, maxLines = 2, textAlign = TextAlign.Center,
        // دائرته تحمل الاسم نفسه لقارئ الشاشة
        modifier = modifier.widthIn(max = room).semantics { hideFromAccessibility() },
    )
}
